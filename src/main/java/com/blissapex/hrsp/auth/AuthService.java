package com.blissapex.hrsp.auth;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.config.JwtProperties;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.security.JwtService;
import com.blissapex.hrsp.security.LoginAttemptService;
import com.blissapex.hrsp.security.SecurityUser;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final LoginAttemptService loginAttemptService;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        return login(request, "local");
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String clientIp) {
        String identifier = request.getUsernameOrEmail().trim();
        loginAttemptService.checkAllowed(identifier, clientIp);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(identifier, request.getPassword())
            );
        } catch (AuthenticationException ex) {
            loginAttemptService.recordFailure(identifier, clientIp);
            throw ex;
        }

        loginAttemptService.recordSuccess(identifier, clientIp);

        SecurityUser principal = (SecurityUser) authentication.getPrincipal();
        User user = userRepository.findById(principal.getUserId()).orElseThrow();
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtService.generateToken(principal);
        auditLogService.log("LOGIN", "User", user.getId(), "User logged in: " + user.getUsername());

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(jwtProperties.getExpirationMs())
                .user(buildSessionDto(principal))
                .build();
    }

    @Transactional(readOnly = true)
    public LoginResponse.UserSessionDto getCurrentSession() {
        return buildSessionDto(SecurityUtils.getCurrentUser());
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        SecurityUser current = SecurityUtils.getCurrentUser();
        User user = userRepository.findById(current.getUserId()).orElseThrow();

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        auditLogService.log("CHANGE_PASSWORD", "User", user.getId(), "User changed password");
    }

    @Transactional
    public void logout() {
        SecurityUser current = SecurityUtils.getCurrentUser();
        userRepository.findById(current.getUserId()).ifPresent(user -> {
            user.incrementTokenVersion();
            userRepository.save(user);
        });
        auditLogService.log("LOGOUT", "User", current.getUserId(), "User logged out: " + current.getUsername());
    }

    private LoginResponse.UserSessionDto buildSessionDto(SecurityUser principal) {
        Employee emp = employeeRepository.findByUserIdWithDetails(principal.getUserId()).orElse(null);
        return LoginResponse.UserSessionDto.builder()
                .userId(principal.getUserId())
                .employeeId(emp != null ? emp.getId() : principal.getEmployeeId())
                .employeeCode(emp != null ? emp.getEmployeeCode() : null)
                .username(principal.getUsername())
                .email(principal.getEmail())
                .fullName(principal.getFullName())
                .role(principal.getRole())
                .departmentName(emp != null && emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .designationTitle(emp != null && emp.getDesignation() != null ? emp.getDesignation().getTitle() : null)
                .build();
    }
}
