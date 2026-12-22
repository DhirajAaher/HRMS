package com.blissapex.hrsp.leave;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.common.PagedResponse;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeCreatedEvent;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.notification.NotificationService;
import com.blissapex.hrsp.notification.NotificationType;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    // --- Leave Types ---

    @Transactional(readOnly = true)
    public List<LeaveTypeDto> getLeaveTypes(boolean activeOnly) {
        List<LeaveType> list = activeOnly
                ? leaveTypeRepository.findByActiveTrueOrderByNameAsc()
                : leaveTypeRepository.findAllByOrderByNameAsc();
        return list.stream().map(LeaveTypeDto::from).toList();
    }

    @Transactional
    public LeaveTypeDto createLeaveType(LeaveTypeDto.Request request) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();
        if (leaveTypeRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Leave type code already exists: " + code);
        }
        if (leaveTypeRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Leave type name already exists: " + name);
        }

        LeaveType saved = leaveTypeRepository.save(LeaveType.builder()
                .code(code)
                .name(name)
                .defaultDaysPerYear(request.getDefaultDaysPerYear())
                .paid(request.isPaid())
                .carryForward(request.isCarryForward())
                .description(request.getDescription())
                .active(request.isActive())
                .build());

        auditLogService.log("CREATE_LEAVE_TYPE", "LeaveType", saved.getId(),
                "Created leave type " + saved.getName() + " (" + saved.getCode() + ")");
        return LeaveTypeDto.from(saved);
    }

    @Transactional
    public LeaveTypeDto updateLeaveType(Long id, LeaveTypeDto.Request request) {
        LeaveType lt = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveType", "id", id));
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        leaveTypeRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Leave type code already exists: " + code);
            }
        });

        lt.setCode(code);
        lt.setName(name);
        lt.setDefaultDaysPerYear(request.getDefaultDaysPerYear());
        lt.setPaid(request.isPaid());
        lt.setCarryForward(request.isCarryForward());
        lt.setDescription(request.getDescription());
        lt.setActive(request.isActive());

        LeaveType saved = leaveTypeRepository.save(lt);
        auditLogService.log("UPDATE_LEAVE_TYPE", "LeaveType", saved.getId(), "Updated leave type " + saved.getName());
        return LeaveTypeDto.from(saved);
    }

    // --- Leave Balances ---

    @EventListener
    @Transactional
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        employeeRepository.findById(event.employeeId())
                .ifPresent(emp -> initializeBalancesForYear(emp, LocalDate.now().getYear()));
    }

    @Transactional
    public void initializeBalancesForYear(Employee employee, int year) {
        List<LeaveType> activeTypes = leaveTypeRepository.findByActiveTrueOrderByNameAsc();
        for (LeaveType lt : activeTypes) {
            leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employee.getId(), lt.getId(), year)
                    .orElseGet(() -> leaveBalanceRepository.save(LeaveBalance.builder()
                            .employee(employee)
                            .leaveType(lt)
                            .year(year)
                            .allocatedDays(lt.getDefaultDaysPerYear())
                            .usedDays(0)
                            .remainingDays(lt.getDefaultDaysPerYear())
                            .build()));
        }
    }

    @Transactional
    public List<LeaveBalanceDto> getMyLeaveBalances(Integer year) {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        if (empId == null) {
            return List.of();
        }
        int targetYear = year != null ? year : LocalDate.now().getYear();
        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", empId));
        initializeBalancesForYear(emp, targetYear);
        return leaveBalanceRepository.findByEmployeeIdAndYearWithDetails(empId, targetYear).stream()
                .map(LeaveBalanceDto::from)
                .toList();
    }

    @Transactional
    public List<LeaveBalanceDto> getEmployeeBalances(Long employeeId, Integer year) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        Employee target = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));

        if (role == Role.EMPLOYEE && !employeeId.equals(currentEmpId)) {
            throw new ForbiddenException("Employees can only view their own leave balances");
        }
        if (role == Role.MANAGER && !employeeId.equals(currentEmpId)
                && !target.isManagedBy(currentEmpId)) {
            throw new ForbiddenException("Managers can only view leave balances for their assigned team");
        }

        int targetYear = year != null ? year : LocalDate.now().getYear();
        initializeBalancesForYear(target, targetYear);
        return leaveBalanceRepository.findByEmployeeIdAndYearWithDetails(employeeId, targetYear).stream()
                .map(LeaveBalanceDto::from)
                .toList();
    }

    @Transactional
    public LeaveBalanceDto allocateBalance(LeaveBalanceDto.AllocateRequest request) {
        Employee emp = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));
        LeaveType lt = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("LeaveType", "id", request.getLeaveTypeId()));

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(emp.getId(), lt.getId(), request.getYear())
                .orElseGet(() -> LeaveBalance.builder()
                        .employee(emp)
                        .leaveType(lt)
                        .year(request.getYear())
                        .usedDays(0)
                        .build());

        if (request.getAllocatedDays() < balance.getUsedDays()) {
            throw new BadRequestException("Allocated days (" + request.getAllocatedDays()
                    + ") cannot be less than already used days (" + balance.getUsedDays() + ")");
        }

        balance.setAllocatedDays(request.getAllocatedDays());
        balance.setRemainingDays(request.getAllocatedDays() - balance.getUsedDays());
        LeaveBalance saved = leaveBalanceRepository.save(balance);
        auditLogService.log("ALLOCATE_LEAVE_BALANCE", "LeaveBalance", saved.getId(),
                "Allocated " + request.getAllocatedDays() + " days of " + lt.getCode()
                        + " to " + emp.getEmployeeCode() + " for " + request.getYear());
        return LeaveBalanceDto.from(saved);
    }

    // --- Leave Requests ---

    @Transactional
    public LeaveRequestDto applyLeave(LeaveRequestDto.ApplyRequest request) {
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        if (currentEmpId == null) {
            throw new BadRequestException("No employee profile is linked to your account");
        }
        Employee employee = employeeRepository.findById(currentEmpId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", currentEmpId));

        LeaveType leaveType = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("LeaveType", "id", request.getLeaveTypeId()));
        if (!leaveType.isActive()) {
            throw new BadRequestException("Selected leave type is currently inactive");
        }

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date cannot be before start date");
        }
        if (request.getStartDate().getYear() != request.getEndDate().getYear()) {
            throw new BadRequestException("Leave start and end dates must fall within the same calendar year");
        }

        if (leaveRequestRepository.existsOverlappingLeave(employee.getId(), request.getStartDate(), request.getEndDate())) {
            throw new BadRequestException("You already have a pending or approved leave overlapping these dates");
        }

        int totalDays = (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;
        int year = request.getStartDate().getYear();
        initializeBalancesForYear(employee, year);

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(employee.getId(), leaveType.getId(), year)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveBalance", "year", year));

        if (balance.getRemainingDays() < totalDays) {
            throw new BadRequestException("Insufficient " + leaveType.getName() + " balance. Available: "
                    + balance.getRemainingDays() + " day(s), Requested: " + totalDays + " day(s)");
        }

        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(totalDays)
                .reason(request.getReason().trim())
                .status(LeaveStatus.PENDING)
                .appliedAt(LocalDateTime.now())
                .balanceDeducted(false)
                .build();

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("APPLY_LEAVE", "LeaveRequest", saved.getId(),
                employee.getEmployeeCode() + " applied for " + totalDays + " day(s) of " + leaveType.getCode());

        if (employee.getManager() != null && employee.getManager().getUser() != null) {
            notificationService.notifyUser(
                    employee.getManager().getUser(),
                    "New Leave Request Pending",
                    employee.getFullName() + " requested " + totalDays + " day(s) of " + leaveType.getName()
                            + " (" + request.getStartDate() + " to " + request.getEndDate() + ").",
                    NotificationType.LEAVE,
                    "LeaveRequest",
                    saved.getId()
            );
        }
        notificationService.notifyHrAdmins(
                "Leave Request Submitted",
                employee.getFullName() + " (" + employee.getEmployeeCode() + ") applied for "
                        + totalDays + " day(s) of " + leaveType.getName() + ".",
                NotificationType.LEAVE,
                "LeaveRequest",
                saved.getId()
        );

        return LeaveRequestDto.from(leaveRequestRepository.findByIdWithDetails(saved.getId()).orElse(saved));
    }

    @Transactional(readOnly = true)
    public PagedResponse<LeaveRequestDto> searchLeaveRequests(
            LeaveStatus status,
            Long employeeId,
            Long departmentId,
            Long leaveTypeId,
            boolean teamOnly,
            int page,
            int size
    ) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        Long effectiveEmployeeId = employeeId;
        Long scopeManagerId = null;

        if (role == Role.EMPLOYEE) {
            if (currentEmpId == null) {
                return PagedResponse.from(Page.empty(PageRequest.of(page, size)));
            }
            effectiveEmployeeId = currentEmpId;
        } else if (role == Role.MANAGER) {
            if (currentEmpId == null) {
                return PagedResponse.from(Page.empty(PageRequest.of(page, size)));
            }
            if (teamOnly || employeeId == null || !employeeId.equals(currentEmpId)) {
                scopeManagerId = currentEmpId;
            }
        }

        Page<LeaveRequestDto> result = leaveRequestRepository
                .search(status, effectiveEmployeeId, departmentId, leaveTypeId, scopeManagerId, PageRequest.of(page, size))
                .map(LeaveRequestDto::from);
        return PagedResponse.from(result);
    }

    @Transactional
    public LeaveRequestDto approveLeave(Long requestId, LeaveRequestDto.DecisionRequest decision) {
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveRequest", "id", requestId));

        Employee approver = validateApprovalAuthorization(leaveRequest);

        if (leaveRequest.getStatus() != LeaveStatus.PENDING || leaveRequest.isBalanceDeducted()) {
            throw new BadRequestException("Leave request has already been processed");
        }

        int year = leaveRequest.getStartDate().getYear();
        initializeBalancesForYear(leaveRequest.getEmployee(), year);

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(
                        leaveRequest.getEmployee().getId(),
                        leaveRequest.getLeaveType().getId(),
                        year)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveBalance", "year", year));

        if (balance.getRemainingDays() < leaveRequest.getTotalDays()) {
            throw new BadRequestException("Insufficient leave balance to approve this request");
        }

        balance.setUsedDays(balance.getUsedDays() + leaveRequest.getTotalDays());
        balance.setRemainingDays(balance.getAllocatedDays() - balance.getUsedDays());
        leaveBalanceRepository.save(balance);

        leaveRequest.setStatus(LeaveStatus.APPROVED);
        leaveRequest.setBalanceDeducted(true);
        leaveRequest.setApprover(approver);
        leaveRequest.setApproverComment(decision != null ? decision.getComment() : null);
        leaveRequest.setReviewedAt(LocalDateTime.now());

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("APPROVE_LEAVE", "LeaveRequest", saved.getId(),
                "Approved leave request #" + saved.getId() + " for " + saved.getEmployee().getEmployeeCode());

        if (saved.getEmployee().getUser() != null) {
            notificationService.notifyUser(
                    saved.getEmployee().getUser(),
                    "Leave Request Approved",
                    "Your " + saved.getLeaveType().getName() + " request (" + saved.getStartDate()
                            + " to " + saved.getEndDate() + ") has been approved.",
                    NotificationType.LEAVE,
                    "LeaveRequest",
                    saved.getId()
            );
        }
        return LeaveRequestDto.from(saved);
    }

    @Transactional
    public LeaveRequestDto rejectLeave(Long requestId, LeaveRequestDto.DecisionRequest decision) {
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveRequest", "id", requestId));

        Employee approver = validateApprovalAuthorization(leaveRequest);

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only pending leave requests can be rejected");
        }

        leaveRequest.setStatus(LeaveStatus.REJECTED);
        leaveRequest.setApprover(approver);
        leaveRequest.setApproverComment(decision != null ? decision.getComment() : null);
        leaveRequest.setReviewedAt(LocalDateTime.now());

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("REJECT_LEAVE", "LeaveRequest", saved.getId(),
                "Rejected leave request #" + saved.getId() + " for " + saved.getEmployee().getEmployeeCode());

        if (saved.getEmployee().getUser() != null) {
            notificationService.notifyUser(
                    saved.getEmployee().getUser(),
                    "Leave Request Rejected",
                    "Your " + saved.getLeaveType().getName() + " request (" + saved.getStartDate()
                            + " to " + saved.getEndDate() + ") was rejected."
                            + (saved.getApproverComment() != null ? " Reason: " + saved.getApproverComment() : ""),
                    NotificationType.LEAVE,
                    "LeaveRequest",
                    saved.getId()
            );
        }
        return LeaveRequestDto.from(saved);
    }

    @Transactional
    public LeaveRequestDto cancelLeave(Long requestId) {
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("LeaveRequest", "id", requestId));

        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        boolean isOwner = currentEmpId != null && leaveRequest.getEmployee().getId().equals(currentEmpId);
        boolean isAdminOrHr = role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
        if (!isOwner && !isAdminOrHr) {
            throw new ForbiddenException("You are not authorized to cancel this leave request");
        }

        if (leaveRequest.getStatus() == LeaveStatus.CANCELLED || leaveRequest.getStatus() == LeaveStatus.REJECTED) {
            throw new BadRequestException("Cannot cancel a " + leaveRequest.getStatus() + " leave request");
        }

        if (leaveRequest.getStatus() == LeaveStatus.APPROVED && leaveRequest.isBalanceDeducted()) {
            int year = leaveRequest.getStartDate().getYear();
            leaveBalanceRepository
                    .findByEmployeeIdAndLeaveTypeIdAndYear(
                            leaveRequest.getEmployee().getId(),
                            leaveRequest.getLeaveType().getId(),
                            year)
                    .ifPresent(balance -> {
                        int restoredUsed = Math.max(0, balance.getUsedDays() - leaveRequest.getTotalDays());
                        balance.setUsedDays(restoredUsed);
                        balance.setRemainingDays(balance.getAllocatedDays() - restoredUsed);
                        leaveBalanceRepository.save(balance);
                    });
            leaveRequest.setBalanceDeducted(false);
        }

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("CANCEL_LEAVE", "LeaveRequest", saved.getId(),
                "Cancelled leave request #" + saved.getId());
        return LeaveRequestDto.from(saved);
    }

    private Employee validateApprovalAuthorization(LeaveRequest leaveRequest) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN && role != Role.MANAGER) {
            throw new ForbiddenException("You do not have permission to process leave requests");
        }

        if (currentEmpId != null && leaveRequest.getEmployee().getId().equals(currentEmpId)) {
            throw new ForbiddenException("Employees cannot approve or reject their own leave requests");
        }
        if (leaveRequest.getEmployee().getUser() != null
                && leaveRequest.getEmployee().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new ForbiddenException("Employees cannot approve or reject their own leave requests");
        }

        if (role == Role.MANAGER) {
            if (currentEmpId == null || !leaveRequest.getEmployee().isManagedBy(currentEmpId)) {
                throw new ForbiddenException("Managers can only process leave requests for their assigned team");
            }
        }

        return currentEmpId != null
                ? employeeRepository.findById(currentEmpId).orElse(null)
                : null;
    }
}
