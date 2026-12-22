package com.blissapex.hrsp.designation;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DesignationService {

    private final DesignationRepository designationRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<DesignationDto> getAllDesignations(String q, Long departmentId, Boolean active) {
        return designationRepository.search(q, departmentId, active).stream()
                .map(DesignationDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesignationDto getDesignationById(Long id) {
        return DesignationDto.from(findEntityById(id));
    }

    @Transactional
    public DesignationDto createDesignation(DesignationRequest request) {
        String code = request.getCode().trim().toUpperCase();
        String title = request.getTitle().trim();

        if (designationRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Designation code already exists: " + code);
        }
        if (designationRepository.existsByTitleIgnoreCase(title)) {
            throw new DuplicateResourceException("Designation title already exists: " + title);
        }

        Department department = resolveDepartment(request.getDepartmentId());
        Designation designation = Designation.builder()
                .code(code)
                .title(title)
                .level(request.getLevel())
                .description(request.getDescription())
                .department(department)
                .active(request.isActive())
                .build();

        Designation saved = designationRepository.save(designation);
        auditLogService.log("CREATE_DESIGNATION", "Designation", saved.getId(),
                "Created designation " + saved.getTitle() + " (" + saved.getCode() + ")");
        return DesignationDto.from(saved);
    }

    @Transactional
    public DesignationDto updateDesignation(Long id, DesignationRequest request) {
        Designation designation = findEntityById(id);
        String code = request.getCode().trim().toUpperCase();
        String title = request.getTitle().trim();

        designationRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Designation code already exists: " + code);
            }
        });
        designationRepository.findByTitleIgnoreCase(title).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Designation title already exists: " + title);
            }
        });

        designation.setCode(code);
        designation.setTitle(title);
        designation.setLevel(request.getLevel());
        designation.setDescription(request.getDescription());
        designation.setDepartment(resolveDepartment(request.getDepartmentId()));
        designation.setActive(request.isActive());

        Designation saved = designationRepository.save(designation);
        auditLogService.log("UPDATE_DESIGNATION", "Designation", saved.getId(),
                "Updated designation " + saved.getTitle());
        return DesignationDto.from(saved);
    }

    @Transactional
    public DesignationDto toggleStatus(Long id, boolean active) {
        Designation designation = findEntityById(id);
        designation.setActive(active);
        Designation saved = designationRepository.save(designation);
        auditLogService.log(active ? "ACTIVATE_DESIGNATION" : "DEACTIVATE_DESIGNATION",
                "Designation", saved.getId(), saved.getTitle());
        return DesignationDto.from(saved);
    }

    @Transactional(readOnly = true)
    public Designation findEntityById(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation", "id", id));
    }

    private Department resolveDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));
    }
}
