package com.blissapex.hrsp.recruitment;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateDto {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String currentCompany;
    private BigDecimal totalExperienceYears;
    private String skills;
    private String resumeUrl;
    private String linkedinUrl;
    private String source;
    private String notes;

    public static CandidateDto from(Candidate c) {
        return CandidateDto.builder()
                .id(c.getId())
                .fullName(c.getFullName())
                .email(c.getEmail())
                .phone(c.getPhone())
                .currentCompany(c.getCurrentCompany())
                .totalExperienceYears(c.getTotalExperienceYears())
                .skills(c.getSkills())
                .resumeUrl(c.getResumeUrl())
                .linkedinUrl(c.getLinkedinUrl())
                .source(c.getSource())
                .notes(c.getNotes())
                .build();
    }

    @Data
    public static class Request {
        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 120)
        private String email;

        @Size(max = 25)
        private String phone;

        @Size(max = 120)
        private String currentCompany;

        private BigDecimal totalExperienceYears;

        @Size(max = 500)
        private String skills;

        @Size(max = 300)
        private String resumeUrl;

        @Size(max = 300)
        private String linkedinUrl;

        @Size(max = 60)
        private String source;

        @Size(max = 500)
        private String notes;
    }
}
