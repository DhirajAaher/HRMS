package com.blissapex.hrsp.security;

import com.blissapex.hrsp.exception.UnauthorizedException;
import com.blissapex.hrsp.user.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static SecurityUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof SecurityUser securityUser)) {
            throw new UnauthorizedException("User is not authenticated");
        }
        return securityUser;
    }

    public static Long getCurrentUserId() {
        return getCurrentUser().getUserId();
    }

    public static Long getCurrentEmployeeId() {
        return getCurrentUser().getEmployeeId();
    }

    public static Role getCurrentRole() {
        return getCurrentUser().getRole();
    }

    public static boolean hasAnyRole(Role... roles) {
        Role current = getCurrentRole();
        for (Role role : roles) {
            if (current == role) {
                return true;
            }
        }
        return false;
    }
}
