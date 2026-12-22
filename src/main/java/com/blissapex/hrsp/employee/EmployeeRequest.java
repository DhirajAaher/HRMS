package com.blissapex.hrsp.employee;

import com.blissapex.hrsp.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class EmployeeRequest {

    @NotBlank(message = "Employee code is required")
    @Size(max = 30)
    private String employeeCode;

    @NotBlank(message = "First name is required")
    @Size(max = 60)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 60)
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 120)
    private String email;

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

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    @Size(max = 40)
    private String employmentType = "FULL_TIME";

    private EmploymentStatus status = EmploymentStatus.ACTIVE;

    @Size(max = 100)
    private String workLocation;

    private Long departmentId;
    private Long designationId;
    private Long managerId;
    private Long userId;

    // Optional inline account creation or role sync
    private boolean createUserAccount = false;
    private boolean updateUserRole = false;
    private String username;
    private String password;
    private Role role = Role.EMPLOYEE;
}
