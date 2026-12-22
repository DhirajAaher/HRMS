package com.blissapex.hrsp.recruitment;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.designation.Designation;
import com.blissapex.hrsp.designation.DesignationRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecruitmentService {

    private final JobOpeningRepository jobOpeningRepository;
    private final CandidateRepository candidateRepository;
    private final ApplicationRepository applicationRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AuditLogService auditLogService;

    // --- Job Openings ---

    @Transactional(readOnly = true)
    public List<JobOpeningDto> searchJobs(JobStatus status, Long departmentId, String q) {
        return jobOpeningRepository.search(status, departmentId, q).stream()
                .map(j -> JobOpeningDto.from(j, applicationRepository.countByJobOpeningId(j.getId())))
                .toList();
    }

    @Transactional
    public JobOpeningDto createJob(JobOpeningDto.Request request) {
        String code = request.getJobCode().trim().toUpperCase();
        if (jobOpeningRepository.existsByJobCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Job code already exists: " + code);
        }
        Department dept = request.getDepartmentId() != null
                ? departmentRepository.findById(request.getDepartmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()))
                : null;
        Designation desig = request.getDesignationId() != null
                ? designationRepository.findById(request.getDesignationId())
                        .orElseThrow(() -> new ResourceNotFoundException("Designation", "id", request.getDesignationId()))
                : null;

        JobOpening saved = jobOpeningRepository.save(JobOpening.builder()
                .jobCode(code)
                .title(request.getTitle().trim())
                .department(dept)
                .designation(desig)
                .employmentType(request.getEmploymentType())
                .location(request.getLocation())
                .experienceRange(request.getExperienceRange())
                .salaryRange(request.getSalaryRange())
                .openingsCount(request.getOpeningsCount())
                .description(request.getDescription())
                .requirements(request.getRequirements())
                .status(request.getStatus() != null ? request.getStatus() : JobStatus.OPEN)
                .postedBy(SecurityUtils.getCurrentUser().getFullName())
                .closingDate(request.getClosingDate())
                .build());

        auditLogService.log("CREATE_JOB_OPENING", "JobOpening", saved.getId(),
                "Created job opening " + saved.getJobCode() + " - " + saved.getTitle());
        return JobOpeningDto.from(saved, 0L);
    }

    @Transactional
    public JobOpeningDto updateJob(Long id, JobOpeningDto.Request request) {
        JobOpening job = jobOpeningRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobOpening", "id", id));
        String code = request.getJobCode().trim().toUpperCase();
        if (!job.getJobCode().equalsIgnoreCase(code) && jobOpeningRepository.existsByJobCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Job code already exists: " + code);
        }

        job.setJobCode(code);
        job.setTitle(request.getTitle().trim());
        job.setDepartment(request.getDepartmentId() != null
                ? departmentRepository.findById(request.getDepartmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()))
                : null);
        job.setDesignation(request.getDesignationId() != null
                ? designationRepository.findById(request.getDesignationId())
                        .orElseThrow(() -> new ResourceNotFoundException("Designation", "id", request.getDesignationId()))
                : null);
        job.setEmploymentType(request.getEmploymentType());
        job.setLocation(request.getLocation());
        job.setExperienceRange(request.getExperienceRange());
        job.setSalaryRange(request.getSalaryRange());
        job.setOpeningsCount(request.getOpeningsCount());
        job.setDescription(request.getDescription());
        job.setRequirements(request.getRequirements());
        if (request.getStatus() != null) {
            job.setStatus(request.getStatus());
        }
        job.setClosingDate(request.getClosingDate());

        JobOpening saved = jobOpeningRepository.save(job);
        auditLogService.log("UPDATE_JOB_OPENING", "JobOpening", saved.getId(),
                "Updated job opening " + saved.getJobCode());
        return JobOpeningDto.from(saved, applicationRepository.countByJobOpeningId(saved.getId()));
    }

    // --- Candidates ---

    @Transactional(readOnly = true)
    public List<CandidateDto> searchCandidates(String q) {
        return candidateRepository.search(q).stream()
                .map(CandidateDto::from)
                .toList();
    }

    @Transactional
    public CandidateDto createCandidate(CandidateDto.Request request) {
        String email = request.getEmail().trim().toLowerCase();
        if (candidateRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Candidate email already exists: " + email);
        }

        Candidate saved = candidateRepository.save(Candidate.builder()
                .fullName(request.getFullName().trim())
                .email(email)
                .phone(request.getPhone())
                .currentCompany(request.getCurrentCompany())
                .totalExperienceYears(request.getTotalExperienceYears())
                .skills(request.getSkills())
                .resumeUrl(request.getResumeUrl())
                .linkedinUrl(request.getLinkedinUrl())
                .source(request.getSource())
                .notes(request.getNotes())
                .build());

        auditLogService.log("CREATE_CANDIDATE", "Candidate", saved.getId(),
                "Registered candidate " + saved.getFullName() + " (" + saved.getEmail() + ")");
        return CandidateDto.from(saved);
    }

    @Transactional
    public CandidateDto updateCandidate(Long id, CandidateDto.Request request) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", id));
        String email = request.getEmail().trim().toLowerCase();
        candidateRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Candidate email already exists: " + email);
            }
        });

        candidate.setFullName(request.getFullName().trim());
        candidate.setEmail(email);
        candidate.setPhone(request.getPhone());
        candidate.setCurrentCompany(request.getCurrentCompany());
        candidate.setTotalExperienceYears(request.getTotalExperienceYears());
        candidate.setSkills(request.getSkills());
        candidate.setResumeUrl(request.getResumeUrl());
        candidate.setLinkedinUrl(request.getLinkedinUrl());
        candidate.setSource(request.getSource());
        candidate.setNotes(request.getNotes());

        Candidate saved = candidateRepository.save(candidate);
        auditLogService.log("UPDATE_CANDIDATE", "Candidate", saved.getId(), "Updated candidate " + saved.getFullName());
        return CandidateDto.from(saved);
    }

    // --- Applications ---

    @Transactional(readOnly = true)
    public List<ApplicationDto> searchApplications(Long jobOpeningId, ApplicationStatus status, String q) {
        return applicationRepository.search(jobOpeningId, status, q).stream()
                .map(ApplicationDto::from)
                .toList();
    }

    @Transactional
    public ApplicationDto createApplication(ApplicationDto.CreateRequest request) {
        JobOpening job = jobOpeningRepository.findById(request.getJobOpeningId())
                .orElseThrow(() -> new ResourceNotFoundException("JobOpening", "id", request.getJobOpeningId()));
        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("Cannot apply to a job opening that is " + job.getStatus());
        }
        Candidate candidate = candidateRepository.findById(request.getCandidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", request.getCandidateId()));

        if (applicationRepository.existsByJobOpeningIdAndCandidateId(job.getId(), candidate.getId())) {
            throw new DuplicateResourceException("Candidate has already applied to this job opening");
        }

        Application saved = applicationRepository.save(Application.builder()
                .jobOpening(job)
                .candidate(candidate)
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
                .interviewDate(request.getInterviewDate())
                .interviewerNotes(request.getInterviewerNotes())
                .updatedBy(SecurityUtils.getCurrentUser().getFullName())
                .build());

        auditLogService.log("CREATE_APPLICATION", "Application", saved.getId(),
                "Application #" + saved.getId() + ": " + candidate.getFullName() + " -> " + job.getTitle());
        return ApplicationDto.from(saved);
    }

    @Transactional
    public ApplicationDto updateApplicationStatus(Long id, ApplicationDto.UpdateStatusRequest request) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));

        app.setStatus(request.getStatus());
        if (request.getInterviewDate() != null) {
            app.setInterviewDate(request.getInterviewDate());
        }
        if (request.getInterviewerNotes() != null) {
            app.setInterviewerNotes(request.getInterviewerNotes());
        }
        if (request.getRating() != null) {
            app.setRating(request.getRating());
        }
        app.setUpdatedBy(SecurityUtils.getCurrentUser().getFullName());

        Application saved = applicationRepository.save(app);
        auditLogService.log("UPDATE_APPLICATION_STATUS", "Application", saved.getId(),
                "Application #" + saved.getId() + " moved to " + saved.getStatus());
        return ApplicationDto.from(saved);
    }
}
