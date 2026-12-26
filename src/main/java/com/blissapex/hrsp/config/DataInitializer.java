package com.blissapex.hrsp.config;

import com.blissapex.hrsp.attendance.Attendance;
import com.blissapex.hrsp.attendance.AttendanceRepository;
import com.blissapex.hrsp.attendance.AttendanceStatus;
import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.designation.Designation;
import com.blissapex.hrsp.designation.DesignationRepository;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.employee.Gender;
import com.blissapex.hrsp.leave.*;
import com.blissapex.hrsp.notification.NotificationService;
import com.blissapex.hrsp.notification.NotificationType;
import com.blissapex.hrsp.payroll.*;
import com.blissapex.hrsp.performance.PerformanceReview;
import com.blissapex.hrsp.performance.PerformanceReviewRepository;
import com.blissapex.hrsp.performance.ReviewStatus;
import com.blissapex.hrsp.recruitment.*;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@Order(10)
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final CompanySettingsService companySettingsService;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceRepository attendanceRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final PayrollRepository payrollRepository;
    private final PayslipRepository payslipRepository;
    private final JobOpeningRepository jobOpeningRepository;
    private final CandidateRepository candidateRepository;
    private final ApplicationRepository applicationRepository;
    private final PerformanceReviewRepository performanceReviewRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        companySettingsService.getOrCreateEntity();

        if (userRepository.count() > 0) {
            return;
        }

        // 1. Departments
        Department eng = departmentRepository.save(Department.builder()
                .code("ENG").name("Engineering").description("Software development, QA, and cloud infrastructure").active(true).build());
        Department hr = departmentRepository.save(Department.builder()
                .code("HR").name("Human Resources").description("Talent acquisition, people operations, and payroll").active(true).build());
        Department fin = departmentRepository.save(Department.builder()
                .code("FIN").name("Finance & Payroll").description("Accounting, compliance, and compensation").active(true).build());
        Department sls = departmentRepository.save(Department.builder()
                .code("SLS").name("Sales & Growth").description("Enterprise partnerships and revenue growth").active(true).build());

        // 2. Designations
        Designation cto = designationRepository.save(Designation.builder()
                .code("DIR_ENG").title("Director of Engineering").level("Executive").department(eng).active(true).build());
        Designation hrLead = designationRepository.save(Designation.builder()
                .code("HR_MGR").title("HR Lead").level("Lead").department(hr).active(true).build());
        Designation engMgr = designationRepository.save(Designation.builder()
                .code("ENG_MGR").title("Engineering Manager").level("Manager").department(eng).active(true).build());
        Designation srSwe = designationRepository.save(Designation.builder()
                .code("SR_SWE").title("Senior Software Engineer").level("Senior").department(eng).active(true).build());
        Designation swe = designationRepository.save(Designation.builder()
                .code("SWE").title("Software Engineer").level("Mid").department(eng).active(true).build());
        Designation finAnalyst = designationRepository.save(Designation.builder()
                .code("FIN_ANL").title("Finance Analyst").level("Mid").department(fin).active(true).build());
        Designation slsExec = designationRepository.save(Designation.builder()
                .code("SLS_EXEC").title("Account Executive").level("Mid").department(sls).active(true).build());

        // 3. Users
        User uAdmin = saveUser("superadmin", "superadmin@blissapex.com", "Admin@123", "Arjun Mehta", Role.SUPER_ADMIN);
        User uHr = saveUser("hradmin", "hr@blissapex.com", "Hr@12345", "Priya Nair", Role.HR_ADMIN);
        User uMgr = saveUser("manager", "manager@blissapex.com", "Mgr@12345", "Rohan Sharma", Role.MANAGER);
        User uEmp = saveUser("employee", "ananya.verma@blissapex.com", "Emp@12345", "Ananya Verma", Role.EMPLOYEE);
        User uEmp2 = saveUser("kabir", "kabir.kapoor@blissapex.com", "Emp@12345", "Kabir Kapoor", Role.EMPLOYEE);
        User uEmp3 = saveUser("sneha", "sneha.iyer@blissapex.com", "Emp@12345", "Sneha Iyer", Role.EMPLOYEE);

        // 4. Employees
        Employee eAdmin = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0001").firstName("Arjun").lastName("Mehta").email("superadmin@blissapex.com")
                .phone("+91 98450 11001").dateOfBirth(LocalDate.of(1986, 4, 12)).gender(Gender.MALE)
                .address("Indiranagar, Bengaluru").emergencyContactName("Meera Mehta").emergencyContactPhone("+91 98450 11000")
                .nationalId("ABCDE1234F").bankAccountNumber("501000441122").ifscCode("HDFC0000123")
                .joiningDate(LocalDate.of(2021, 1, 15)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Bengaluru HQ").department(eng).designation(cto).user(uAdmin).build());

        Employee eHr = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0002").firstName("Priya").lastName("Nair").email("hr@blissapex.com")
                .phone("+91 98450 22002").dateOfBirth(LocalDate.of(1990, 8, 21)).gender(Gender.FEMALE)
                .address("Koramangala, Bengaluru").emergencyContactName("Vikram Nair").emergencyContactPhone("+91 98450 22000")
                .nationalId("BCDEF2345G").bankAccountNumber("501000552233").ifscCode("HDFC0000123")
                .joiningDate(LocalDate.of(2022, 3, 1)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Bengaluru HQ").department(hr).designation(hrLead).manager(eAdmin).user(uHr).build());

        Employee eMgr = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0003").firstName("Rohan").lastName("Sharma").email("manager@blissapex.com")
                .phone("+91 98450 33003").dateOfBirth(LocalDate.of(1991, 11, 5)).gender(Gender.MALE)
                .address("HSR Layout, Bengaluru").emergencyContactName("Neha Sharma").emergencyContactPhone("+91 98450 33000")
                .nationalId("CDEFG3456H").bankAccountNumber("501000663344").ifscCode("ICIC0000456")
                .joiningDate(LocalDate.of(2022, 7, 10)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Bengaluru HQ").department(eng).designation(engMgr).manager(eAdmin).user(uMgr).build());

        Employee eEmp = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0004").firstName("Ananya").lastName("Verma").email("ananya.verma@blissapex.com")
                .phone("+91 98450 44004").dateOfBirth(LocalDate.of(1996, 2, 18)).gender(Gender.FEMALE)
                .address("Whitefield, Bengaluru").emergencyContactName("Rajesh Verma").emergencyContactPhone("+91 98450 44000")
                .nationalId("DEFGH4567J").bankAccountNumber("501000774455").ifscCode("ICIC0000456")
                .joiningDate(LocalDate.of(2023, 6, 5)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Bengaluru HQ").department(eng).designation(srSwe).manager(eMgr).user(uEmp).build());

        Employee eEmp2 = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0005").firstName("Kabir").lastName("Kapoor").email("kabir.kapoor@blissapex.com")
                .phone("+91 98450 55005").dateOfBirth(LocalDate.of(1997, 9, 30)).gender(Gender.MALE)
                .address("Marathahalli, Bengaluru").emergencyContactName("Suman Kapoor").emergencyContactPhone("+91 98450 55000")
                .nationalId("EFGHJ5678K").bankAccountNumber("501000885566").ifscCode("SBIN0000789")
                .joiningDate(LocalDate.of(2024, 2, 12)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Bengaluru HQ").department(eng).designation(swe).manager(eMgr).user(uEmp2).build());

        Employee eEmp3 = employeeRepository.save(Employee.builder()
                .employeeCode("EMP-0006").firstName("Sneha").lastName("Iyer").email("sneha.iyer@blissapex.com")
                .phone("+91 98450 66006").dateOfBirth(LocalDate.of(1995, 5, 14)).gender(Gender.FEMALE)
                .address("Jayanagar, Bengaluru").emergencyContactName("Karthik Iyer").emergencyContactPhone("+91 98450 66000")
                .nationalId("FGHJK6789L").bankAccountNumber("501000996677").ifscCode("SBIN0000789")
                .joiningDate(LocalDate.of(2023, 11, 20)).employmentType("FULL_TIME").status(EmploymentStatus.ACTIVE)
                .workLocation("Remote - Pune").department(fin).designation(finAnalyst).manager(eHr).user(uEmp3).build());

        // Assign department managers
        eng.setManager(eMgr);
        hr.setManager(eHr);
        fin.setManager(eHr);
        sls.setManager(eAdmin);
        departmentRepository.saveAll(List.of(eng, hr, fin, sls));

        // 5. Leave Types & Balances
        LeaveType cl = leaveTypeRepository.save(LeaveType.builder()
                .code("CL").name("Casual Leave").defaultDaysPerYear(12).paid(true).carryForward(false)
                .description("Short personal breaks or planned errands").active(true).build());
        LeaveType sl = leaveTypeRepository.save(LeaveType.builder()
                .code("SL").name("Sick Leave").defaultDaysPerYear(10).paid(true).carryForward(false)
                .description("Medical recovery and wellness").active(true).build());
        LeaveType el = leaveTypeRepository.save(LeaveType.builder()
                .code("EL").name("Earned Leave").defaultDaysPerYear(15).paid(true).carryForward(true)
                .description("Annual paid vacation days").active(true).build());
        LeaveType lop = leaveTypeRepository.save(LeaveType.builder()
                .code("LOP").name("Loss of Pay").defaultDaysPerYear(30).paid(false).carryForward(false)
                .description("Unpaid leave when paid leave quota is exhausted").active(true).build());

        int currentYear = LocalDate.now().getYear();
        List<Employee> allEmployees = List.of(eAdmin, eHr, eMgr, eEmp, eEmp2, eEmp3);
        List<LeaveType> allLeaveTypes = List.of(cl, sl, el, lop);
        for (Employee emp : allEmployees) {
            for (LeaveType lt : allLeaveTypes) {
                leaveBalanceRepository.save(LeaveBalance.builder()
                        .employee(emp).leaveType(lt).year(currentYear)
                        .allocatedDays(lt.getDefaultDaysPerYear()).usedDays(0)
                        .remainingDays(lt.getDefaultDaysPerYear()).build());
            }
        }

        // 6. Historical Attendance (last 4 days) + Today for HR & Kabir (leaving Ananya & Rohan free to test Check-In!)
        LocalDate today = LocalDate.now();
        for (int i = 1; i <= 4; i++) {
            LocalDate d = today.minusDays(i);
            for (Employee emp : allEmployees) {
                boolean late = (i == 2 && emp.equals(eEmp2));
                LocalTime in = late ? LocalTime.of(10, 5) : LocalTime.of(9, 25);
                LocalTime out = LocalTime.of(18, 35);
                attendanceRepository.save(Attendance.builder()
                        .employee(emp)
                        .attendanceDate(d)
                        .checkInTime(in)
                        .checkOutTime(out)
                        .workingHours(new BigDecimal("9.17"))
                        .late(late)
                        .lateMinutes(late ? 35 : 0)
                        .status(late ? AttendanceStatus.LATE : AttendanceStatus.PRESENT)
                        .build());
            }
        }
        attendanceRepository.save(Attendance.builder()
                .employee(eHr).attendanceDate(today).checkInTime(LocalTime.of(9, 20))
                .late(false).lateMinutes(0).status(AttendanceStatus.PRESENT).remarks("Morning shift").build());
        attendanceRepository.save(Attendance.builder()
                .employee(eEmp2).attendanceDate(today).checkInTime(LocalTime.of(9, 55))
                .late(true).lateMinutes(25).status(AttendanceStatus.LATE).remarks("Traffic delay").build());

        // 7. Sample Leave Request (Pending for Manager / HR approval)
        leaveRequestRepository.save(LeaveRequest.builder()
                .employee(eEmp2)
                .leaveType(cl)
                .startDate(today.plusDays(5))
                .endDate(today.plusDays(6))
                .totalDays(2)
                .reason("Family function out of station")
                .status(LeaveStatus.PENDING)
                .appliedAt(LocalDateTime.now().minusHours(5))
                .balanceDeducted(false)
                .build());

        // 8. Salary Structures & Prior Month Payroll + Payslips
        saveSalaryStructure(eAdmin, "120000", "48000", "5000", "3000", "24000", "14400", "200", "18000", "0");
        saveSalaryStructure(eHr, "75000", "30000", "4000", "2500", "13500", "9000", "200", "7500", "0");
        saveSalaryStructure(eMgr, "95000", "38000", "4500", "2500", "15000", "11400", "200", "12000", "0");
        SalaryStructure ssEmp = saveSalaryStructure(eEmp, "65000", "26000", "3500", "2000", "10500", "7800", "200", "5500", "0");
        SalaryStructure ssEmp2 = saveSalaryStructure(eEmp2, "45000", "18000", "3000", "1500", "7500", "5400", "200", "2500", "0");
        saveSalaryStructure(eEmp3, "50000", "20000", "3000", "1500", "8500", "6000", "200", "3200", "0");

        LocalDate prevMonth = today.minusMonths(1);
        seedPaidPayroll(eEmp, ssEmp, prevMonth.getYear(), prevMonth.getMonthValue(), 22);
        seedPaidPayroll(eEmp2, ssEmp2, prevMonth.getYear(), prevMonth.getMonthValue(), 21);

        // 9. Recruitment
        JobOpening job1 = jobOpeningRepository.save(JobOpening.builder()
                .jobCode("JOB-101").title("Full Stack Java + React Engineer").department(eng).designation(srSwe)
                .employmentType("FULL_TIME").location("Bengaluru (Hybrid)").experienceRange("3-6 Years")
                .salaryRange("14 - 20 LPA").openingsCount(2)
                .description("Build scalable Spring Boot microservices and responsive React dashboards for BlissApex enterprise clients.")
                .requirements("Java 17, Spring Boot, JPA/Hibernate, MySQL, React.js, REST APIs")
                .status(JobStatus.OPEN).postedBy("Priya Nair").closingDate(today.plusDays(30)).build());
        JobOpening job2 = jobOpeningRepository.save(JobOpening.builder()
                .jobCode("JOB-102").title("Talent Acquisition Specialist").department(hr).designation(hrLead)
                .employmentType("FULL_TIME").location("Bengaluru HQ").experienceRange("2-4 Years")
                .salaryRange("8 - 12 LPA").openingsCount(1)
                .description("Drive end-to-end technical hiring, employer branding, and onboarding operations.")
                .requirements("Technical recruiting, ATS management, stakeholder coordination")
                .status(JobStatus.OPEN).postedBy("Priya Nair").closingDate(today.plusDays(25)).build());

        Candidate cand1 = candidateRepository.save(Candidate.builder()
                .fullName("Siddharth Rao").email("siddharth.rao@example.com").phone("+91 98111 22334")
                .currentCompany("CloudNova Tech").totalExperienceYears(new BigDecimal("4.5"))
                .skills("Java 17, Spring Boot, MySQL, React, Docker").source("LinkedIn").build());
        Candidate cand2 = candidateRepository.save(Candidate.builder()
                .fullName("Divya Krishnan").email("divya.krishnan@example.com").phone("+91 98222 33445")
                .currentCompany("FinEdge Systems").totalExperienceYears(new BigDecimal("3.0"))
                .skills("React, Bootstrap, Spring Security, SQL").source("Referral").build());

        applicationRepository.save(Application.builder()
                .jobOpening(job1).candidate(cand1).status(ApplicationStatus.INTERVIEW)
                .appliedAt(LocalDateTime.now().minusDays(3)).interviewDate(LocalDateTime.now().plusDays(2))
                .interviewerNotes("Strong backend architecture fundamentals").rating(4).updatedBy("Priya Nair").build());
        applicationRepository.save(Application.builder()
                .jobOpening(job1).candidate(cand2).status(ApplicationStatus.SCREENING)
                .appliedAt(LocalDateTime.now().minusDays(1)).updatedBy("Priya Nair").build());

        // 10. Performance Review
        performanceReviewRepository.save(PerformanceReview.builder()
                .employee(eEmp).reviewer(eMgr).reviewPeriod("H2 " + currentYear)
                .goals("Lead core HRSP API design, reduce query latency by 25%, mentor junior engineers.")
                .achievements("Delivered modular Spring Boot architecture ahead of schedule and mentored Kabir on JPA optimization.")
                .feedback("Consistently high code quality and dependable ownership across sprints.")
                .rating(new BigDecimal("4.6")).status(ReviewStatus.SUBMITTED).reviewedAt(LocalDateTime.now().minusDays(2)).build());

        // 11. Notifications
        notificationService.notifyUser(uEmp, "Welcome to BlissApex HRSP",
                "Your employee self-service portal is active. Remember to mark daily attendance.",
                NotificationType.ANNOUNCEMENT, "System", null);
        notificationService.notifyUser(uMgr, "Pending Leave Approval",
                "Kabir Kapoor requested 2 day(s) of Casual Leave awaiting your review.",
                NotificationType.LEAVE, "LeaveRequest", 1L);

        auditLogService.log("SYSTEM_SEED", "System", null, "Seeded initial BlissApex HRSP organization data");
    }

    private User saveUser(String username, String email, String rawPassword, String fullName, Role role) {
        return userRepository.save(User.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .fullName(fullName)
                .role(role)
                .active(true)
                .build());
    }

    private SalaryStructure saveSalaryStructure(
            Employee emp, String basic, String hra, String transport, String medical, String special,
            String pf, String pt, String tax, String other
    ) {
        BigDecimal b = new BigDecimal(basic);
        BigDecimal h = new BigDecimal(hra);
        BigDecimal t = new BigDecimal(transport);
        BigDecimal m = new BigDecimal(medical);
        BigDecimal s = new BigDecimal(special);
        BigDecimal p = new BigDecimal(pf);
        BigDecimal ptVal = new BigDecimal(pt);
        BigDecimal tx = new BigDecimal(tax);
        BigDecimal ot = new BigDecimal(other);

        BigDecimal gross = b.add(h).add(t).add(m).add(s);
        BigDecimal net = gross.subtract(p.add(ptVal).add(tx).add(ot));

        return salaryStructureRepository.save(SalaryStructure.builder()
                .employee(emp).basicSalary(b).hra(h).transportAllowance(t).medicalAllowance(m).specialAllowance(s)
                .providentFund(p).professionalTax(ptVal).taxDeduction(tx).otherDeductions(ot)
                .grossSalary(gross).netSalary(net).effectiveFrom(emp.getJoiningDate()).active(true).build());
    }

    private void seedPaidPayroll(Employee emp, SalaryStructure ss, int year, int month, int presentDays) {
        LocalDateTime now = LocalDateTime.now().minusDays(7);
        Payroll payroll = payrollRepository.save(Payroll.builder()
                .employee(emp).year(year).month(month).workingDays(22).presentDays(presentDays)
                .leaveDays(0).unpaidLeaveDays(0).basicSalary(ss.getBasicSalary())
                .totalAllowances(ss.totalAllowances()).bonus(BigDecimal.ZERO).unpaidLeaveDeduction(BigDecimal.ZERO)
                .totalDeductions(ss.totalFixedDeductions()).grossSalary(ss.getGrossSalary()).netSalary(ss.getNetSalary())
                .status(PayrollStatus.PAID).processedBy("Priya Nair").processedAt(now).paidAt(now.plusDays(1))
                .notes("Monthly salary payout").build());

        payslipRepository.save(Payslip.builder()
                .payroll(payroll).employee(emp)
                .payslipNumber(String.format("PS-%d%02d-%04d", year, month, emp.getId()))
                .year(year).month(month).generatedAt(now)
                .basicSalary(ss.getBasicSalary()).hra(ss.getHra()).transportAllowance(ss.getTransportAllowance())
                .medicalAllowance(ss.getMedicalAllowance()).specialAllowance(ss.getSpecialAllowance())
                .bonus(BigDecimal.ZERO).grossSalary(ss.getGrossSalary())
                .providentFund(ss.getProvidentFund()).professionalTax(ss.getProfessionalTax())
                .taxDeduction(ss.getTaxDeduction()).otherDeductions(ss.getOtherDeductions())
                .unpaidLeaveDeduction(BigDecimal.ZERO).totalDeductions(ss.totalFixedDeductions())
                .netSalary(ss.getNetSalary()).build());
    }
}
