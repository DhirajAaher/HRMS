package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/onboarding")
@RequiredArgsConstructor
public class OnboardingController {

    private final OnboardingService onboardingService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<OnboardingProfileDto>> getMyOnboarding() {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.getMyOnboarding()));
    }

    @PutMapping("/me/steps")
    public ResponseEntity<ApiResponse<OnboardingProfileDto>> updateMySteps(
            @Valid @RequestBody OnboardingProfileDto.UpdateStepsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding progress saved", onboardingService.updateMySteps(request)));
    }

    @PostMapping("/me/submit")
    public ResponseEntity<ApiResponse<OnboardingProfileDto>> submitMyOnboarding() {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding submitted for HR verification",
                onboardingService.submitMyOnboarding()));
    }

    @PostMapping(value = "/me/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<EmployeeDocumentDto>> uploadMyDocument(
            @RequestParam DocumentType documentType,
            @RequestParam(required = false) String title,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded to Google Drive",
                        onboardingService.uploadMyDocument(documentType, title, file)));
    }

    @DeleteMapping("/me/documents/{docId}")
    public ResponseEntity<ApiResponse<Void>> deleteMyDocument(@PathVariable Long docId) {
        onboardingService.deleteMyDocument(docId);
        return ResponseEntity.ok(ApiResponse.okMessage("Document deleted"));
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<List<OnboardingSummaryDto>>> getAllEmployeesOnboarding(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) OnboardingStatus status,
            @RequestParam(required = false) Long departmentId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                onboardingService.getAllOnboardingSummaries(q, status, departmentId)));
    }

    @GetMapping("/employees/{employeeId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<OnboardingProfileDto>> getEmployeeOnboarding(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.getEmployeeOnboarding(employeeId)));
    }

    @PatchMapping("/documents/{docId}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeDocumentDto>> verifyDocument(
            @PathVariable Long docId,
            @Valid @RequestBody EmployeeDocumentDto.VerifyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Document review saved",
                onboardingService.verifyDocument(docId, request)));
    }

    @PatchMapping("/employees/{employeeId}/review")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<OnboardingProfileDto>> reviewOnboarding(
            @PathVariable Long employeeId,
            @Valid @RequestBody OnboardingProfileDto.HrReviewRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding status updated",
                onboardingService.reviewOnboarding(employeeId, request)));
    }

    @GetMapping("/documents/{docId}/link")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDocumentDriveLink(@PathVariable Long docId) {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.getAuthorizedDocumentLink(docId)));
    }

    @GetMapping("/documents/{docId}/download")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable Long docId) {
        OnboardingService.DocumentDownloadPayload payload = onboardingService.downloadAuthorizedDocument(docId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(payload.mimeType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(payload.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.add("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(payload.bytes());
    }
}
