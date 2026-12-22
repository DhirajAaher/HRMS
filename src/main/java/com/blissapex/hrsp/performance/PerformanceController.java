package com.blissapex.hrsp.performance;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/performance")
@RequiredArgsConstructor
public class PerformanceController {

    private final PerformanceService performanceService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PerformanceReviewDto>>> searchReviews(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String period,
            @RequestParam(required = false) ReviewStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(performanceService.searchReviews(employeeId, period, status)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<PerformanceReviewDto>> createReview(
            @Valid @RequestBody PerformanceReviewDto.Request request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Performance review saved", performanceService.createReview(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<PerformanceReviewDto>> updateReview(
            @PathVariable Long id,
            @Valid @RequestBody PerformanceReviewDto.Request request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Performance review updated",
                performanceService.updateReview(id, request)));
    }

    @PatchMapping("/{id}/acknowledge")
    public ResponseEntity<ApiResponse<PerformanceReviewDto>> acknowledgeReview(
            @PathVariable Long id,
            @RequestBody(required = false) PerformanceReviewDto.AcknowledgeRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Performance review acknowledged",
                performanceService.acknowledgeReview(id, request)));
    }
}
