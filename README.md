# BlissApex HRSP — Human Resource Management System

**BlissApex HRSP** is an enterprise-grade, role-based Human Resource Management System built with **Java 17**, **Spring Boot 4.2.0**, **Spring Security + JWT**, **Spring Data JPA / Hibernate**, **MySQL 8**, and **React.js + Bootstrap 5 + Axios + Chart.js**.

## Key Features & Modules

1. **Authentication & Security (`auth`, `security`)**
   - Stateless JWT authentication with BCrypt password hashing.
   - Four distinct role tiers: `SUPER_ADMIN`, `HR_ADMIN`, `MANAGER`, `EMPLOYEE`.
   - Protected REST endpoints (`@PreAuthorize`) and protected React Router routes.
2. **Role-Based Dashboards & Analytics (`dashboard`)**
   - **Super Admin / HR Admin**: Organization headcount, present/late/absent snapshot, pending leaves, open jobs, monthly payroll totals, 7-day attendance trend bar chart, department headcount doughnut chart, and recent system activity.
   - **Manager**: Assigned team headcount, team attendance snapshot, pending team leave approvals, and quick personal check-in/out.
   - **Employee**: Self-service Check-In/Check-Out widget, available leave balance, latest payslip summary, and recent notifications.
3. **User & System Administration (`user`, `config`, `common`)**
   - User creation, role updates, activation/deactivation, and password resets (`SUPER_ADMIN`).
   - Company profile, work shift hours, grace period, half-day threshold, working days, and currency settings.
   - Immutable `audit_logs` tracking key actions across modules.
4. **Employee Directory (`employee`)**
   - Full CRUD, search and filtering (name/code/email, department, designation, status), activation/deactivation, optional inline user account provisioning, and sensitive-field masking for non-HR viewers.
5. **Departments & Designations (`department`, `designation`)**
   - Department hierarchy with assigned managers and designation levels linked to departments.
6. **Attendance Management (`attendance`)**
   - One-click daily Check-In & Check-Out with duplicate daily check-in prevention (`uk_attendance_employee_date`).
   - Automatic late-arrival detection and working-hour calculation based on `CompanySettings`.
   - Daily logs, monthly history, summary KPIs, and HR manual attendance adjustments.
7. **Leave Management (`leave`)**
   - Configurable leave types, annual leave balance initialization/allocation, leave application with overlap & balance validation.
   - Enforces **no self-approval**, **manager team scoping**, and **single leave-balance deduction** via optimistic locking (`@Version`) + `balanceDeducted` guard.
8. **Payroll & Payslips (`payroll`)**
   - Salary structure configuration (basic, allowances, statutory deductions) with automatic gross/net calculation.
   - Individual & monthly bulk payroll generation with pro-rata unpaid leave (LOP) deductions and duplicate `(employee, year, month)` prevention.
   - Printable payslip viewer and salary payment status notifications.
9. **Recruitment & ATS (`recruitment`)**
   - Job openings, candidate registry, and application stage tracking (`APPLIED` -> `SCREENING` -> `INTERVIEW` -> `OFFERED` -> `HIRED` / `REJECTED`).
10. **Performance Management (`performance`)**
    - Performance reviews with goals, achievements, feedback, 1–5 ratings, team scoping for managers, and employee acknowledgement comments.
11. **Notifications & Reports (`notification`, `dashboard`)**
    - In-app notifications for leave, attendance, payroll, and performance events plus HR company/department announcements.
    - Employee, Attendance, Leave, Payroll, and Department reports with CSV export.

---

## Project Structure

```text
hrsp/
├── pom.xml                                # Spring Boot 4.2.0 + Java 17 Maven project
├── src/
│   ├── main/java/com/blissapex/hrsp/
│   │   ├── auth/                          # Login, session, password change
│   │   ├── attendance/                    # Check-in/out, daily & monthly logs
│   │   ├── common/                        # BaseEntity, ApiResponse, PagedResponse, AuditLog, Health
│   │   ├── config/                        # CompanySettings, CorsConfig, JwtProperties, DataInitializer
│   │   ├── dashboard/                     # Role dashboards & ReportController
│   │   ├── department/                    # Department CRUD & manager assignment
│   │   ├── designation/                   # Designation CRUD
│   │   ├── employee/                      # Employee profiles, team scope, self-service
│   │   ├── exception/                     # GlobalExceptionHandler & custom exceptions
│   │   ├── leave/                         # LeaveType, LeaveBalance, LeaveRequest
│   │   ├── notification/                  # Notifications & HR announcements
│   │   ├── payroll/                       # SalaryStructure, Payroll, Payslip
│   │   ├── performance/                   # PerformanceReview & acknowledgements
│   │   ├── recruitment/                   # JobOpening, Candidate, Application
│   │   ├── security/                      # JwtService, JwtAuthenticationFilter, SecurityConfig
│   │   └── user/                          # User accounts & Role enum
│   ├── main/resources/application.properties
│   └── test/java/com/blissapex/hrsp/      # Integration tests against MySQL test schema
├── docs/
│   ├── API_REFERENCE.md                   # Complete REST API endpoint summary
│   └── BlissApex-HRSP.postman_collection.json
└── frontend/                              # React.js + Vite + Bootstrap 5 + Axios + Chart.js
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/
        ├── components/
        ├── context/
        ├── pages/
        ├── styles/
        └── utils/
```

---

## Prerequisites & Setup

- **Java 17+** (tested with JDK 17/23 compiling for release 17)
- **MySQL 8.0** running on `localhost:3306`
- **Node.js 20+** and **npm**

### 1. Database Configuration

The backend automatically creates `blissapex_hrsp` if missing (`createDatabaseIfNotExist=true`). Update credentials in `src/main/resources/application.properties` or via environment variables `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` if needed.

### 2. Run Backend (Spring Boot)

```powershell
.\mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080`. On first startup against an empty database, `DataInitializer` seeds sample departments, designations, employees, leave types, salary structures, and demo user accounts.

### 3. Run Frontend (React + Vite)

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser (Vite proxies `/api` requests directly to `http://localhost:8080`).

### 4. Run Automated Backend Tests

```powershell
.\mvnw.cmd test
```

Tests run against the isolated `blissapex_hrsp_test` MySQL schema (`create-drop` with `app.seed.enabled=false`).

---

## Default Seeded Demo Accounts

| Role | Username | Password | Employee Code |
| :--- | :--- | :--- | :--- |
| Super Admin | `superadmin` | `Admin@123` | `EMP-0001` |
| HR Admin | `hradmin` | `Hr@12345` | `EMP-0002` |
| Manager | `manager` | `Mgr@12345` | `EMP-0003` |
| Employee | `employee` | `Emp@12345` | `EMP-0004` |
