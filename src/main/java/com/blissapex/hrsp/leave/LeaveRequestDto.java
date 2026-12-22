package com.blissapex.hrsp.leave;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private boolean paid;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalDays;
    private String reason;
    private LeaveStatus status;
    private Long approverId;
    private String approverName;
    private String approverComment;
    private LocalDateTime appliedAt;
    private LocalDateTime reviewedAt;
    private boolean balanceDeducted;

    public static LeaveRequestDto from(LeaveRequest lr) {
        return LeaveRequestDto.builder()
                .id(lr.getId())
                .employeeId(lr.getEmployee().getId())
                .employeeCode(lr.getEmployee().getEmployeeCode())
                .employeeName(lr.getEmployee().getFullName())
                .departmentName(lr.getEmployee().getDepartment() != null
                        ? lr.getEmployee().getDepartment().getName()
                        : null)
                .leaveTypeId(lr.getLeaveType().getId())
                .leaveTypeCode(lr.getLeaveType().getCode())
                .leaveTypeName(lr.getLeaveType().getName())
                .paid(lr.getLeaveType().isPaid())
                .startDate(lr.getStartDate())
                .endDate(lr.getEndDate())
                .totalDays(lr.getTotalDays())
                .reason(lr.getReason())
                .status(lr.getStatus())
                .approverId(lr.getApprover() != null ? lr.getApprover().getId() : null)
                .approverName(lr.getApprover() != null ? lr.getApprover().getFullName() : null)
                .approverComment(lr.getApproverComment())
                .appliedAt(lr.getAppliedAt())
                .reviewedAt(lr.getReviewedAt())
                .balanceDeducted(lr.isBalanceDeducted())
                .build();
    }

    @Data
    public static class ApplyRequest {
        @NotNull(message = "Leave type is required")
        private Long leaveTypeId;

        @NotNull(message = "Start date is required")
        private LocalDate startDate;

        @NotNull(message = "End date is required")
        private LocalDate endDate;

        @NotBlank(message = "Reason is required")
        @Size(max = 600)
        private String reason;
    }

    @Data
    public static class DecisionRequest {
        @Size(max = 500)
        private String comment;
    }
}
