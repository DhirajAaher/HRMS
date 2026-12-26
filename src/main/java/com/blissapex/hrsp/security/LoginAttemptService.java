package com.blissapex.hrsp.security;

import com.blissapex.hrsp.exception.TooManyRequestsException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory brute-force protection for authentication attempts.
 * Enforces both per-(account + client IP) and per-account thresholds.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS_PER_IP_ACCOUNT = 5;
    private static final int MAX_ATTEMPTS_PER_ACCOUNT = 15;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_TRACKED_ENTRIES = 5000;

    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String usernameOrEmail, String clientIp) {
        String normalizedUser = normalizeUser(usernameOrEmail);
        String ipAccountKey = buildIpAccountKey(normalizedUser, clientIp);
        String accountKey = buildAccountKey(normalizedUser);

        if (isBlocked(ipAccountKey, MAX_ATTEMPTS_PER_IP_ACCOUNT)
                || isBlocked(accountKey, MAX_ATTEMPTS_PER_ACCOUNT)) {
            throw new TooManyRequestsException(
                    "Too many failed login attempts. Please wait 15 minutes before trying again.");
        }
    }

    public void recordFailure(String usernameOrEmail, String clientIp) {
        cleanupIfOversized();
        String normalizedUser = normalizeUser(usernameOrEmail);
        increment(buildIpAccountKey(normalizedUser, clientIp));
        increment(buildAccountKey(normalizedUser));
    }

    public void recordSuccess(String usernameOrEmail, String clientIp) {
        String normalizedUser = normalizeUser(usernameOrEmail);
        attempts.remove(buildIpAccountKey(normalizedUser, clientIp));
        attempts.remove(buildAccountKey(normalizedUser));
    }

    private boolean isBlocked(String key, int threshold) {
        AttemptState state = attempts.get(key);
        if (state == null) {
            return false;
        }
        Instant now = Instant.now();
        if (now.isAfter(state.windowStart().plus(LOCK_DURATION))) {
            attempts.remove(key, state);
            return false;
        }
        return state.failures() >= threshold;
    }

    private void increment(String key) {
        Instant now = Instant.now();
        attempts.compute(key, (k, existing) -> {
            if (existing == null || now.isAfter(existing.windowStart().plus(LOCK_DURATION))) {
                return new AttemptState(1, now);
            }
            return new AttemptState(existing.failures() + 1, existing.windowStart());
        });
    }

    private void cleanupIfOversized() {
        if (attempts.size() < MAX_TRACKED_ENTRIES) {
            return;
        }
        Instant cutoff = Instant.now().minus(LOCK_DURATION);
        attempts.entrySet().removeIf(entry -> entry.getValue().windowStart().isBefore(cutoff));
    }

    private static String normalizeUser(String usernameOrEmail) {
        return usernameOrEmail == null ? "" : usernameOrEmail.trim().toLowerCase();
    }

    private static String buildIpAccountKey(String normalizedUser, String clientIp) {
        String ip = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        return "ip:" + ip + "|u:" + normalizedUser;
    }

    private static String buildAccountKey(String normalizedUser) {
        return "acct:" + normalizedUser;
    }

    private record AttemptState(int failures, Instant windowStart) {
    }
}
