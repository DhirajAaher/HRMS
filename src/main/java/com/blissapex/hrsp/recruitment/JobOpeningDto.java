package com.blissapex.hrsp.recruitment;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobOpeningDto {
    private Long id;
    private String jobCode;
    private String title;
    private Long departmentId;
    private String departmentName;
    private Long designationId;
    private String designationTitle;
    private String employmentType;
    private String location;
    private String experienceRange;
    private String salaryRange;
    private Integer openingsCount;
    private String description;
    private String requirements;
    private JobStatus status;
    private String postedBy;
    private LocalDate closingDate;
    private long applicationCount;

    public static JobOpeningDto from(JobOpening j, long applicationCount) {
        return JobOpeningDto.builder()
                .id(j.getId())
                .jobCode(j.getJobCode())
                .title(j.getTitle())
                .departmentId(j.getDepartment() != null ? j.getDepartment().getId() : null)
                .departmentName(j.getDepartment() != null ? j.getDepartment().getName() : null)
                .designationId(j.getDesignation() != null ? j.getDesignation().getId() : null)
                .designationTitle(j.getDesignation() != null ? j.getDesignation().getTitle() : null)
                .employmentType(j.getEmploymentType())
                .location(j.getLocation())
                .experienceRange(j.getExperienceRange())
                .salaryRange(j.getSalaryRange())
                .openingsCount(j.getOpeningsCount())
                .description(j.getDescription())
                .requirements(j.getRequirements())
                .status(j.getStatus())
                .postedBy(j.getPostedBy())
                .closingDate(j.getClosingDate())
                .applicationCount(applicationCount)
                .build();
    }

    @Data
    public static class Request {
        @NotBlank(message = "Job code is required")
        @Size(max = 30)
        private String jobCode;

        @NotBlank(message = "Job title is required")
        @Size(max = 150)
        private String title;

        private Long departmentId;
        private Long designationId;

        @Size(max = 40)
        private String employmentType = "FULL_TIME";

        @Size(max = 100)
        private String location;

        @Size(max = 60)
        private String experienceRange;

        @Size(max = 80)
        private String salaryRange;

        @NotNull
        @Min(1)
        private Integer openingsCount = 1;

        @NotBlank(message = "Job description is required")
        @Size(max = 2000)
        private String description;

        @Size(max = 1500)
        private String requirements;

        private JobStatus status = JobStatus.OPEN;
        private LocalDate closingDate;
    }
}
