package com.blissapex.hrsp;

import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.onboarding.DriveStorageService;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OnboardingSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean
    private DriveStorageService driveStorageService;

    private String hrToken;
    private String mgrToken;
    private String empToken;
    private String otherEmpToken;
    private Employee targetEmp;

    @BeforeEach
    void setUp() throws Exception {
        when(driveStorageService.isConfigured()).thenReturn(true);
        when(driveStorageService.uploadFile(any(), anyString(), anyString(), anyString(), any()))
                .thenReturn(new DriveStorageService.DriveUploadResult(
                        "drive-file-123",
                        "drive-folder-abc",
                        "https://drive.google.com/file/d/drive-file-123/view"
                ));
        when(driveStorageService.downloadFile("drive-file-123"))
                .thenReturn("%PDF-1.4\nSample Verified PDF".getBytes(StandardCharsets.UTF_8));

        if (userRepository.findByUsernameIgnoreCase("onb_emp").isEmpty()) {
            Department dept = departmentRepository.findByCodeIgnoreCase("ONB_ENG")
                    .orElseGet(() -> departmentRepository.save(Department.builder()
                            .code("ONB_ENG").name("Onboarding Eng").active(true).build()));

            User hrUser = userRepository.save(User.builder()
                    .username("onb_hr").email("onb_hr@test.com").password(passwordEncoder.encode("Pass@123"))
                    .fullName("Onboarding HR").role(Role.HR_ADMIN).active(true).build());
            User mgrUser = userRepository.save(User.builder()
                    .username("onb_mgr").email("onb_mgr@test.com").password(passwordEncoder.encode("Pass@123"))
                    .fullName("Onboarding Mgr").role(Role.MANAGER).active(true).build());
            User empUser = userRepository.save(User.builder()
                    .username("onb_emp").email("onb_emp@test.com").password(passwordEncoder.encode("Pass@123"))
                    .fullName("Onboarding Emp").role(Role.EMPLOYEE).active(true).build());
            User otherUser = userRepository.save(User.builder()
                    .username("onb_other").email("onb_other@test.com").password(passwordEncoder.encode("Pass@123"))
                    .fullName("Other Emp").role(Role.EMPLOYEE).active(true).build());

            employeeRepository.save(Employee.builder()
                    .employeeCode("ONB-HR").firstName("Onboarding").lastName("HR").email("onb_hr@test.com")
                    .joiningDate(LocalDate.of(2025, 1, 1)).status(EmploymentStatus.ACTIVE)
                    .department(dept).user(hrUser).build());
            Employee mgr = employeeRepository.save(Employee.builder()
                    .employeeCode("ONB-MGR").firstName("Onboarding").lastName("Mgr").email("onb_mgr@test.com")
                    .joiningDate(LocalDate.of(2025, 1, 1)).status(EmploymentStatus.ACTIVE)
                    .department(dept).user(mgrUser).build());
            targetEmp = employeeRepository.save(Employee.builder()
                    .employeeCode("ONB-EMP1").firstName("Onboarding").lastName("Emp").email("onb_emp@test.com")
                    .joiningDate(LocalDate.of(2026, 1, 1)).status(EmploymentStatus.ACTIVE)
                    .department(dept).manager(mgr).user(empUser).build());
            employeeRepository.save(Employee.builder()
                    .employeeCode("ONB-EMP2").firstName("Other").lastName("Emp").email("onb_other@test.com")
                    .joiningDate(LocalDate.of(2026, 1, 1)).status(EmploymentStatus.ACTIVE)
                    .department(dept).manager(mgr).user(otherUser).build());
        } else {
            targetEmp = employeeRepository.findByEmployeeCodeIgnoreCase("ONB-EMP1").orElseThrow();
        }

        hrToken = login("onb_hr", "Pass@123");
        mgrToken = login("onb_mgr", "Pass@123");
        empToken = login("onb_emp", "Pass@123");
        otherEmpToken = login("onb_other", "Pass@123");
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
    void onboardingUploadGoogleDriveSecurityAndHrVerificationFlowWorks() throws Exception {
        // 1. Employee saves personal, bank, and policy steps
        mockMvc.perform(put("/api/onboarding/me/steps")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("phone", "+91 9876543210"),
                                Map.entry("address", "Bengaluru"),
                                Map.entry("emergencyContactName", "Parent"),
                                Map.entry("emergencyContactPhone", "+91 9999999999"),
                                Map.entry("nationalId", "ABCDE1234F"),
                                Map.entry("bankAccountNumber", "123456789012"),
                                Map.entry("ifscCode", "HDFC0000123"),
                                Map.entry("policyAcknowledged", true)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.personalInfoCompleted").value(true))
                .andExpect(jsonPath("$.data.bankTaxInfoCompleted").value(true))
                .andExpect(jsonPath("$.data.policyAcknowledged").value(true))
                .andExpect(jsonPath("$.data.completionPercentage").value(75));

        // 2. Reject spoofed PDF (wrong magic bytes) & disallowed extension
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "malware.pdf", "application/pdf", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/onboarding/me/documents")
                        .file(spoofedPdf)
                        .param("documentType", "GOVERNMENT_ID")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile disallowedFile = new MockMultipartFile(
                "file", "script.html", "text/html", "<html></html>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/onboarding/me/documents")
                        .file(disallowedFile)
                        .param("documentType", "GOVERNMENT_ID")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isBadRequest());

        // 3. Valid PDF uploads to Google Drive and returns metadata + Drive link
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "aadhaar.pdf", "application/pdf", "%PDF-1.4\nValid PDF".getBytes(StandardCharsets.UTF_8));
        MvcResult uploadRes = mockMvc.perform(multipart("/api/onboarding/me/documents")
                        .file(validPdf)
                        .param("documentType", "GOVERNMENT_ID")
                        .param("title", "Aadhaar Card")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.driveFileId").value("drive-file-123"))
                .andExpect(jsonPath("$.data.driveWebViewLink").value("https://drive.google.com/file/d/drive-file-123/view"))
                .andReturn();

        long docId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 4. Employee submits onboarding
        mockMvc.perform(post("/api/onboarding/me/submit")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.completionPercentage").value(100));

        // 5. Security: Manager and another Employee CANNOT access PII onboarding or Google Drive links
        mockMvc.perform(get("/api/onboarding/employees")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/onboarding/employees/" + targetEmp.getId())
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/onboarding/documents/" + docId + "/link")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/onboarding/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + otherEmpToken))
                .andExpect(status().isForbidden());

        // 6. HR Admin CAN view onboarding summary, Google Drive link, download bytes, verify document & complete onboarding
        mockMvc.perform(get("/api/onboarding/employees")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.employeeCode=='ONB-EMP1')].status").value("SUBMITTED"));

        mockMvc.perform(get("/api/onboarding/documents/" + docId + "/link")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.driveWebViewLink").value("https://drive.google.com/file/d/drive-file-123/view"));

        mockMvc.perform(get("/api/onboarding/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(patch("/api/onboarding/documents/" + docId + "/verify")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\",\"comments\":\"Verified ID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        // Verified document cannot be deleted by employee
        mockMvc.perform(delete("/api/onboarding/me/documents/" + docId)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isBadRequest());

        // HR marks onboarding COMPLETED
        mockMvc.perform(patch("/api/onboarding/employees/" + targetEmp.getId() + "/review")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"hrComments\":\"Welcome aboard!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }
}
