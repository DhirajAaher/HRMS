package com.blissapex.hrsp;

import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.designation.Designation;
import com.blissapex.hrsp.designation.DesignationRepository;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.leave.LeaveBalance;
import com.blissapex.hrsp.leave.LeaveBalanceRepository;
import com.blissapex.hrsp.leave.LeaveType;
import com.blissapex.hrsp.leave.LeaveTypeRepository;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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
class HrspBusinessRulesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private LeaveTypeRepository leaveTypeRepository;
    @Autowired private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String hrToken;
    private String managerToken;
    private String empToken;
    private String otherEmpToken;

    private Employee managerEmp;
    private Employee teamEmp;
    private Employee unrelatedEmp;
    private LeaveType casualLeave;
    private Department engDept;
    private Designation sweDesig;

    @BeforeEach
    void setUp() throws Exception {
        if (userRepository.count() > 0) {
            return;
        }

        engDept = departmentRepository.save(Department.builder()
                .code("ENG").name("Engineering").description("Software").active(true).build());
        Department hrDept = departmentRepository.save(Department.builder()
                .code("HR").name("Human Resources").description("People").active(true).build());
        sweDesig = designationRepository.save(Designation.builder()
                .code("SWE").title("Software Engineer").level("Mid").department(engDept).active(true).build());

        User adminUser = userRepository.save(User.builder()
                .username("admin").email("admin@test.com").password(passwordEncoder.encode("Pass@123"))
                .fullName("Super Admin").role(Role.SUPER_ADMIN).active(true).build());
        User hrUser = userRepository.save(User.builder()
                .username("hr").email("hr@test.com").password(passwordEncoder.encode("Pass@123"))
                .fullName("HR Admin").role(Role.HR_ADMIN).active(true).build());
        User mgrUser = userRepository.save(User.builder()
                .username("mgr").email("mgr@test.com").password(passwordEncoder.encode("Pass@123"))
                .fullName("Team Manager").role(Role.MANAGER).active(true).build());
        User empUser = userRepository.save(User.builder()
                .username("emp1").email("emp1@test.com").password(passwordEncoder.encode("Pass@123"))
                .fullName("Team Employee").role(Role.EMPLOYEE).active(true).build());
        User otherUser = userRepository.save(User.builder()
                .username("emp2").email("emp2@test.com").password(passwordEncoder.encode("Pass@123"))
                .fullName("Other Employee").role(Role.EMPLOYEE).active(true).build());

        Employee hrEmp = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-002").firstName("HR").lastName("Admin").email("hr@test.com")
                .joiningDate(LocalDate.of(2023, 1, 1)).status(EmploymentStatus.ACTIVE)
                .department(hrDept).user(hrUser).build());
        managerEmp = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-003").firstName("Team").lastName("Manager").email("mgr@test.com")
                .joiningDate(LocalDate.of(2023, 1, 1)).status(EmploymentStatus.ACTIVE)
                .department(engDept).designation(sweDesig).user(mgrUser).build());
        teamEmp = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-004").firstName("Team").lastName("Employee").email("emp1@test.com")
                .nationalId("PAN9999XYZ").bankAccountNumber("123456789012")
                .joiningDate(LocalDate.of(2024, 1, 1)).status(EmploymentStatus.ACTIVE)
                .department(engDept).designation(sweDesig).manager(managerEmp).user(empUser).build());
        unrelatedEmp = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-005").firstName("Other").lastName("Employee").email("emp2@test.com")
                .joiningDate(LocalDate.of(2024, 1, 1)).status(EmploymentStatus.ACTIVE)
                .department(hrDept).manager(hrEmp).user(otherUser).build());

        casualLeave = leaveTypeRepository.save(LeaveType.builder()
                .code("CL").name("Casual Leave").defaultDaysPerYear(12).paid(true).active(true).build());
    }

    private void initTokens() throws Exception {
        if (adminToken == null) {
            adminToken = login("admin", "Pass@123");
            hrToken = login("hr", "Pass@123");
            managerToken = login("mgr", "Pass@123");
            empToken = login("emp1", "Pass@123");
            otherEmpToken = login("emp2", "Pass@123");
        }
        // Re-fetch teamEmp/unrelatedEmp/casualLeave ids cleanly across tests
        managerEmp = employeeRepository.findByEmployeeCodeIgnoreCase("EMP-003").orElseThrow();
        teamEmp = employeeRepository.findByEmployeeCodeIgnoreCase("EMP-004").orElseThrow();
        unrelatedEmp = employeeRepository.findByEmployeeCodeIgnoreCase("EMP-005").orElseThrow();
        casualLeave = leaveTypeRepository.findByCodeIgnoreCase("CL").orElseThrow();
        engDept = departmentRepository.findByCodeIgnoreCase("ENG").orElseThrow();
        sweDesig = designationRepository.findByCodeIgnoreCase("SWE").orElseThrow();
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void authenticationAndSecurityRulesWork() throws Exception {
        initTokens();

        // Unauthenticated blocked
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());

        // Bad password rejected
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", "admin",
                                "password", "WrongPass"
                        ))))
                .andExpect(status().isUnauthorized());

        // Employee cannot access another employee's record
        mockMvc.perform(get("/api/employees/" + unrelatedEmp.getId())
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        // Manager can view assigned team member (masked sensitive fields) but NOT unrelated employee
        mockMvc.perform(get("/api/employees/" + teamEmp.getId())
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nationalId").value("****9XYZ"))
                .andExpect(jsonPath("$.data.bankAccountNumber").value("****9012"));

        mockMvc.perform(get("/api/employees/" + unrelatedEmp.getId())
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeUniquenessAndAttendanceNoDuplicateRuleWork() throws Exception {
        initTokens();

        // Duplicate employee code rejected
        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeCode", "EMP-004",
                                "firstName", "Dup",
                                "lastName", "User",
                                "email", "unique.dup@test.com",
                                "joiningDate", "2026-01-10",
                                "departmentId", engDept.getId(),
                                "designationId", sweDesig.getId()
                        ))))
                .andExpect(status().isConflict());

        // Check-in succeeds once, second check-in on same day rejected
        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Morning\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-004"));

        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Duplicate\"}"))
                .andExpect(status().isConflict());

        // Check-out computes working hours
        mockMvc.perform(post("/api/attendance/check-out")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Evening\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.workingHours").exists());
    }

    @Test
    void leaveRulesPreventSelfApprovalEnforceTeamScopeAndDeductBalanceOnce() throws Exception {
        initTokens();

        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = LocalDate.now().plusDays(11);

        // Team employee applies for 2 days leave
        MvcResult applyRes = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leaveTypeId", casualLeave.getId(),
                                "startDate", start.toString(),
                                "endDate", end.toString(),
                                "reason", "Planned trip"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalDays").value(2))
                .andReturn();

        long leaveId = objectMapper.readTree(applyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Manager applies for own leave and tries to self-approve -> Forbidden!
        MvcResult mgrApplyRes = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leaveTypeId", casualLeave.getId(),
                                "startDate", start.plusDays(5).toString(),
                                "endDate", start.plusDays(5).toString(),
                                "reason", "Personal"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long mgrLeaveId = objectMapper.readTree(mgrApplyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(patch("/api/leaves/" + mgrLeaveId + "/approve")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        // Unrelated employee applies for leave; Manager CANNOT approve someone outside their team!
        MvcResult otherApplyRes = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + otherEmpToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leaveTypeId", casualLeave.getId(),
                                "startDate", start.plusDays(7).toString(),
                                "endDate", start.plusDays(7).toString(),
                                "reason", "Errand"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long otherLeaveId = objectMapper.readTree(otherApplyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(patch("/api/leaves/" + otherLeaveId + "/approve")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        // Manager approves team employee's leave -> deducts 2 days once
        mockMvc.perform(patch("/api/leaves/" + leaveId + "/approve")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.balanceDeducted").value(true));

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(teamEmp.getId(), casualLeave.getId(), start.getYear())
                .orElseThrow();
        assertThat(balance.getUsedDays()).isEqualTo(2);
        assertThat(balance.getRemainingDays()).isEqualTo(10);

        // Re-approving same leave fails and does NOT deduct again
        mockMvc.perform(patch("/api/leaves/" + leaveId + "/approve")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isBadRequest());

        LeaveBalance balanceAfter = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(teamEmp.getId(), casualLeave.getId(), start.getYear())
                .orElseThrow();
        assertThat(balanceAfter.getUsedDays()).isEqualTo(2);
    }

    @Test
    void payrollPreventsDuplicateMonthAndProtectsPayslips() throws Exception {
        initTokens();

        // Configure salary structure for teamEmp
        mockMvc.perform(post("/api/payroll/salary-structures")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("employeeId", teamEmp.getId()),
                                Map.entry("basicSalary", 50000),
                                Map.entry("hra", 20000),
                                Map.entry("transportAllowance", 3000),
                                Map.entry("medicalAllowance", 2000),
                                Map.entry("specialAllowance", 5000),
                                Map.entry("providentFund", 6000),
                                Map.entry("professionalTax", 200),
                                Map.entry("taxDeduction", 3800),
                                Map.entry("otherDeductions", 0),
                                Map.entry("effectiveFrom", "2026-01-01"),
                                Map.entry("active", true)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grossSalary").value(80000))
                .andExpect(jsonPath("$.data.netSalary").value(70000));

        // Generate payroll for 2026-11
        MvcResult payRes = mockMvc.perform(post("/api/payroll/generate")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", teamEmp.getId(),
                                "year", 2026,
                                "month", 11,
                                "bonus", 5000
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.netSalary").value(75000))
                .andReturn();

        long payslipId = objectMapper.readTree(payRes.getResponse().getContentAsString())
                .path("data").path("payslipId").asLong();

        // Duplicate payroll for same employee & month rejected
        mockMvc.perform(post("/api/payroll/generate")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", teamEmp.getId(),
                                "year", 2026,
                                "month", 11
                        ))))
                .andExpect(status().isConflict());

        // Owner employee can view their payslip, other employee is forbidden
        mockMvc.perform(get("/api/payroll/payslips/" + payslipId)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.netSalary").value(75000));

        mockMvc.perform(get("/api/payroll/payslips/" + payslipId)
                        .header("Authorization", "Bearer " + otherEmpToken))
                .andExpect(status().isForbidden());

        // Dashboard and Reports work
        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEmployees").isNumber());

        mockMvc.perform(get("/api/reports/payroll?year=2026&month=11")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRecords").value(1));
    }

    @Test
    void recruitmentPerformanceNotificationsAndSettingsWork() throws Exception {
        initTokens();

        // Recruitment: job opening, candidate, application
        MvcResult jobRes = mockMvc.perform(post("/api/recruitment/jobs")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "jobCode", "JOB-901",
                                "title", "Backend Developer",
                                "departmentId", engDept.getId(),
                                "designationId", sweDesig.getId(),
                                "openingsCount", 1,
                                "description", "Build APIs"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult candRes = mockMvc.perform(post("/api/recruitment/candidates")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Aarav Patel",
                                "email", "aarav.patel@example.com",
                                "skills", "Java, Spring Boot"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long candId = objectMapper.readTree(candRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult appRes = mockMvc.perform(post("/api/recruitment/applications")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "jobOpeningId", jobId,
                                "candidateId", candId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(patch("/api/recruitment/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "INTERVIEW",
                                "rating", 5
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INTERVIEW"));

        // Performance: Manager reviews teamEmp, cannot review unrelatedEmp
        mockMvc.perform(post("/api/performance")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", unrelatedEmp.getId(),
                                "reviewPeriod", "Q4 2026",
                                "goals", "Ship features",
                                "rating", 4.0
                        ))))
                .andExpect(status().isForbidden());

        MvcResult revRes = mockMvc.perform(post("/api/performance")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", teamEmp.getId(),
                                "reviewPeriod", "Q4 2026",
                                "goals", "Improve test coverage",
                                "feedback", "Great progress",
                                "rating", 4.5
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long revId = objectMapper.readTree(revRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(patch("/api/performance/" + revId + "/acknowledge")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeComments\":\"Thank you!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACKNOWLEDGED"));

        // Broadcast notification & unread count
        mockMvc.perform(post("/api/notifications/announcement")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Holiday Notice",
                                "message", "Office closed Friday"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.recipientCount").value(5));

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(org.hamcrest.Matchers.greaterThan(0)));

        // Super Admin endpoints: audit logs & settings
        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());

        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/settings")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyName").exists());
    }

    @Test
    void departmentManagerSeesDepartmentEmployeesAndEmployeeUpdateSyncsUser() throws Exception {
        initTokens();

        // Create an Engineering employee without direct managerId
        MvcResult createRes = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("employeeCode", "EMP-099"),
                                Map.entry("firstName", "Dept"),
                                Map.entry("lastName", "Member"),
                                Map.entry("email", "dept.member@test.com"),
                                Map.entry("joiningDate", "2026-02-01"),
                                Map.entry("departmentId", engDept.getId()),
                                Map.entry("designationId", sweDesig.getId()),
                                Map.entry("createUserAccount", true),
                                Map.entry("username", "deptmember"),
                                Map.entry("password", "Pass@123"),
                                Map.entry("role", "EMPLOYEE")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long deptMemberId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Before assigning managerEmp as Engineering department manager, manager cannot see EMP-099
        mockMvc.perform(get("/api/employees/" + deptMemberId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        // Assign managerEmp as Engineering department manager
        mockMvc.perform(patch("/api/departments/" + engDept.getId() + "/manager?managerId=" + managerEmp.getId())
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk());

        // Now manager sees EMP-099 in directory and team
        mockMvc.perform(get("/api/employees/" + deptMemberId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-099"));

        mockMvc.perform(get("/api/employees/team")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.employeeCode=='EMP-099')]").exists());

        // Updating employee name syncs linked user fullName
        mockMvc.perform(put("/api/employees/" + deptMemberId)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeCode", "EMP-099",
                                "firstName", "Updated",
                                "lastName", "Member",
                                "email", "updated.member@test.com",
                                "joiningDate", "2026-02-01",
                                "departmentId", engDept.getId(),
                                "designationId", sweDesig.getId()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Updated Member"));

        User synced = userRepository.findByUsernameIgnoreCase("deptmember").orElseThrow();
        assertThat(synced.getFullName()).isEqualTo("Updated Member");
        assertThat(synced.getEmail()).isEqualTo("updated.member@test.com");
    }
}
