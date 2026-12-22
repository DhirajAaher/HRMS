package com.blissapex.hrsp.recruitment;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationDto {
    private Long id;
    private Long jobOpeningId;
    private String jobCode;
    private String jobTitle;
    private String departmentName;
    private Long candidateId;
    private String candidateName;
    private String candidateEmail;
    private String candidatePhone;
    private String candidateSkills;
    private ApplicationStatus status;
    private LocalDateTime appliedAt;
    private LocalDateTime interviewDate;
    private String interviewerNotes;
    private Integer rating;
    private String updatedBy;

    public static ApplicationDto from(Application a) {
        return ApplicationDto.builder()
                .id(a.getId())
                .jobOpeningId(a.getJobOpening().getId())
                .jobCode(a.getJobOpening().getJobCode())
                .jobTitle(a.getJobOpening().getTitle())
                .departmentName(a.getJobOpening().getDepartment() != null
                        ? a.getJobOpening().getDepartment().getName()
                        : null)
                .candidateId(a.getCandidate().getId())
                .candidateName(a.getCandidate().getFullName())
                .candidateEmail(a.getCandidate().getEmail())
                .candidatePhone(a.getCandidate().getPhone())
                .candidateSkills(a.getCandidate().getSkills())
                .status(a.getStatus())
                .appliedAt(a.getAppliedAt())
                .interviewDate(a.getInterviewDate())
                .interviewerNotes(a.getInterviewerNotes())
                .rating(a.getRating())
                .updatedBy(a.getUpdatedBy())
                .build();
    }

    @Data
    public static class CreateRequest {
        @NotNull(message = "Job opening ID is required")
        private Long jobOpeningId;

        @NotNull(message = "Candidate ID is required")
        private Long candidateId;

        private LocalDateTime interviewDate;

        @Size(max = 800)
        private String interviewerNotes;
    }

    @Data
    public static class UpdateStatusRequest {
        @NotNull(message = "Application status is required")
        private ApplicationStatus status;

        private LocalDateTime interviewDate;

        @Size(max = 800)
        private String interviewerNotes;

        @Min(1)
        @Max(5)
        private Integer rating;
    }
}
