package com.blissapex.hrsp.performance;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceReviewDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private Long reviewerId;
    private String reviewerName;
    private String reviewPeriod;
    private String goals;
    private String achievements;
    private String feedback;
    private BigDecimal rating;
    private ReviewStatus status;
    private LocalDateTime reviewedAt;
    private String employeeComments;

    public static PerformanceReviewDto from(PerformanceReview pr) {
        return PerformanceReviewDto.builder()
                .id(pr.getId())
                .employeeId(pr.getEmployee().getId())
                .employeeCode(pr.getEmployee().getEmployeeCode())
                .employeeName(pr.getEmployee().getFullName())
                .departmentName(pr.getEmployee().getDepartment() != null
                        ? pr.getEmployee().getDepartment().getName()
                        : null)
                .reviewerId(pr.getReviewer() != null ? pr.getReviewer().getId() : null)
                .reviewerName(pr.getReviewer() != null ? pr.getReviewer().getFullName() : null)
                .reviewPeriod(pr.getReviewPeriod())
                .goals(pr.getGoals())
                .achievements(pr.getAchievements())
                .feedback(pr.getFeedback())
                .rating(pr.getRating())
                .status(pr.getStatus())
                .reviewedAt(pr.getReviewedAt())
                .employeeComments(pr.getEmployeeComments())
                .build();
    }

    @Data
    public static class Request {
        @NotNull(message = "Employee ID is required")
        private Long employeeId;

        @NotBlank(message = "Review period is required")
        @Size(max = 60)
        private String reviewPeriod;

        @NotBlank(message = "Goals are required")
        @Size(max = 1500)
        private String goals;

        @Size(max = 1500)
        private String achievements;

        @Size(max = 1500)
        private String feedback;

        @NotNull(message = "Rating is required")
        @DecimalMin("1.0")
        @DecimalMax("5.0")
        private BigDecimal rating;

        private ReviewStatus status = ReviewStatus.SUBMITTED;
    }

    @Data
    public static class AcknowledgeRequest {
        @Size(max = 1000)
        private String employeeComments;
    }
}
