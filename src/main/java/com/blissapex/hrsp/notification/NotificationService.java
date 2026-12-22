package com.blissapex.hrsp.notification;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.common.PagedResponse;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import com.blissapex.hrsp.user.User;
import com.blissapex.hrsp.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public void notifyUser(
            User recipient,
            String title,
            String message,
            NotificationType type,
            String referenceType,
            Long referenceId
    ) {
        if (recipient == null || !recipient.isActive()) {
            return;
        }
        Notification notification = Notification.builder()
                .recipient(recipient)
                .title(title)
                .message(message)
                .type(type)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .read(false)
                .build();
        notificationRepository.save(notification);
    }

    @Transactional
    public void notifyHrAdmins(String title, String message, NotificationType type, String refType, Long refId) {
        List<User> hrUsers = userRepository.findByRoleAndActiveTrue(Role.HR_ADMIN);
        for (User hr : hrUsers) {
            notifyUser(hr, title, message, type, refType, refId);
        }
    }

    @Transactional
    public int broadcastAnnouncement(AnnouncementRequest request) {
        List<User> recipients;
        if (request.getDepartmentId() != null) {
            recipients = employeeRepository.findByStatusOrderByFirstNameAsc(EmploymentStatus.ACTIVE).stream()
                    .filter(e -> e.getDepartment() != null
                            && e.getDepartment().getId().equals(request.getDepartmentId())
                            && e.getUser() != null && e.getUser().isActive())
                    .map(Employee::getUser)
                    .toList();
        } else {
            recipients = userRepository.findByActiveTrue();
        }

        for (User user : recipients) {
            notifyUser(user, request.getTitle().trim(), request.getMessage().trim(),
                    NotificationType.ANNOUNCEMENT, "Announcement", request.getDepartmentId());
        }
        auditLogService.log("BROADCAST_ANNOUNCEMENT", "Notification", request.getDepartmentId(),
                "Broadcast announcement '" + request.getTitle() + "' to " + recipients.size() + " users");
        return recipients.size();
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getMyNotifications(int page, int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<NotificationDto> result = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(NotificationDto::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return notificationRepository.countByRecipientIdAndReadFalse(SecurityUtils.getCurrentUserId());
    }

    @Transactional
    public NotificationDto markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        if (!notification.getRecipient().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new ForbiddenException("You cannot modify another user's notification");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationDto.from(notification);
    }

    @Transactional
    public int markAllAsRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Notification> unread = notificationRepository.findByRecipientIdAndReadFalse(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        return unread.size();
    }
}
