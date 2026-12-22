package com.blissapex.hrsp.employee;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmployeeDto {
    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String nationalId;
    private String bankAccountNumber;
    private String ifscCode;
    private LocalDate joiningDate;
    private String employmentType;
    private EmploymentStatus status;
    private String workLocation;
    private Long departmentId;
    private String departmentName;
    private Long designationId;
    private String designationTitle;
    private Long managerId;
    private String managerName;
    private String managerCode;
    private Long userId;
    private String username;
    private String userRole;
    private LocalDateTime createdAt;

    public static EmployeeDto from(Employee e, boolean includeSensitive) {
        return EmployeeDto.builder()
                .id(e.getId())
                .employeeCode(e.getEmployeeCode())
                .firstName(e.getFirstName())
                .lastName(e.getLastName())
                .fullName(e.getFullName())
                .email(e.getEmail())
                .phone(e.getPhone())
                .dateOfBirth(includeSensitive ? e.getDateOfBirth() : null)
                .gender(e.getGender())
                .address(includeSensitive ? e.getAddress() : null)
                .emergencyContactName(includeSensitive ? e.getEmergencyContactName() : null)
                .emergencyContactPhone(includeSensitive ? e.getEmergencyContactPhone() : null)
                .nationalId(includeSensitive ? e.getNationalId() : mask(e.getNationalId()))
                .bankAccountNumber(includeSensitive ? e.getBankAccountNumber() : mask(e.getBankAccountNumber()))
                .ifscCode(includeSensitive ? e.getIfscCode() : null)
                .joiningDate(e.getJoiningDate())
                .employmentType(e.getEmploymentType())
                .status(e.getStatus())
                .workLocation(e.getWorkLocation())
                .departmentId(e.getDepartment() != null ? e.getDepartment().getId() : null)
                .departmentName(e.getDepartment() != null ? e.getDepartment().getName() : null)
                .designationId(e.getDesignation() != null ? e.getDesignation().getId() : null)
                .designationTitle(e.getDesignation() != null ? e.getDesignation().getTitle() : null)
                .managerId(e.getManager() != null ? e.getManager().getId() : null)
                .managerName(e.getManager() != null ? e.getManager().getFullName() : null)
                .managerCode(e.getManager() != null ? e.getManager().getEmployeeCode() : null)
                .userId(e.getUser() != null ? e.getUser().getId() : null)
                .username(e.getUser() != null ? e.getUser().getUsername() : null)
                .userRole(e.getUser() != null ? e.getUser().getRole().name() : null)
                .createdAt(e.getCreatedAt())
                .build();
    }

    private static String mask(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() <= 4) {
            return "****";
        }
        return "****" + value.substring(value.length() - 4);
    }
}
