package com.blissapex.hrsp;

import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.security.SensitiveDataEncryptor;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityHardeningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Department dept;

    @BeforeEach
    void setUp() {
        dept = departmentRepository.findByCodeIgnoreCase("SEC_ENG")
                .orElseGet(() -> departmentRepository.save(Department.builder()
                        .code("SEC_ENG").name("Security Eng").active(true).build()));

        if (userRepository.findByUsernameIgnoreCase("sec_admin").isEmpty()) {
            userRepository.save(User.builder()
                    .username("sec_admin").email("sec_admin@test.com")
                    .password(passwordEncoder.encode("Pass@123"))
                    .fullName("Sec Admin").role(Role.SUPER_ADMIN).active(true).build());
        }
        if (userRepository.findByUsernameIgnoreCase("sec_user").isEmpty()) {
            User empUser = userRepository.save(User.builder()
                    .username("sec_user").email("sec_user@test.com")
                    .password(passwordEncoder.encode("Pass@123"))
                    .fullName("Sec User").role(Role.EMPLOYEE).active(true).build());
            employeeRepository.save(Employee.builder()
                    .employeeCode("SEC-001").firstName("Sec").lastName("User")
                    .email("sec_user@test.com")
                    .nationalId("SECDE1234F").bankAccountNumber("998877665544").ifscCode("SBIN0000123")
                    .joiningDate(LocalDate.of(2026, 1, 1)).status(EmploymentStatus.ACTIVE)
                    .department(dept).user(empUser).build());
        }
        if (userRepository.findByUsernameIgnoreCase("sec_lock").isEmpty()) {
            userRepository.save(User.builder()
                    .username("sec_lock").email("sec_lock@test.com")
                    .password(passwordEncoder.encode("Pass@123"))
                    .fullName("Sec Lock").role(Role.EMPLOYEE).active(true).build());
        }
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void sensitivePiiFieldsAreEncryptedInMysqlAndBackwardsCompatibleWithPlaintext() throws Exception {
        String adminToken = login("sec_admin", "Pass@123");

        MvcResult createRes = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("employeeCode", "SEC-PII-1"),
                                Map.entry("firstName", "Pii"),
                                Map.entry("lastName", "Protected"),
                                Map.entry("email", "pii.protected@test.com"),
                                Map.entry("nationalId", "ABCDE9876Z"),
                                Map.entry("bankAccountNumber", "112233445566"),
                                Map.entry("ifscCode", "HDFC0009999"),
                                Map.entry("joiningDate", "2026-03-01"),
                                Map.entry("departmentId", dept.getId())
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nationalId").value("ABCDE9876Z"))
                .andExpect(jsonPath("$.data.bankAccountNumber").value("112233445566"))
                .andExpect(jsonPath("$.data.ifscCode").value("HDFC0009999"))
                .andReturn();

        long createdId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Raw database columns must hold AES-GCM ciphertext, not plaintext
        Map<String, Object> rawRow = jdbcTemplate.queryForMap(
                "SELECT national_id, bank_account_number, ifsc_code FROM employees WHERE id = ?",
                createdId
        );
        assertThat((String) rawRow.get("national_id")).startsWith(SensitiveDataEncryptor.PREFIX);
        assertThat((String) rawRow.get("national_id")).doesNotContain("ABCDE9876Z");
        assertThat((String) rawRow.get("bank_account_number")).startsWith(SensitiveDataEncryptor.PREFIX);
        assertThat((String) rawRow.get("bank_account_number")).doesNotContain("112233445566");
        assertThat((String) rawRow.get("ifsc_code")).startsWith(SensitiveDataEncryptor.PREFIX);

        // Legacy plaintext row already in MySQL must still read transparently
        jdbcTemplate.update(
                "UPDATE employees SET national_id = ?, bank_account_number = ?, ifsc_code = ? WHERE id = ?",
                "LEGACY1234", "999988887777", "ICIC0000111", createdId
        );

        mockMvc.perform(get("/api/employees/" + createdId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nationalId").value("LEGACY1234"))
                .andExpect(jsonPath("$.data.bankAccountNumber").value("999988887777"))
                .andExpect(jsonPath("$.data.ifscCode").value("ICIC0000111"));
    }

    @Test
    void logoutAndPasswordChangeImmediatelyRevokeActiveJwtAndSetSecurityHeaders() throws Exception {
        String tokenBeforeLogout = login("sec_user", "Pass@123");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenBeforeLogout))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));

        // Logout increments tokenVersion, immediately revoking the issued JWT
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + tokenBeforeLogout))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenBeforeLogout))
                .andExpect(status().isUnauthorized());

        // Fresh login works; changing password revokes that JWT too
        String tokenBeforePwChange = login("sec_user", "Pass@123");
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + tokenBeforePwChange)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "Pass@123",
                                "newPassword", "NewPass@456"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenBeforePwChange))
                .andExpect(status().isUnauthorized());

        // New password works cleanly
        String freshToken = login("sec_user", "NewPass@456");
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk());
    }

    @Test
    void bruteForceLoginAttemptsAreRateLimitedWith429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", "198.51.100.77")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "usernameOrEmail", "sec_lock",
                                    "password", "WrongPassword!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt must be blocked even with the correct password
        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "sec_lock",
                                "password", "Pass@123"
                        ))))
                .andExpect(status().isTooManyRequests());
    }
}
