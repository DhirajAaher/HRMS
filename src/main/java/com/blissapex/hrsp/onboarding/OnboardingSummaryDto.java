package com.blissapex.hrsp.onboarding;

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
public class OnboardingSummaryDto {
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String email;
    private String departmentName;
    private String designationTitle;
    private LocalDate joiningDate;
    private OnboardingStatus status;
    private int completionPercentage;
    private long totalDocuments;
    private long verifiedDocuments;
    private long pendingDocuments;
    private long rejectedDocuments;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;
}
