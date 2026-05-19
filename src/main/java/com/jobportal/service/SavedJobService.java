package com.jobportal.service;

import com.jobportal.dto.JobResponse;
import com.jobportal.entity.Job;
import com.jobportal.entity.SavedJob;
import com.jobportal.entity.User;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.SavedJobRepository;
import com.jobportal.repository.UserRepository;
import com.jobportal.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SavedJobService {

    @Autowired
    private SavedJobRepository savedJobRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        UserDetailsImpl userDetails = (UserDetailsImpl) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private JobResponse convertJobToResponse(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getLocation(),
                job.getSalary(),
                job.getRecruiter().getId(),
                job.getRecruiter().getName(),
                job.getRecruiter().getEmail(),
                job.getCreatedAt()
        );
    }

    public String saveJob(Long jobId) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != User.Role.CANDIDATE) {
            throw new RuntimeException("Only candidates can save jobs");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (savedJobRepository.existsByCandidateAndJob(currentUser, job)) {
            throw new RuntimeException("Job already saved");
        }

        SavedJob savedJob = new SavedJob(currentUser, job);
        savedJobRepository.save(savedJob);

        return "Job saved successfully";
    }

    public String unsaveJob(Long jobId) {
        User currentUser = getCurrentUser();

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        savedJobRepository.deleteByCandidateAndJob(currentUser, job);

        return "Job removed from saved list";
    }

    public List<JobResponse> getSavedJobs() {
        User currentUser = getCurrentUser();

        return savedJobRepository.findByCandidate(currentUser).stream()
                .map(savedJob -> convertJobToResponse(savedJob.getJob()))
                .collect(Collectors.toList());
    }
}