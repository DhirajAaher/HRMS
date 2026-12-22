package com.blissapex.hrsp.department;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<DepartmentDto> getAllDepartments(String q, Boolean active) {
        return departmentRepository.search(q, active).stream()
                .map(d -> DepartmentDto.from(d, employeeRepository.countByDepartmentIdAndStatus(d.getId(), EmploymentStatus.ACTIVE)))
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDto getDepartmentById(Long id) {
        Department d = findEntityById(id);
        long count = employeeRepository.countByDepartmentIdAndStatus(d.getId(), EmploymentStatus.ACTIVE);
        return DepartmentDto.from(d, count);
    }

    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest request) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department name already exists: " + name);
        }

        Employee manager = resolveManager(request.getManagerId());
        Department department = Department.builder()
                .code(code)
                .name(name)
                .description(request.getDescription())
                .manager(manager)
                .active(request.isActive())
                .build();

        Department saved = departmentRepository.save(department);
        auditLogService.log("CREATE_DEPARTMENT", "Department", saved.getId(),
                "Created department " + saved.getName() + " (" + saved.getCode() + ")");
        return DepartmentDto.from(saved, 0L);
    }

    @Transactional
    public DepartmentDto updateDepartment(Long id, DepartmentRequest request) {
        Department department = findEntityById(id);
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        departmentRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Department code already exists: " + code);
            }
        });
        departmentRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Department name already exists: " + name);
            }
        });

        department.setCode(code);
        department.setName(name);
        department.setDescription(request.getDescription());
        department.setManager(resolveManager(request.getManagerId()));
        department.setActive(request.isActive());

        Department saved = departmentRepository.save(department);
        auditLogService.log("UPDATE_DEPARTMENT", "Department", saved.getId(),
                "Updated department " + saved.getName());
        long count = employeeRepository.countByDepartmentIdAndStatus(saved.getId(), EmploymentStatus.ACTIVE);
        return DepartmentDto.from(saved, count);
    }

    @Transactional
    public DepartmentDto assignManager(Long departmentId, Long managerId) {
        Department department = findEntityById(departmentId);
        Employee manager = managerId != null ? resolveManager(managerId) : null;
        department.setManager(manager);
        Department saved = departmentRepository.save(department);
        auditLogService.log("ASSIGN_DEPARTMENT_MANAGER", "Department", saved.getId(),
                "Assigned manager " + (manager != null ? manager.getFullName() : "None") + " to " + saved.getName());
        long count = employeeRepository.countByDepartmentIdAndStatus(saved.getId(), EmploymentStatus.ACTIVE);
        return DepartmentDto.from(saved, count);
    }

    @Transactional
    public DepartmentDto toggleStatus(Long id, boolean active) {
        Department department = findEntityById(id);
        department.setActive(active);
        Department saved = departmentRepository.save(department);
        auditLogService.log(active ? "ACTIVATE_DEPARTMENT" : "DEACTIVATE_DEPARTMENT",
                "Department", saved.getId(), saved.getName());
        long count = employeeRepository.countByDepartmentIdAndStatus(saved.getId(), EmploymentStatus.ACTIVE);
        return DepartmentDto.from(saved, count);
    }

    @Transactional(readOnly = true)
    public Department findEntityById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));
    }

    private Employee resolveManager(Long managerId) {
        if (managerId == null) {
            return null;
        }
        return employeeRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager employee", "id", managerId));
    }
}
