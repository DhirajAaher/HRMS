package com.blissapex.hrsp.employee;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.designation.Designation;
import com.blissapex.hrsp.security.SensitiveDataConverter;
import com.blissapex.hrsp.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "employees", indexes = {
        @Index(name = "idx_employees_department", columnList = "department_id"),
        @Index(name = "idx_employees_designation", columnList = "designation_id"),
        @Index(name = "idx_employees_manager", columnList = "manager_id"),
        @Index(name = "idx_employees_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_employees_code", columnNames = "employee_code"),
        @UniqueConstraint(name = "uk_employees_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_employees_user", columnNames = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, length = 30)
    private String employeeCode;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(length = 25)
    private String phone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Gender gender;

    @Column(length = 300)
    private String address;

    @Column(name = "emergency_contact_name", length = 100)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 25)
    private String emergencyContactPhone;

    @Convert(converter = SensitiveDataConverter.class)
    @Column(name = "national_id", length = 255)
    private String nationalId;

    @Convert(converter = SensitiveDataConverter.class)
    @Column(name = "bank_account_number", length = 255)
    private String bankAccountNumber;

    @Convert(converter = SensitiveDataConverter.class)
    @Column(name = "ifsc_code", length = 255)
    private String ifscCode;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(name = "employment_type", length = 40)
    @Builder.Default
    private String employmentType = "FULL_TIME";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private EmploymentStatus status = EmploymentStatus.ACTIVE;

    @Column(name = "work_location", length = 100)
    private String workLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Employee manager;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isManagedBy(Long managerEmpId) {
        if (managerEmpId == null) {
            return false;
        }
        boolean directManager = this.manager != null && managerEmpId.equals(this.manager.getId());
        boolean departmentManager = this.department != null
                && this.department.getManager() != null
                && managerEmpId.equals(this.department.getManager().getId());
        return directManager || departmentManager;
    }
}
