package com.blissapex.hrsp.employee;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.common.PagedResponse;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.designation.Designation;
import com.blissapex.hrsp.designation.DesignationRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PagedResponse<EmployeeDto> searchEmployees(
            String q,
            Long departmentId,
            Long designationId,
            EmploymentStatus status,
            Long managerId,
            int page,
            int size
    ) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmployeeId = SecurityUtils.getCurrentEmployeeId();

        if (role == Role.EMPLOYEE) {
            if (currentEmployeeId == null) {
                return PagedResponse.from(Page.empty(PageRequest.of(page, size)));
            }
            Employee self = findEntityWithDetails(currentEmployeeId);
            List<EmployeeDto> list = List.of(EmployeeDto.from(self, true));
            return PagedResponse.from(new PageImpl<>(list, PageRequest.of(0, size), 1));
        }

        Long scopeManagerId = null;
        if (role == Role.MANAGER) {
            if (currentEmployeeId == null) {
                return PagedResponse.from(Page.empty(PageRequest.of(page, size)));
            }
            scopeManagerId = currentEmployeeId;
        }

        boolean fullAccess = role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
        Page<EmployeeDto> result = employeeRepository
                .search(q, departmentId, designationId, status, managerId, scopeManagerId, PageRequest.of(page, size))
                .map(emp -> EmployeeDto.from(emp, fullAccess || emp.getId().equals(currentEmployeeId)));
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getDirectoryOptions() {
        return employeeRepository.findByStatusOrderByFirstNameAsc(EmploymentStatus.ACTIVE).stream()
                .map(e -> EmployeeDto.builder()
                        .id(e.getId())
                        .employeeCode(e.getEmployeeCode())
                        .firstName(e.getFirstName())
                        .lastName(e.getLastName())
                        .fullName(e.getFullName())
                        .email(e.getEmail())
                        .departmentId(e.getDepartment() != null ? e.getDepartment().getId() : null)
                        .departmentName(e.getDepartment() != null ? e.getDepartment().getName() : null)
                        .designationTitle(e.getDesignation() != null ? e.getDesignation().getTitle() : null)
                        .userRole(e.getUser() != null ? e.getUser().getRole().name() : null)
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> getMyTeam() {
        Long currentEmployeeId = SecurityUtils.getCurrentEmployeeId();
        if (currentEmployeeId == null) {
            return List.of();
        }
        return employeeRepository.findTeamMembersByManagerId(currentEmployeeId).stream()
                .map(e -> EmployeeDto.from(e, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeDto getEmployeeById(Long id) {
        Employee emp = findEntityWithDetails(id);
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        if (role == Role.SUPER_ADMIN || role == Role.HR_ADMIN) {
            return EmployeeDto.from(emp, true);
        }
        if (emp.getId().equals(currentEmpId)) {
            return EmployeeDto.from(emp, true);
        }
        if (role == Role.MANAGER && emp.isManagedBy(currentEmpId)) {
            return EmployeeDto.from(emp, false);
        }
        throw new ForbiddenException("You are not authorized to view this employee's profile");
    }

    @Transactional(readOnly = true)
    public EmployeeDto getMyProfile() {
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        if (currentEmpId == null) {
            throw new ResourceNotFoundException("No employee profile is linked to your user account");
        }
        return EmployeeDto.from(findEntityWithDetails(currentEmpId), true);
    }

    @Transactional
    public EmployeeDto updateMyProfile(EmployeeProfileUpdateRequest request) {
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        if (currentEmpId == null) {
            throw new ResourceNotFoundException("No employee profile is linked to your user account");
        }
        Employee emp = findEntityWithDetails(currentEmpId);
        emp.setPhone(request.getPhone());
        emp.setAddress(request.getAddress());
        emp.setEmergencyContactName(request.getEmergencyContactName());
        emp.setEmergencyContactPhone(request.getEmergencyContactPhone());
        Employee saved = employeeRepository.save(emp);
        auditLogService.log("UPDATE_OWN_PROFILE", "Employee", saved.getId(),
                "Employee updated personal contact details: " + saved.getEmployeeCode());
        return EmployeeDto.from(saved, true);
    }

    @Transactional
    public EmployeeDto createEmployee(EmployeeRequest request) {
        String code = request.getEmployeeCode().trim().toUpperCase();
        String email = request.getEmail().trim().toLowerCase();

        if (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Employee code already exists: " + code);
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Employee email already exists: " + email);
        }

        User linkedUser = resolveOrCreateUser(request, email);

        Employee employee = Employee.builder()
                .employeeCode(code)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(email)
                .phone(request.getPhone())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .address(request.getAddress())
                .emergencyContactName(request.getEmergencyContactName())
                .emergencyContactPhone(request.getEmergencyContactPhone())
                .nationalId(request.getNationalId())
                .bankAccountNumber(request.getBankAccountNumber())
                .ifscCode(request.getIfscCode())
                .joiningDate(request.getJoiningDate())
                .employmentType(request.getEmploymentType() != null ? request.getEmploymentType() : "FULL_TIME")
                .status(request.getStatus() != null ? request.getStatus() : EmploymentStatus.ACTIVE)
                .workLocation(request.getWorkLocation())
                .department(resolveDepartment(request.getDepartmentId()))
                .designation(resolveDesignation(request.getDesignationId()))
                .manager(resolveManager(request.getManagerId(), null))
                .user(linkedUser)
                .build();

        Employee saved = employeeRepository.save(employee);
        eventPublisher.publishEvent(new EmployeeCreatedEvent(saved.getId()));
        auditLogService.log("CREATE_EMPLOYEE", "Employee", saved.getId(),
                "Created employee " + saved.getFullName() + " (" + saved.getEmployeeCode() + ")");
        return EmployeeDto.from(findEntityWithDetails(saved.getId()), true);
    }

    @Transactional
    public EmployeeDto updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = findEntityWithDetails(id);
        String code = request.getEmployeeCode().trim().toUpperCase();
        String email = request.getEmail().trim().toLowerCase();

        employeeRepository.findByEmployeeCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Employee code already exists: " + code);
            }
        });
        employeeRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Employee email already exists: " + email);
            }
        });

        if (request.getUserId() != null) {
            User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getUserId()));
            employeeRepository.findByUserId(user.getId()).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new DuplicateResourceException("User is already linked to another employee");
                }
            });
            employee.setUser(user);
        }

        employee.setEmployeeCode(code);
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(email);
        employee.setPhone(request.getPhone());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setAddress(request.getAddress());
        employee.setEmergencyContactName(request.getEmergencyContactName());
        employee.setEmergencyContactPhone(request.getEmergencyContactPhone());
        employee.setNationalId(request.getNationalId());
        employee.setBankAccountNumber(request.getBankAccountNumber());
        employee.setIfscCode(request.getIfscCode());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setEmploymentType(request.getEmploymentType() != null ? request.getEmploymentType() : "FULL_TIME");
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        employee.setWorkLocation(request.getWorkLocation());
        employee.setDepartment(resolveDepartment(request.getDepartmentId()));
        employee.setDesignation(resolveDesignation(request.getDesignationId()));
        employee.setManager(resolveManager(request.getManagerId(), id));

        if (employee.getUser() == null && request.isCreateUserAccount()) {
            employee.setUser(resolveOrCreateUser(request, email));
        } else if (employee.getUser() != null) {
            syncLinkedUser(employee.getUser(), employee.getFullName(), email, employee.getStatus(), request);
        }

        Employee saved = employeeRepository.save(employee);
        auditLogService.log("UPDATE_EMPLOYEE", "Employee", saved.getId(),
                "Updated employee " + saved.getFullName() + " (" + saved.getEmployeeCode() + ")");
        return EmployeeDto.from(findEntityWithDetails(saved.getId()), true);
    }

    @Transactional
    public EmployeeDto deactivateEmployee(Long id) {
        Employee employee = findEntityWithDetails(id);
        employee.setStatus(EmploymentStatus.INACTIVE);
        if (employee.getUser() != null) {
            employee.getUser().setActive(false);
            employee.getUser().incrementTokenVersion();
            userRepository.save(employee.getUser());
        }
        Employee saved = employeeRepository.save(employee);
        auditLogService.log("DEACTIVATE_EMPLOYEE", "Employee", saved.getId(),
                "Deactivated employee " + saved.getEmployeeCode());
        return EmployeeDto.from(saved, true);
    }

    @Transactional
    public EmployeeDto activateEmployee(Long id) {
        Employee employee = findEntityWithDetails(id);
        employee.setStatus(EmploymentStatus.ACTIVE);
        if (employee.getUser() != null) {
            employee.getUser().setActive(true);
            userRepository.save(employee.getUser());
        }
        Employee saved = employeeRepository.save(employee);
        auditLogService.log("ACTIVATE_EMPLOYEE", "Employee", saved.getId(),
                "Activated employee " + saved.getEmployeeCode());
        return EmployeeDto.from(saved, true);
    }

    @Transactional(readOnly = true)
    public Employee findEntityById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
    }

    @Transactional(readOnly = true)
    public Employee findEntityWithDetails(Long id) {
        return employeeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
    }

    private User resolveOrCreateUser(EmployeeRequest request, String employeeEmail) {
        if (request.getUserId() != null) {
            User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getUserId()));
            if (employeeRepository.existsByUserId(user.getId())) {
                throw new DuplicateResourceException("Selected user account is already linked to an employee");
            }
            return user;
        }
        if (request.isCreateUserAccount()) {
            String username = (request.getUsername() != null && !request.getUsername().isBlank())
                    ? request.getUsername().trim()
                    : request.getEmployeeCode().trim().toLowerCase();
            String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank())
                    ? request.getPassword()
                    : "Welcome@123";
            if (rawPassword.length() < 6) {
                throw new BadRequestException("Account password must be at least 6 characters");
            }
            if (userRepository.existsByUsernameIgnoreCase(username)) {
                throw new DuplicateResourceException("Username already exists: " + username);
            }
            if (userRepository.existsByEmailIgnoreCase(employeeEmail)) {
                throw new DuplicateResourceException("User email already exists: " + employeeEmail);
            }
            Role role = request.getRole() != null ? request.getRole() : Role.EMPLOYEE;
            if (role == Role.SUPER_ADMIN && SecurityUtils.getCurrentRole() != Role.SUPER_ADMIN) {
                throw new ForbiddenException("Only a Super Admin can create a SUPER_ADMIN user account");
            }
            User user = User.builder()
                    .username(username)
                    .email(employeeEmail)
                    .password(passwordEncoder.encode(rawPassword))
                    .fullName(request.getFirstName().trim() + " " + request.getLastName().trim())
                    .role(role)
                    .active(true)
                    .build();
            return userRepository.save(user);
        }
        return null;
    }

    private void syncLinkedUser(
            User linkedUser,
            String fullName,
            String email,
            EmploymentStatus status,
            EmployeeRequest request
    ) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(linkedUser.getId())) {
                throw new DuplicateResourceException("User email already exists: " + email);
            }
        });

        linkedUser.setFullName(fullName);
        linkedUser.setEmail(email);

        boolean revokeToken = false;
        if (status == EmploymentStatus.INACTIVE || status == EmploymentStatus.TERMINATED) {
            if (linkedUser.isActive()) {
                revokeToken = true;
            }
            linkedUser.setActive(false);
        } else if (status == EmploymentStatus.ACTIVE) {
            linkedUser.setActive(true);
        }

        if (request.isUpdateUserRole() && request.getRole() != null && request.getRole() != linkedUser.getRole()) {
            Role nextRole = request.getRole();
            Role callerRole = SecurityUtils.getCurrentRole();
            Long currentUserId = SecurityUtils.getCurrentUserId();

            if ((linkedUser.getRole() == Role.SUPER_ADMIN || nextRole == Role.SUPER_ADMIN)
                    && callerRole != Role.SUPER_ADMIN) {
                throw new ForbiddenException("Only a Super Admin can assign or modify a SUPER_ADMIN role");
            }
            if (linkedUser.getId().equals(currentUserId)
                    && linkedUser.getRole() == Role.SUPER_ADMIN
                    && nextRole != Role.SUPER_ADMIN) {
                throw new BadRequestException("You cannot remove your own SUPER_ADMIN role");
            }
            if (linkedUser.getRole() == Role.SUPER_ADMIN
                    && linkedUser.isActive()
                    && nextRole != Role.SUPER_ADMIN
                    && userRepository.countByRoleAndActiveTrue(Role.SUPER_ADMIN) <= 1) {
                throw new BadRequestException("At least one active SUPER_ADMIN account is required");
            }
            linkedUser.setRole(nextRole);
            revokeToken = true;
        }

        if (revokeToken) {
            linkedUser.incrementTokenVersion();
        }
        userRepository.save(linkedUser);
    }

    private Department resolveDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));
    }

    private Designation resolveDesignation(Long designationId) {
        if (designationId == null) {
            return null;
        }
        return designationRepository.findById(designationId)
                .orElseThrow(() -> new ResourceNotFoundException("Designation", "id", designationId));
    }

    private Employee resolveManager(Long managerId, Long selfId) {
        if (managerId == null) {
            return null;
        }
        if (selfId != null && selfId.equals(managerId)) {
            throw new BadRequestException("An employee cannot be assigned as their own manager");
        }
        return employeeRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager employee", "id", managerId));
    }
}
