package com.blissapex.hrsp.auth;

import com.blissapex.hrsp.user.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    @Builder.Default
    private String tokenType = "Bearer";
    private long expiresInMs;
    private UserSessionDto user;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserSessionDto {
        private Long userId;
        private Long employeeId;
        private String employeeCode;
        private String username;
        private String email;
        private String fullName;
        private Role role;
        private String departmentName;
        private String designationTitle;
    }
}
