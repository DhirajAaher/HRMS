package com.blissapex.hrsp.recruitment;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruitment")
@RequiredArgsConstructor
public class RecruitmentController {

    private final RecruitmentService recruitmentService;

    // --- Job Openings ---

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<List<JobOpeningDto>>> searchJobs(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.ok(recruitmentService.searchJobs(status, departmentId, q)));
    }

    @PostMapping("/jobs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<JobOpeningDto>> createJob(@Valid @RequestBody JobOpeningDto.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job opening created", recruitmentService.createJob(request)));
    }

    @PutMapping("/jobs/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<JobOpeningDto>> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody JobOpeningDto.Request request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Job opening updated", recruitmentService.updateJob(id, request)));
    }

    // --- Candidates ---

    @GetMapping("/candidates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<CandidateDto>>> searchCandidates(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(ApiResponse.ok(recruitmentService.searchCandidates(q)));
    }

    @PostMapping("/candidates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<CandidateDto>> createCandidate(
            @Valid @RequestBody CandidateDto.Request request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Candidate registered", recruitmentService.createCandidate(request)));
    }

    @PutMapping("/candidates/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<CandidateDto>> updateCandidate(
            @PathVariable Long id,
            @Valid @RequestBody CandidateDto.Request request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Candidate updated", recruitmentService.updateCandidate(id, request)));
    }

    // --- Applications ---

    @GetMapping("/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<ApplicationDto>>> searchApplications(
            @RequestParam(required = false) Long jobOpeningId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.ok(recruitmentService.searchApplications(jobOpeningId, status, q)));
    }

    @PostMapping("/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationDto>> createApplication(
            @Valid @RequestBody ApplicationDto.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application recorded", recruitmentService.createApplication(request)));
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationDto>> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationDto.UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Application status updated",
                recruitmentService.updateApplicationStatus(id, request)));
    }
}
