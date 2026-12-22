package com.blissapex.hrsp.leave;

import com.blissapex.hrsp.common.ApiResponse;
import com.blissapex.hrsp.common.PagedResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    // --- Leave Types ---

    @GetMapping("/types")
    public ResponseEntity<ApiResponse<List<LeaveTypeDto>>> getLeaveTypes(
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getLeaveTypes(activeOnly)));
    }

    @PostMapping("/types")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<LeaveTypeDto>> createLeaveType(
            @Valid @RequestBody LeaveTypeDto.Request request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Leave type created", leaveService.createLeaveType(request)));
    }

    @PutMapping("/types/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<LeaveTypeDto>> updateLeaveType(
            @PathVariable Long id,
            @Valid @RequestBody LeaveTypeDto.Request request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Leave type updated", leaveService.updateLeaveType(id, request)));
    }

    // --- Leave Balances ---

    @GetMapping("/balances/me")
    public ResponseEntity<ApiResponse<List<LeaveBalanceDto>>> getMyBalances(
            @RequestParam(required = false) Integer year
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getMyLeaveBalances(year)));
    }

    @GetMapping("/balances/employee/{employeeId}")
    public ResponseEntity<ApiResponse<List<LeaveBalanceDto>>> getEmployeeBalances(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getEmployeeBalances(employeeId, year)));
    }

    @PostMapping("/balances/allocate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<LeaveBalanceDto>> allocateBalance(
            @Valid @RequestBody LeaveBalanceDto.AllocateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Leave balance allocated", leaveService.allocateBalance(request)));
    }

    // --- Leave Requests ---

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<LeaveRequestDto>>> searchLeaveRequests(
            @RequestParam(required = false) LeaveStatus status,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long leaveTypeId,
            @RequestParam(defaultValue = "false") boolean teamOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                leaveService.searchLeaveRequests(status, employeeId, departmentId, leaveTypeId, teamOnly, page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LeaveRequestDto>> applyLeave(
            @Valid @RequestBody LeaveRequestDto.ApplyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Leave application submitted", leaveService.applyLeave(request)));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> approveLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveRequestDto.DecisionRequest decision
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Leave request approved", leaveService.approveLeave(id, decision)));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> rejectLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveRequestDto.DecisionRequest decision
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Leave request rejected", leaveService.rejectLeave(id, decision)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> cancelLeave(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Leave request cancelled", leaveService.cancelLeave(id)));
    }
}
