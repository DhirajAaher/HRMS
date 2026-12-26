package com.blissapex.hrsp.user;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.common.PagedResponse;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public PagedResponse<UserDto> searchUsers(String q, Role role, Boolean active, int page, int size) {
        Page<UserDto> result = userRepository.search(q, role, active, PageRequest.of(page, size))
                .map(UserDto::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<UserDto> getUsersByRole(Role role) {
        return userRepository.findByRoleAndActiveTrue(role).stream()
                .map(UserDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        User user = findEntityById(id);
        return UserDto.from(user);
    }

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists: " + email);
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .role(request.getRole())
                .active(request.isActive())
                .build();

        User saved = userRepository.save(user);
        auditLogService.log("CREATE_USER", "User", saved.getId(),
                "Created user " + saved.getUsername() + " with role " + saved.getRole());
        return UserDto.from(saved);
    }

    @Transactional
    public UserDto updateUser(Long id, UpdateUserRequest request) {
        User user = findEntityById(id);
        String email = request.getEmail().trim().toLowerCase();

        userRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Email already exists: " + email);
            }
        });

        validateAdminProtection(user, request.getRole(), request.isActive());

        boolean roleOrStatusChanged = user.getRole() != request.getRole() || user.isActive() != request.isActive();

        user.setEmail(email);
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        user.setActive(request.isActive());
        if (roleOrStatusChanged) {
            user.incrementTokenVersion();
        }

        User saved = userRepository.save(user);
        auditLogService.log("UPDATE_USER", "User", saved.getId(),
                "Updated user " + saved.getUsername() + " (role=" + saved.getRole() + ", active=" + saved.isActive() + ")");
        return UserDto.from(saved);
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = findEntityById(id);
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        auditLogService.log("RESET_PASSWORD", "User", user.getId(),
                "Password reset for user " + user.getUsername());
    }

    @Transactional
    public UserDto toggleActive(Long id, boolean active) {
        User user = findEntityById(id);
        validateAdminProtection(user, user.getRole(), active);
        if (user.isActive() != active) {
            user.incrementTokenVersion();
        }
        user.setActive(active);
        User saved = userRepository.save(user);
        auditLogService.log(active ? "ACTIVATE_USER" : "DEACTIVATE_USER", "User", saved.getId(),
                (active ? "Activated" : "Deactivated") + " user " + saved.getUsername());
        return UserDto.from(saved);
    }

    @Transactional(readOnly = true)
    public User findEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
    }

    private void validateAdminProtection(User target, Role nextRole, boolean nextActive) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (target.getId().equals(currentUserId)) {
            if (!nextActive) {
                throw new BadRequestException("You cannot deactivate your own account");
            }
            if (target.getRole() == Role.SUPER_ADMIN && nextRole != Role.SUPER_ADMIN) {
                throw new BadRequestException("You cannot remove your own SUPER_ADMIN role");
            }
        }
        if (target.getRole() == Role.SUPER_ADMIN && target.isActive()
                && (nextRole != Role.SUPER_ADMIN || !nextActive)) {
            long activeAdmins = userRepository.countByRoleAndActiveTrue(Role.SUPER_ADMIN);
            if (activeAdmins <= 1) {
                throw new BadRequestException("At least one active SUPER_ADMIN account is required");
            }
        }
    }
}
