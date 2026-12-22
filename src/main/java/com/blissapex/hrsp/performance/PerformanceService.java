package com.blissapex.hrsp.performance;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.notification.NotificationService;
import com.blissapex.hrsp.notification.NotificationType;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PerformanceService {

    private final PerformanceReviewRepository performanceReviewRepository;
    private final EmployeeRepository employeeRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<PerformanceReviewDto> searchReviews(Long employeeId, String period, ReviewStatus status) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        Long effectiveEmployeeId = employeeId;
        Long scopeManagerId = null;

        if (role == Role.EMPLOYEE) {
            if (currentEmpId == null) return List.of();
            effectiveEmployeeId = currentEmpId;
        } else if (role == Role.MANAGER) {
            if (currentEmpId == null) return List.of();
            if (employeeId != null && employeeId.equals(currentEmpId)) {
                effectiveEmployeeId = currentEmpId;
            } else {
                scopeManagerId = currentEmpId;
            }
        }

        return performanceReviewRepository.search(effectiveEmployeeId, period, status, scopeManagerId).stream()
                .filter(pr -> role != Role.EMPLOYEE || pr.getStatus() != ReviewStatus.DRAFT)
                .map(PerformanceReviewDto::from)
                .toList();
    }

    @Transactional
    public PerformanceReviewDto createReview(PerformanceReviewDto.Request request) {
        Employee target = employeeRepository.findByIdWithDetails(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        Employee reviewer = validateReviewerAuthority(target);

        PerformanceReview review = PerformanceReview.builder()
                .employee(target)
                .reviewer(reviewer)
                .reviewPeriod(request.getReviewPeriod().trim())
                .goals(request.getGoals().trim())
                .achievements(request.getAchievements())
                .feedback(request.getFeedback())
                .rating(request.getRating())
                .status(request.getStatus() != null ? request.getStatus() : ReviewStatus.SUBMITTED)
                .reviewedAt(LocalDateTime.now())
                .build();

        PerformanceReview saved = performanceReviewRepository.save(review);
        auditLogService.log("CREATE_PERFORMANCE_REVIEW", "PerformanceReview", saved.getId(),
                "Created review for " + target.getEmployeeCode() + " (" + saved.getReviewPeriod() + ")");

        if (saved.getStatus() == ReviewStatus.SUBMITTED && target.getUser() != null) {
            notificationService.notifyUser(
                    target.getUser(),
                    "Performance Review Published (" + saved.getReviewPeriod() + ")",
                    "A performance review for " + saved.getReviewPeriod() + " has been submitted with rating "
                            + saved.getRating() + "/5.",
                    NotificationType.PERFORMANCE,
                    "PerformanceReview",
                    saved.getId()
            );
        }
        return PerformanceReviewDto.from(performanceReviewRepository.findByIdWithDetails(saved.getId()).orElse(saved));
    }

    @Transactional
    public PerformanceReviewDto updateReview(Long id, PerformanceReviewDto.Request request) {
        PerformanceReview review = performanceReviewRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("PerformanceReview", "id", id));

        validateReviewerAuthority(review.getEmployee());

        review.setReviewPeriod(request.getReviewPeriod().trim());
        review.setGoals(request.getGoals().trim());
        review.setAchievements(request.getAchievements());
        review.setFeedback(request.getFeedback());
        review.setRating(request.getRating());
        if (request.getStatus() != null) {
            review.setStatus(request.getStatus());
        }
        review.setReviewedAt(LocalDateTime.now());

        PerformanceReview saved = performanceReviewRepository.save(review);
        auditLogService.log("UPDATE_PERFORMANCE_REVIEW", "PerformanceReview", saved.getId(),
                "Updated review #" + saved.getId());
        return PerformanceReviewDto.from(saved);
    }

    @Transactional
    public PerformanceReviewDto acknowledgeReview(Long id, PerformanceReviewDto.AcknowledgeRequest request) {
        PerformanceReview review = performanceReviewRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("PerformanceReview", "id", id));

        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        if (currentEmpId == null || !review.getEmployee().getId().equals(currentEmpId)) {
            throw new ForbiddenException("Only the reviewed employee can acknowledge this performance review");
        }
        if (review.getStatus() == ReviewStatus.DRAFT) {
            throw new BadRequestException("Draft reviews cannot be acknowledged yet");
        }

        review.setStatus(ReviewStatus.ACKNOWLEDGED);
        if (request != null) {
            review.setEmployeeComments(request.getEmployeeComments());
        }
        PerformanceReview saved = performanceReviewRepository.save(review);
        auditLogService.log("ACKNOWLEDGE_PERFORMANCE_REVIEW", "PerformanceReview", saved.getId(),
                "Employee acknowledged review #" + saved.getId());
        return PerformanceReviewDto.from(saved);
    }

    private Employee validateReviewerAuthority(Employee target) {
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        if (currentEmpId != null && target.getId().equals(currentEmpId)) {
            throw new BadRequestException("You cannot submit a performance review for yourself");
        }
        if (role == Role.MANAGER) {
            if (currentEmpId == null || !target.isManagedBy(currentEmpId)) {
                throw new ForbiddenException("Managers can only review employees in their assigned team");
            }
        } else if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN) {
            throw new ForbiddenException("You do not have permission to create performance reviews");
        }
        return currentEmpId != null ? employeeRepository.findById(currentEmpId).orElse(null) : null;
    }
}
