package com.blissapex.hrsp.recruitment;

import com.blissapex.hrsp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "candidates", uniqueConstraints = {
        @UniqueConstraint(name = "uk_candidates_email", columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(length = 25)
    private String phone;

    @Column(name = "current_company", length = 120)
    private String currentCompany;

    @Column(name = "total_experience_years", precision = 4, scale = 1)
    private BigDecimal totalExperienceYears;

    @Column(length = 500)
    private String skills;

    @Column(name = "resume_url", length = 300)
    private String resumeUrl;

    @Column(name = "linkedin_url", length = 300)
    private String linkedinUrl;

    @Column(length = 60)
    private String source;

    @Column(length = 500)
    private String notes;
}
