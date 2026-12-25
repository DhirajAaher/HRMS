package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeCreatedEvent;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.notification.NotificationService;
import com.blissapex.hrsp.notification.NotificationType;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "webp");
    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            "pdf", "application/pdf",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp"
    );

    private final OnboardingProfileRepository onboardingProfileRepository;
    private final EmployeeDocumentRepository employeeDocumentRepository;
    private final EmployeeRepository employeeRepository;
    private final DriveStorageService driveStorageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @EventListener
    @Transactional
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        employeeRepository.findById(event.employeeId())
                .ifPresent(this::getOrCreateProfileEntity);
    }

    @Transactional
    public OnboardingProfileDto getMyOnboarding() {
        Employee employee = requireCurrentEmployee();
        OnboardingProfile profile = getOrCreateProfileEntity(employee);
        List<EmployeeDocument> docs = employeeDocumentRepository
                .findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(employee.getId());
        return OnboardingProfileDto.from(profile, docs, driveStorageService.isConfigured());
    }

    @Transactional
    public OnboardingProfileDto updateMySteps(OnboardingProfileDto.UpdateStepsRequest request) {
        Employee employee = requireCurrentEmployee();
        OnboardingProfile profile = getOrCreateProfileEntity(employee);

        if (profile.getStatus() == OnboardingStatus.COMPLETED) {
            throw new BadRequestException("Onboarding is already completed. Contact HR if an update is required.");
        }

        employee.setPhone(trimOrNull(request.getPhone()));
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setAddress(trimOrNull(request.getAddress()));
        employee.setEmergencyContactName(trimOrNull(request.getEmergencyContactName()));
        employee.setEmergencyContactPhone(trimOrNull(request.getEmergencyContactPhone()));
        employee.setNationalId(trimOrNull(request.getNationalId()));
        employee.setBankAccountNumber(trimOrNull(request.getBankAccountNumber()));
        employee.setIfscCode(trimOrNull(request.getIfscCode()));
        employeeRepository.save(employee);

        boolean personalDone = hasText(employee.getPhone())
                && hasText(employee.getAddress())
                && hasText(employee.getEmergencyContactName())
                && hasText(employee.getEmergencyContactPhone());
        boolean bankDone = hasText(employee.getNationalId())
                && hasText(employee.getBankAccountNumber())
                && hasText(employee.getIfscCode());
        long activeDocs = employeeDocumentRepository.countByEmployeeIdAndActiveTrue(employee.getId());

        profile.setPersonalInfoCompleted(personalDone);
        profile.setBankTaxInfoCompleted(bankDone);
        profile.setDocumentsUploaded(activeDocs > 0);
        profile.setEmployeeNotes(trimOrNull(request.getEmployeeNotes()));

        if (request.isPolicyAcknowledged()) {
            if (!profile.isPolicyAcknowledged()) {
                profile.setPolicyAcknowledgedAt(LocalDateTime.now());
            }
            profile.setPolicyAcknowledged(true);
        } else {
            profile.setPolicyAcknowledged(false);
            profile.setPolicyAcknowledgedAt(null);
        }

        if (profile.getStatus() == OnboardingStatus.NOT_STARTED
                && (personalDone || bankDone || activeDocs > 0 || profile.isPolicyAcknowledged())) {
            profile.setStatus(OnboardingStatus.IN_PROGRESS);
        }

        OnboardingProfile saved = onboardingProfileRepository.save(profile);
        auditLogService.log("UPDATE_ONBOARDING_STEPS", "OnboardingProfile", saved.getId(),
                "Updated onboarding checklist for " + employee.getEmployeeCode());

        List<EmployeeDocument> docs = employeeDocumentRepository
                .findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(employee.getId());
        return OnboardingProfileDto.from(saved, docs, driveStorageService.isConfigured());
    }

    @Transactional
    public OnboardingProfileDto submitMyOnboarding() {
        Employee employee = requireCurrentEmployee();
        OnboardingProfile profile = getOrCreateProfileEntity(employee);

        if (profile.getStatus() == OnboardingStatus.COMPLETED) {
            throw new BadRequestException("Onboarding is already completed");
        }
        if (!profile.isPersonalInfoCompleted()) {
            throw new BadRequestException("Please complete Personal & Emergency Contact details first");
        }
        if (!profile.isBankTaxInfoCompleted()) {
            throw new BadRequestException("Please complete National ID and Bank Account details first");
        }
        long docCount = employeeDocumentRepository.countByEmployeeIdAndActiveTrue(employee.getId());
        if (docCount == 0) {
            throw new BadRequestException("Please upload at least one verification document before submitting");
        }
        if (!profile.isPolicyAcknowledged()) {
            throw new BadRequestException("Please acknowledge company policies before submitting");
        }

        profile.setDocumentsUploaded(true);
        profile.setStatus(OnboardingStatus.SUBMITTED);
        profile.setSubmittedAt(LocalDateTime.now());
        OnboardingProfile saved = onboardingProfileRepository.save(profile);

        auditLogService.log("SUBMIT_ONBOARDING", "OnboardingProfile", saved.getId(),
                employee.getEmployeeCode() + " submitted onboarding for HR review");

        notificationService.notifyHrAdmins(
                "Onboarding Submitted for Review",
                employee.getFullName() + " (" + employee.getEmployeeCode()
                        + ") completed onboarding steps and uploaded " + docCount + " document(s).",
                NotificationType.SYSTEM,
                "OnboardingProfile",
                saved.getId()
        );

        List<EmployeeDocument> docs = employeeDocumentRepository
                .findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(employee.getId());
        return OnboardingProfileDto.from(saved, docs, driveStorageService.isConfigured());
    }

    @Transactional
    public EmployeeDocumentDto uploadMyDocument(DocumentType documentType, String title, MultipartFile file) {
        Employee employee = requireCurrentEmployee();
        OnboardingProfile profile = getOrCreateProfileEntity(employee);

        if (profile.getStatus() == OnboardingStatus.COMPLETED) {
            throw new BadRequestException("Onboarding is already completed. Contact HR to reopen onboarding.");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a document file to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File size exceeds the 10 MB security limit");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file");
        }

        String sanitizedOriginal = sanitizeFileName(file.getOriginalFilename());
        String ext = extractExtension(sanitizedOriginal);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Unsupported file format. Allowed formats: PDF, JPG, JPEG, PNG, WEBP");
        }
        String canonicalMime = EXTENSION_TO_MIME.get(ext);
        validateFileMagicBytes(ext, content);

        String safeFolderName = employee.getEmployeeCode() + " - "
                + employee.getFullName().replaceAll("[^a-zA-Z0-9._ -]", "").trim();
        String driveFileName = documentType.name() + "_" + System.currentTimeMillis() + "_" + sanitizedOriginal;

        DriveStorageService.DriveUploadResult uploaded = driveStorageService.uploadFile(
                profile.getDriveFolderId(),
                safeFolderName,
                driveFileName,
                canonicalMime,
                content
        );

        profile.setDriveFolderId(uploaded.folderId());
        profile.setDocumentsUploaded(true);
        if (profile.getStatus() == OnboardingStatus.NOT_STARTED) {
            profile.setStatus(OnboardingStatus.IN_PROGRESS);
        }
        onboardingProfileRepository.save(profile);

        String effectiveTitle = hasText(title) ? title.trim() : documentType.name().replace('_', ' ');
        EmployeeDocument document = EmployeeDocument.builder()
                .employee(employee)
                .documentType(documentType)
                .title(effectiveTitle)
                .originalFileName(sanitizedOriginal)
                .mimeType(canonicalMime)
                .fileSizeBytes((long) content.length)
                .driveFileId(uploaded.fileId())
                .driveFolderId(uploaded.folderId())
                .driveWebViewLink(uploaded.webViewLink())
                .verificationStatus(DocumentVerificationStatus.PENDING)
                .uploadedByUserId(SecurityUtils.getCurrentUserId())
                .active(true)
                .build();

        EmployeeDocument saved = employeeDocumentRepository.save(document);
        auditLogService.log("UPLOAD_ONBOARDING_DOCUMENT", "EmployeeDocument", saved.getId(),
                employee.getEmployeeCode() + " uploaded " + documentType + " (" + sanitizedOriginal + ") to Google Drive");
        return EmployeeDocumentDto.from(saved);
    }

    @Transactional
    public void deleteMyDocument(Long docId) {
        Employee employee = requireCurrentEmployee();
        EmployeeDocument doc = employeeDocumentRepository.findActiveByIdWithEmployee(docId)
                .orElseThrow(() -> new ResourceNotFoundException("EmployeeDocument", "id", docId));

        if (!doc.getEmployee().getId().equals(employee.getId())) {
            throw new ForbiddenException("You can only delete your own documents");
        }
        if (doc.getVerificationStatus() == DocumentVerificationStatus.VERIFIED) {
            throw new BadRequestException("Verified documents cannot be deleted");
        }

        doc.setActive(false);
        employeeDocumentRepository.save(doc);
        driveStorageService.deleteFile(doc.getDriveFileId());

        long remainingDocs = employeeDocumentRepository.countByEmployeeIdAndActiveTrue(employee.getId());
        onboardingProfileRepository.findByEmployeeId(employee.getId()).ifPresent(profile -> {
            profile.setDocumentsUploaded(remainingDocs > 0);
            onboardingProfileRepository.save(profile);
        });

        auditLogService.log("DELETE_ONBOARDING_DOCUMENT", "EmployeeDocument", doc.getId(),
                employee.getEmployeeCode() + " removed document " + doc.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public List<OnboardingSummaryDto> getAllOnboardingSummaries(
            String q,
            OnboardingStatus statusFilter,
            Long departmentId
    ) {
        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(e -> e.getStatus() != EmploymentStatus.TERMINATED)
                .sorted(Comparator.comparing(Employee::getEmployeeCode))
                .toList();

        Map<Long, OnboardingProfile> profilesByEmpId = new HashMap<>();
        for (OnboardingProfile p : onboardingProfileRepository.findAllWithEmployeeDetails()) {
            profilesByEmpId.put(p.getEmployee().getId(), p);
        }

        Map<Long, List<EmployeeDocument>> docsByEmpId = new HashMap<>();
        for (EmployeeDocument d : employeeDocumentRepository.findAllActiveWithEmployee()) {
            docsByEmpId.computeIfAbsent(d.getEmployee().getId(), k -> new ArrayList<>()).add(d);
        }

        String query = q != null ? q.trim().toLowerCase() : "";
        List<OnboardingSummaryDto> summaries = new ArrayList<>();

        for (Employee emp : employees) {
            if (departmentId != null && (emp.getDepartment() == null || !emp.getDepartment().getId().equals(departmentId))) {
                continue;
            }
            if (!query.isEmpty()) {
                boolean matches = emp.getEmployeeCode().toLowerCase().contains(query)
                        || emp.getFullName().toLowerCase().contains(query)
                        || emp.getEmail().toLowerCase().contains(query);
                if (!matches) continue;
            }

            OnboardingProfile profile = profilesByEmpId.get(emp.getId());
            OnboardingStatus st = profile != null ? profile.getStatus() : OnboardingStatus.NOT_STARTED;
            if (statusFilter != null && st != statusFilter) {
                continue;
            }

            int completedSteps = 0;
            if (profile != null) {
                if (profile.isPersonalInfoCompleted()) completedSteps++;
                if (profile.isBankTaxInfoCompleted()) completedSteps++;
                if (profile.isDocumentsUploaded()) completedSteps++;
                if (profile.isPolicyAcknowledged()) completedSteps++;
            }

            List<EmployeeDocument> empDocs = docsByEmpId.getOrDefault(emp.getId(), List.of());
            long verified = empDocs.stream().filter(d -> d.getVerificationStatus() == DocumentVerificationStatus.VERIFIED).count();
            long pending = empDocs.stream().filter(d -> d.getVerificationStatus() == DocumentVerificationStatus.PENDING).count();
            long rejected = empDocs.stream().filter(d -> d.getVerificationStatus() == DocumentVerificationStatus.REJECTED).count();

            summaries.add(OnboardingSummaryDto.builder()
                    .employeeId(emp.getId())
                    .employeeCode(emp.getEmployeeCode())
                    .employeeName(emp.getFullName())
                    .email(emp.getEmail())
                    .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                    .designationTitle(emp.getDesignation() != null ? emp.getDesignation().getTitle() : null)
                    .joiningDate(emp.getJoiningDate())
                    .status(st)
                    .completionPercentage(completedSteps * 25)
                    .totalDocuments(empDocs.size())
                    .verifiedDocuments(verified)
                    .pendingDocuments(pending)
                    .rejectedDocuments(rejected)
                    .submittedAt(profile != null ? profile.getSubmittedAt() : null)
                    .completedAt(profile != null ? profile.getCompletedAt() : null)
                    .build());
        }
        return summaries;
    }

    @Transactional
    public OnboardingProfileDto getEmployeeOnboarding(Long employeeId) {
        Employee emp = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));
        OnboardingProfile profile = getOrCreateProfileEntity(emp);
        List<EmployeeDocument> docs = employeeDocumentRepository
                .findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(emp.getId());

        auditLogService.log("VIEW_EMPLOYEE_ONBOARDING", "OnboardingProfile", profile.getId(),
                "Viewed onboarding & documents for " + emp.getEmployeeCode());
        return OnboardingProfileDto.from(profile, docs, driveStorageService.isConfigured());
    }

    @Transactional
    public EmployeeDocumentDto verifyDocument(Long docId, EmployeeDocumentDto.VerifyRequest request) {
        EmployeeDocument doc = employeeDocumentRepository.findActiveByIdWithEmployee(docId)
                .orElseThrow(() -> new ResourceNotFoundException("EmployeeDocument", "id", docId));

        if (request.getStatus() == DocumentVerificationStatus.PENDING) {
            throw new BadRequestException("Document review status must be VERIFIED or REJECTED");
        }
        if (request.getStatus() == DocumentVerificationStatus.REJECTED && !hasText(request.getComments())) {
            throw new BadRequestException("Please provide a rejection reason when rejecting a document");
        }

        String actor = SecurityUtils.getCurrentUser().getFullName();
        doc.setVerificationStatus(request.getStatus());
        doc.setReviewerComments(trimOrNull(request.getComments()));
        doc.setVerifiedBy(actor);
        doc.setVerifiedAt(LocalDateTime.now());
        EmployeeDocument saved = employeeDocumentRepository.save(doc);

        auditLogService.log(
                request.getStatus() == DocumentVerificationStatus.VERIFIED
                        ? "VERIFY_ONBOARDING_DOCUMENT"
                        : "REJECT_ONBOARDING_DOCUMENT",
                "EmployeeDocument",
                saved.getId(),
                request.getStatus() + " " + saved.getDocumentType() + " for " + saved.getEmployee().getEmployeeCode()
        );

        if (saved.getEmployee().getUser() != null) {
            notificationService.notifyUser(
                    saved.getEmployee().getUser(),
                    "Document " + (request.getStatus() == DocumentVerificationStatus.VERIFIED ? "Verified" : "Rejected"),
                    "Your document '" + saved.getTitle() + "' was marked " + request.getStatus()
                            + (hasText(saved.getReviewerComments()) ? ": " + saved.getReviewerComments() : "."),
                    NotificationType.SYSTEM,
                    "EmployeeDocument",
                    saved.getId()
            );
        }
        return EmployeeDocumentDto.from(saved);
    }

    @Transactional
    public OnboardingProfileDto reviewOnboarding(Long employeeId, OnboardingProfileDto.HrReviewRequest request) {
        if (request.getStatus() != OnboardingStatus.COMPLETED
                && request.getStatus() != OnboardingStatus.CHANGES_REQUESTED) {
            throw new BadRequestException("HR review status must be COMPLETED or CHANGES_REQUESTED");
        }

        Employee emp = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));
        OnboardingProfile profile = getOrCreateProfileEntity(emp);
        List<EmployeeDocument> docs = employeeDocumentRepository
                .findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(emp.getId());

        if (request.getStatus() == OnboardingStatus.COMPLETED) {
            if (docs.isEmpty()) {
                throw new BadRequestException("Cannot complete onboarding without any uploaded documents");
            }
            boolean hasUnverifiedOrRejected = docs.stream()
                    .anyMatch(d -> d.getVerificationStatus() != DocumentVerificationStatus.VERIFIED);
            if (hasUnverifiedOrRejected) {
                throw new BadRequestException("All uploaded documents must be VERIFIED before completing onboarding");
            }
            profile.setCompletedAt(LocalDateTime.now());
        } else {
            if (!hasText(request.getHrComments())) {
                throw new BadRequestException("Please provide HR comments when requesting onboarding changes");
            }
            profile.setCompletedAt(null);
        }

        profile.setStatus(request.getStatus());
        profile.setHrComments(trimOrNull(request.getHrComments()));
        profile.setReviewedBy(SecurityUtils.getCurrentUser().getFullName());
        OnboardingProfile saved = onboardingProfileRepository.save(profile);

        auditLogService.log("REVIEW_ONBOARDING", "OnboardingProfile", saved.getId(),
                "Set onboarding status to " + saved.getStatus() + " for " + emp.getEmployeeCode());

        if (emp.getUser() != null) {
            notificationService.notifyUser(
                    emp.getUser(),
                    request.getStatus() == OnboardingStatus.COMPLETED
                            ? "Onboarding Completed"
                            : "Onboarding Changes Requested",
                    request.getStatus() == OnboardingStatus.COMPLETED
                            ? "Your onboarding and documents have been verified and approved by HR."
                            : "HR requested updates to your onboarding: " + saved.getHrComments(),
                    NotificationType.SYSTEM,
                    "OnboardingProfile",
                    saved.getId()
            );
        }
        return OnboardingProfileDto.from(saved, docs, driveStorageService.isConfigured());
    }

    @Transactional
    public Map<String, Object> getAuthorizedDocumentLink(Long docId) {
        EmployeeDocument doc = authorizeDocumentAccess(docId);
        auditLogService.log("VIEW_DOCUMENT_LINK", "EmployeeDocument", doc.getId(),
                "Accessed Google Drive link for " + doc.getEmployee().getEmployeeCode()
                        + " (" + doc.getOriginalFileName() + ")");
        return Map.of(
                "documentId", doc.getId(),
                "title", doc.getTitle(),
                "driveWebViewLink", doc.getDriveWebViewLink()
        );
    }

    @Transactional
    public DocumentDownloadPayload downloadAuthorizedDocument(Long docId) {
        EmployeeDocument doc = authorizeDocumentAccess(docId);
        byte[] bytes = driveStorageService.downloadFile(doc.getDriveFileId());
        auditLogService.log("DOWNLOAD_DOCUMENT", "EmployeeDocument", doc.getId(),
                "Downloaded document " + doc.getOriginalFileName() + " for " + doc.getEmployee().getEmployeeCode());
        return new DocumentDownloadPayload(bytes, doc.getOriginalFileName(), doc.getMimeType());
    }

    private EmployeeDocument authorizeDocumentAccess(Long docId) {
        EmployeeDocument doc = employeeDocumentRepository.findActiveByIdWithEmployee(docId)
                .orElseThrow(() -> new ResourceNotFoundException("EmployeeDocument", "id", docId));
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        boolean isAdminOrHr = role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
        boolean isOwner = currentEmpId != null && doc.getEmployee().getId().equals(currentEmpId);
        if (!isAdminOrHr && !isOwner) {
            throw new ForbiddenException("Only HR, Super Admin, or the document owner can access personal documents");
        }
        return doc;
    }

    private OnboardingProfile getOrCreateProfileEntity(Employee employee) {
        return onboardingProfileRepository.findByEmployeeId(employee.getId())
                .orElseGet(() -> onboardingProfileRepository.save(OnboardingProfile.builder()
                        .employee(employee)
                        .status(OnboardingStatus.NOT_STARTED)
                        .build()));
    }

    private Employee requireCurrentEmployee() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        if (empId == null) {
            throw new BadRequestException("No employee profile is linked to your account");
        }
        return employeeRepository.findByIdWithDetails(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", empId));
    }

    private String sanitizeFileName(String originalFilename) {
        String name = originalFilename != null ? originalFilename : "document.pdf";
        name = name.replace("\\", "/");
        int slashIdx = name.lastIndexOf('/');
        if (slashIdx >= 0) {
            name = name.substring(slashIdx + 1);
        }
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (name.isBlank() || name.startsWith(".")) {
            name = "document_" + System.currentTimeMillis() + ".pdf";
        }
        if (name.length() > 120) {
            int dot = name.lastIndexOf('.');
            String ext = dot > 0 ? name.substring(dot) : "";
            name = name.substring(0, Math.min(100, name.length() - ext.length())) + ext;
        }
        return name;
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private void validateFileMagicBytes(String ext, byte[] bytes) {
        boolean valid = switch (ext) {
            case "pdf" -> bytes.length >= 5
                    && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-");
            case "png" -> bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "jpg", "jpeg" -> bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "webp" -> bytes.length >= 12
                    && new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(bytes, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
            default -> false;
        };
        if (!valid) {
            throw new BadRequestException("File content does not match the declared ." + ext + " document format");
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String trimOrNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    public record DocumentDownloadPayload(byte[] bytes, String fileName, String mimeType) {
    }
}
