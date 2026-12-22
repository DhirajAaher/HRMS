package com.blissapex.hrsp.recruitment;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.designation.Designation;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "job_openings", indexes = {
        @Index(name = "idx_job_openings_status", columnList = "status"),
        @Index(name = "idx_job_openings_department", columnList = "department_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_openings_code", columnNames = "job_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobOpening extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_code", nullable = false, length = 30)
    private String jobCode;

    @Column(nullable = false, length = 150)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @Column(name = "employment_type", length = 40)
    @Builder.Default
    private String employmentType = "FULL_TIME";

    @Column(length = 100)
    private String location;

    @Column(name = "experience_range", length = 60)
    private String experienceRange;

    @Column(name = "salary_range", length = 80)
    private String salaryRange;

    @Column(name = "openings_count", nullable = false)
    @Builder.Default
    private Integer openingsCount = 1;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(length = 1500)
    private String requirements;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private JobStatus status = JobStatus.OPEN;

    @Column(name = "posted_by", length = 120)
    private String postedBy;

    @Column(name = "closing_date")
    private LocalDate closingDate;
}
