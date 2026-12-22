package com.blissapex.hrsp.designation;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/designations")
@RequiredArgsConstructor
public class DesignationController {

    private final DesignationService designationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<DesignationDto>>> getDesignations(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Boolean active
    ) {
        return ResponseEntity.ok(ApiResponse.ok(designationService.getAllDesignations(q, departmentId, active)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DesignationDto>> getDesignation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(designationService.getDesignationById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<DesignationDto>> createDesignation(
            @Valid @RequestBody DesignationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Designation created successfully", designationService.createDesignation(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<DesignationDto>> updateDesignation(
            @PathVariable Long id,
            @Valid @RequestBody DesignationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Designation updated successfully",
                designationService.updateDesignation(id, request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<DesignationDto>> toggleStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Designation status updated",
                designationService.toggleStatus(id, active)));
    }
}
