package com.blissapex.hrsp.recruitment;

import com.blissapex.hrsp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "applications", indexes = {
                @Index(name = "idx_applications_status", columnList = "status"),
                @Index(name = "idx_applications_job", columnList = "job_opening_id")
}, uniqueConstraints = {
                @UniqueConstraint(name = "uk_application_job_candidate", columnNames = { "job_opening_id",
                                "candidate_id" })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Application extends BaseEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "job_opening_id", nullable = false)
        private JobOpening jobOpening;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "candidate_id", nullable = false)
        private Candidate candidate;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        @Builder.Default
        private ApplicationStatus status = ApplicationStatus.APPLIED;

        @Column(name = "applied_at", nullable = false)
        private LocalDateTime appliedAt;

        @Column(name = "interview_date")
        private LocalDateTime interviewDate;

        @Column(name = "interviewer_notes", length = 800)
        private String interviewerNotes;

        private Integer rating;

        @Column(name = "updated_by", length = 120)
        private String updatedBy;
}
