package com.blissapex.hrsp.employee;

import com.blissapex.hrsp.common.ApiResponse;
import com.blissapex.hrsp.common.PagedResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeDto>>> searchEmployees(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) EmploymentStatus status,
            @RequestParam(required = false) Long managerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                employeeService.searchEmployees(q, departmentId, designationId, status, managerId, page, size)));
    }

    @GetMapping("/directory")
    public ResponseEntity<ApiResponse<List<EmployeeDto>>> getDirectoryOptions() {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getDirectoryOptions()));
    }

    @GetMapping("/team")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<EmployeeDto>>> getMyTeam() {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getMyTeam()));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<EmployeeDto>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getMyProfile()));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<EmployeeDto>> updateMyProfile(
            @Valid @RequestBody EmployeeProfileUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully",
                employeeService.updateMyProfile(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeDto>> getEmployee(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getEmployeeById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeDto>> createEmployee(
            @Valid @RequestBody EmployeeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee created successfully", employeeService.createEmployee(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeDto>> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Employee updated successfully",
                employeeService.updateEmployee(id, request)));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeDto>> deactivateEmployee(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Employee deactivated", employeeService.deactivateEmployee(id)));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeDto>> activateEmployee(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Employee activated", employeeService.activateEmployee(id)));
    }
}
