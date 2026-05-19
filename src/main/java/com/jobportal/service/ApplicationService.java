package com.jobportal.service;

import com.jobportal.dto.ApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import com.jobportal.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorageService fileStorageService;

    private User getCurrentUser() {
        UserDetailsImpl userDetails = (UserDetailsImpl) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private ApplicationResponse convertToResponse(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getCandidate().getId(),
                application.getCandidate().getName(),
                application.getCandidate().getEmail(),
                application.getJob().getId(),
                application.getJob().getTitle(),
                application.getResumeUrl(),
                application.getStatus(),
                application.getAppliedAt()
        );
    }

    public ApplicationResponse applyToJob(Long jobId, MultipartFile resume) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != User.Role.CANDIDATE) {
            throw new RuntimeException("Only candidates can apply for jobs");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        // Check if already applied
        if (applicationRepository.existsByCandidateAndJob(currentUser, job)) {
            throw new RuntimeException("You have already applied for this job");
        }

        // Store resume file
        String resumeFileName = fileStorageService.storeFile(resume);

        // Create application
        Application application = new Application(currentUser, job, resumeFileName);
        Application savedApplication = applicationRepository.save(application);

        return convertToResponse(savedApplication);
    }

    public List<ApplicationResponse> getMyApplications() {
        User currentUser = getCurrentUser();
        return applicationRepository.findByCandidate(currentUser).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<ApplicationResponse> getApplicationsForJob(Long jobId) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != User.Role.RECRUITER) {
            throw new RuntimeException("Only recruiters can view applications");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        // Check if current user is the recruiter who posted this job
        if (!job.getRecruiter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You can only view applications for your own jobs");
        }

        return applicationRepository.findByJob(job).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public ApplicationResponse updateApplicationStatus(Long applicationId, String status) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != User.Role.RECRUITER) {
            throw new RuntimeException("Only recruiters can update application status");
        }

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found"));

        // Check if current user is the recruiter who posted the job
        if (!application.getJob().getRecruiter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You can only update applications for your own jobs");
        }

        try {
            Application.ApplicationStatus newStatus = Application.ApplicationStatus.valueOf(status.toUpperCase());
            application.setStatus(newStatus);
            Application updatedApplication = applicationRepository.save(application);
            return convertToResponse(updatedApplication);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid status value");
        }
    }
}