package com.blissapex.hrsp.attendance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryDto {
    private int year;
    private int month;
    private long totalRecords;
    private long presentDays;
    private long lateDays;
    private long halfDays;
    private long absentDays;
    private long onLeaveDays;
    private BigDecimal totalWorkingHours;
    private BigDecimal averageWorkingHours;
}
