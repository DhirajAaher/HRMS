package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "onboarding_profiles", indexes = {
        @Index(name = "idx_onboarding_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_onboarding_employee", columnNames = "employee_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnboardingProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private OnboardingStatus status = OnboardingStatus.NOT_STARTED;

    @Column(name = "personal_info_completed", nullable = false)
    @Builder.Default
    private boolean personalInfoCompleted = false;

    @Column(name = "bank_tax_info_completed", nullable = false)
    @Builder.Default
    private boolean bankTaxInfoCompleted = false;

    @Column(name = "documents_uploaded", nullable = false)
    @Builder.Default
    private boolean documentsUploaded = false;

    @Column(name = "policy_acknowledged", nullable = false)
    @Builder.Default
    private boolean policyAcknowledged = false;

    @Column(name = "policy_acknowledged_at")
    private LocalDateTime policyAcknowledgedAt;

    @Column(name = "employee_notes", length = 1000)
    private String employeeNotes;

    @Column(name = "hr_comments", length = 1000)
    private String hrComments;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "reviewed_by", length = 120)
    private String reviewedBy;

    @Column(name = "drive_folder_id", length = 128)
    private String driveFolderId;
}
