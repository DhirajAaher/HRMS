# BlissApex HRSP — REST API Reference

All API responses wrap payloads in `ApiResponse<T>`:

```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2026-12-08T17:00:00"
}
```

Include `Authorization: Bearer <token>` on all protected endpoints.

## Authentication (`/api/auth`)
- `POST /api/auth/login` — Authenticate with `usernameOrEmail` & `password`, returns JWT + `UserSessionDto`.
- `GET /api/auth/me` — Get current authenticated user & linked employee metadata.
- `POST /api/auth/change-password` — Update own password.
- `POST /api/auth/logout` — Record logout audit event.

## Users (`/api/users`) — `SUPER_ADMIN`
- `GET /api/users` — Search/paginate users (`q`, `role`, `active`, `page`, `size`).
- `POST /api/users` — Create user account.
- `PUT /api/users/{id}` — Update user email, full name, role, active status.
- `PATCH /api/users/{id}/reset-password` — Reset user password.
- `PATCH /api/users/{id}/status?active=true|false` — Enable/disable user.

## Organization (`/api/departments`, `/api/designations`)
- `GET /api/departments` / `POST /api/departments` / `PUT /api/departments/{id}`
- `PATCH /api/departments/{id}/manager?managerId=...`
- `GET /api/designations` / `POST /api/designations` / `PUT /api/designations/{id}`

## Employees (`/api/employees`)
- `GET /api/employees` — Role-scoped employee directory search (`q`, `departmentId`, `designationId`, `status`, `page`, `size`).
- `GET /api/employees/directory` — Lightweight active employee dropdown list.
- `GET /api/employees/team` — Assigned team members for managers.
- `GET /api/employees/me` & `PUT /api/employees/me` — Employee self-service profile.
- `GET /api/employees/{id}` — Employee details (sensitive fields masked outside HR/Admin/Self).
- `POST /api/employees` / `PUT /api/employees/{id}` — Create/update employee (`SUPER_ADMIN`, `HR_ADMIN`).
- `PATCH /api/employees/{id}/deactivate` & `/activate`

## Attendance (`/api/attendance`)
- `POST /api/attendance/check-in` & `POST /api/attendance/check-out`
- `GET /api/attendance/today/me`
- `GET /api/attendance/daily?date=YYYY-MM-DD&departmentId=...`
- `GET /api/attendance/monthly?year=...&month=...&employeeId=...&departmentId=...`
- `GET /api/attendance/summary?year=...&month=...`
- `POST /api/attendance/manual` (`SUPER_ADMIN`, `HR_ADMIN`)

## Leave Management (`/api/leaves`)
- `GET /api/leaves/types` / `POST /api/leaves/types` / `PUT /api/leaves/types/{id}`
- `GET /api/leaves/balances/me` & `GET /api/leaves/balances/employee/{employeeId}`
- `POST /api/leaves/balances/allocate` (`SUPER_ADMIN`, `HR_ADMIN`)
- `GET /api/leaves` — Role-scoped leave request list.
- `POST /api/leaves` — Apply for leave.
- `PATCH /api/leaves/{id}/approve` & `/reject` (`SUPER_ADMIN`, `HR_ADMIN`, `MANAGER`; self-approval blocked).
- `PATCH /api/leaves/{id}/cancel`

## Payroll (`/api/payroll`)
- `GET /api/payroll/salary-structures` / `GET /api/payroll/salary-structures/me` / `POST /api/payroll/salary-structures`
- `GET /api/payroll?year=...&month=...`
- `POST /api/payroll/generate` & `POST /api/payroll/generate-bulk?year=...&month=...`
- `PATCH /api/payroll/{id}/pay`
- `GET /api/payroll/payslips/me` & `GET /api/payroll/payslips/{id}`

## Recruitment (`/api/recruitment`)
- `GET /api/recruitment/jobs` / `POST /api/recruitment/jobs` / `PUT /api/recruitment/jobs/{id}`
- `GET /api/recruitment/candidates` / `POST /api/recruitment/candidates` / `PUT /api/recruitment/candidates/{id}`
- `GET /api/recruitment/applications` / `POST /api/recruitment/applications` / `PATCH /api/recruitment/applications/{id}/status`

## Performance (`/api/performance`)
- `GET /api/performance` / `POST /api/performance` / `PUT /api/performance/{id}`
- `PATCH /api/performance/{id}/acknowledge`

## Notifications, Dashboard, Reports & Admin
- `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`, `POST /api/notifications/announcement`
- `GET /api/dashboard`
- `GET /api/reports/employees`, `/attendance`, `/leaves`, `/payroll`, `/departments`
- `GET /api/settings`, `PUT /api/settings` (`SUPER_ADMIN`)
- `GET /api/audit-logs` (`SUPER_ADMIN`)
