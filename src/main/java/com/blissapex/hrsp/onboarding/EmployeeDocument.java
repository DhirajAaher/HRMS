package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "employee_documents", indexes = {
        @Index(name = "idx_emp_docs_employee", columnList = "employee_id, active"),
        @Index(name = "idx_emp_docs_status", columnList = "verification_status"),
        @Index(name = "idx_emp_docs_type", columnList = "document_type")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeDocument extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 40)
    private DocumentType documentType;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "mime_type", nullable = false, length = 120)
    private String mimeType;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "drive_file_id", nullable = false, length = 128)
    private String driveFileId;

    @Column(name = "drive_folder_id", length = 128)
    private String driveFolderId;

    @Column(name = "drive_web_view_link", nullable = false, length = 500)
    private String driveWebViewLink;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 25)
    @Builder.Default
    private DocumentVerificationStatus verificationStatus = DocumentVerificationStatus.PENDING;

    @Column(name = "reviewer_comments", length = 600)
    private String reviewerComments;

    @Column(name = "verified_by", length = 120)
    private String verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "uploaded_by_user_id", nullable = false)
    private Long uploadedByUserId;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
