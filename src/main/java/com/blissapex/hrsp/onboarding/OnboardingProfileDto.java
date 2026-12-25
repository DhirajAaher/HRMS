package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.Gender;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingProfileDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String email;
    private String departmentName;
    private String designationTitle;
    private LocalDate joiningDate;

    private OnboardingStatus status;
    private int completionPercentage;
    private boolean personalInfoCompleted;
    private boolean bankTaxInfoCompleted;
    private boolean documentsUploaded;
    private boolean policyAcknowledged;
    private LocalDateTime policyAcknowledgedAt;

    private String employeeNotes;
    private String hrComments;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;
    private String reviewedBy;
    private boolean driveConfigured;

    // Personal & Bank details for onboarding form / HR review
    private String phone;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String nationalId;
    private String bankAccountNumber;
    private String ifscCode;

    private int totalDocuments;
    private int verifiedDocuments;
    private int pendingDocuments;
    private List<EmployeeDocumentDto> documents;

    public static OnboardingProfileDto from(
            OnboardingProfile profile,
            List<EmployeeDocument> docs,
            boolean driveConfigured
    ) {
        Employee emp = profile.getEmployee();
        int completedSteps = 0;
        if (profile.isPersonalInfoCompleted()) completedSteps++;
        if (profile.isBankTaxInfoCompleted()) completedSteps++;
        if (profile.isDocumentsUploaded()) completedSteps++;
        if (profile.isPolicyAcknowledged()) completedSteps++;

        int verified = (int) docs.stream()
                .filter(d -> d.getVerificationStatus() == DocumentVerificationStatus.VERIFIED)
                .count();
        int pending = (int) docs.stream()
                .filter(d -> d.getVerificationStatus() == DocumentVerificationStatus.PENDING)
                .count();

        return OnboardingProfileDto.builder()
                .id(profile.getId())
                .employeeId(emp.getId())
                .employeeCode(emp.getEmployeeCode())
                .employeeName(emp.getFullName())
                .email(emp.getEmail())
                .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .designationTitle(emp.getDesignation() != null ? emp.getDesignation().getTitle() : null)
                .joiningDate(emp.getJoiningDate())
                .status(profile.getStatus())
                .completionPercentage(completedSteps * 25)
                .personalInfoCompleted(profile.isPersonalInfoCompleted())
                .bankTaxInfoCompleted(profile.isBankTaxInfoCompleted())
                .documentsUploaded(profile.isDocumentsUploaded())
                .policyAcknowledged(profile.isPolicyAcknowledged())
                .policyAcknowledgedAt(profile.getPolicyAcknowledgedAt())
                .employeeNotes(profile.getEmployeeNotes())
                .hrComments(profile.getHrComments())
                .submittedAt(profile.getSubmittedAt())
                .completedAt(profile.getCompletedAt())
                .reviewedBy(profile.getReviewedBy())
                .driveConfigured(driveConfigured)
                .phone(emp.getPhone())
                .dateOfBirth(emp.getDateOfBirth())
                .gender(emp.getGender())
                .address(emp.getAddress())
                .emergencyContactName(emp.getEmergencyContactName())
                .emergencyContactPhone(emp.getEmergencyContactPhone())
                .nationalId(emp.getNationalId())
                .bankAccountNumber(emp.getBankAccountNumber())
                .ifscCode(emp.getIfscCode())
                .totalDocuments(docs.size())
                .verifiedDocuments(verified)
                .pendingDocuments(pending)
                .documents(docs.stream().map(EmployeeDocumentDto::from).toList())
                .build();
    }

    @Data
    public static class UpdateStepsRequest {
        @Size(max = 25)
        private String phone;

        private LocalDate dateOfBirth;
        private Gender gender;

        @Size(max = 300)
        private String address;

        @Size(max = 100)
        private String emergencyContactName;

        @Size(max = 25)
        private String emergencyContactPhone;

        @Size(max = 50)
        private String nationalId;

        @Size(max = 50)
        private String bankAccountNumber;

        @Size(max = 30)
        private String ifscCode;

        private boolean policyAcknowledged;

        @Size(max = 1000)
        private String employeeNotes;
    }

    @Data
    public static class HrReviewRequest {
        @NotNull(message = "Onboarding review status is required")
        private OnboardingStatus status;

        @Size(max = 1000)
        private String hrComments;
    }
}
