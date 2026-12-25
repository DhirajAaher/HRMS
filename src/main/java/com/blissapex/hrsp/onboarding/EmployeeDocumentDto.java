package com.blissapex.hrsp.onboarding;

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
public class EmployeeDocumentDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private DocumentType documentType;
    private String title;
    private String originalFileName;
    private String mimeType;
    private Long fileSizeBytes;
    private String driveFileId;
    private String driveWebViewLink;
    private DocumentVerificationStatus verificationStatus;
    private String reviewerComments;
    private String verifiedBy;
    private LocalDateTime verifiedAt;
    private LocalDateTime createdAt;

    public static EmployeeDocumentDto from(EmployeeDocument doc) {
        return EmployeeDocumentDto.builder()
                .id(doc.getId())
                .employeeId(doc.getEmployee().getId())
                .employeeCode(doc.getEmployee().getEmployeeCode())
                .employeeName(doc.getEmployee().getFullName())
                .documentType(doc.getDocumentType())
                .title(doc.getTitle())
                .originalFileName(doc.getOriginalFileName())
                .mimeType(doc.getMimeType())
                .fileSizeBytes(doc.getFileSizeBytes())
                .driveFileId(doc.getDriveFileId())
                .driveWebViewLink(doc.getDriveWebViewLink())
                .verificationStatus(doc.getVerificationStatus())
                .reviewerComments(doc.getReviewerComments())
                .verifiedBy(doc.getVerifiedBy())
                .verifiedAt(doc.getVerifiedAt())
                .createdAt(doc.getCreatedAt())
                .build();
    }

    @Data
    public static class VerifyRequest {
        @NotNull(message = "Verification status is required")
        private DocumentVerificationStatus status;

        @Size(max = 600)
        private String comments;
    }
}
