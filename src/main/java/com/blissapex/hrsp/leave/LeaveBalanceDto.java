package com.blissapex.hrsp.leave;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveBalanceDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private boolean paid;
    private Integer year;
    private Integer allocatedDays;
    private Integer usedDays;
    private Integer remainingDays;

    public static LeaveBalanceDto from(LeaveBalance lb) {
        return LeaveBalanceDto.builder()
                .id(lb.getId())
                .employeeId(lb.getEmployee().getId())
                .employeeCode(lb.getEmployee().getEmployeeCode())
                .employeeName(lb.getEmployee().getFullName())
                .leaveTypeId(lb.getLeaveType().getId())
                .leaveTypeCode(lb.getLeaveType().getCode())
                .leaveTypeName(lb.getLeaveType().getName())
                .paid(lb.getLeaveType().isPaid())
                .year(lb.getYear())
                .allocatedDays(lb.getAllocatedDays())
                .usedDays(lb.getUsedDays())
                .remainingDays(lb.getRemainingDays())
                .build();
    }

    @Data
    public static class AllocateRequest {
        @NotNull(message = "Employee ID is required")
        private Long employeeId;

        @NotNull(message = "Leave type ID is required")
        private Long leaveTypeId;

        @NotNull(message = "Year is required")
        private Integer year;

        @NotNull(message = "Allocated days is required")
        @Min(0)
        private Integer allocatedDays;
    }
}
