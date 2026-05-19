package com.jobportal.service;

import com.jobportal.dto.JobRequest;
import com.jobportal.dto.JobResponse;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import com.jobportal.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class JobService {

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

    private JobResponse convertToResponse(Job job) {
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

    public JobResponse createJob(JobRequest jobRequest) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != User.Role.RECRUITER) {
            throw new RuntimeException("Only recruiters can create jobs");
        }

        Job job = new Job();
        job.setTitle(jobRequest.getTitle());
        job.setDescription(jobRequest.getDescription());
        job.setLocation(jobRequest.getLocation());
        job.setSalary(jobRequest.getSalary());
        job.setRecruiter(currentUser);

        Job savedJob = jobRepository.save(job);
        return convertToResponse(savedJob);
    }

    public JobResponse updateJob(Long jobId, JobRequest jobRequest) {
        User currentUser = getCurrentUser();

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        // Check if current user is the recruiter who posted this job
        if (!job.getRecruiter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You can only update your own jobs");
        }

        job.setTitle(jobRequest.getTitle());
        job.setDescription(jobRequest.getDescription());
        job.setLocation(jobRequest.getLocation());
        job.setSalary(jobRequest.getSalary());

        Job updatedJob = jobRepository.save(job);
        return convertToResponse(updatedJob);
    }

    public void deleteJob(Long jobId) {
        User currentUser = getCurrentUser();

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (!job.getRecruiter().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You can only delete your own jobs");
        }

        jobRepository.delete(job);
    }

    public List<JobResponse> getAllJobs() {
        return jobRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<JobResponse> getMyJobs() {
        User currentUser = getCurrentUser();
        return jobRepository.findByRecruiter(currentUser).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<JobResponse> searchJobs(String keyword) {
        return jobRepository.searchJobs(keyword).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public JobResponse getJobById(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));
        return convertToResponse(job);
    }
}