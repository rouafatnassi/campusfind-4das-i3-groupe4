package com.campusfind.workshop.job.service;

import com.campusfind.workshop.job.dto.JobCreateRequest;
import com.campusfind.workshop.job.dto.JobResponse;
import com.campusfind.workshop.job.entity.Job;
import com.campusfind.workshop.job.messaging.JobCreatedPublisher;
import com.campusfind.workshop.job.repository.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class JobService {
    private final JobRepository jobRepository;
    private final JobCreatedPublisher publisher;

    public JobService(JobRepository jobRepository, JobCreatedPublisher publisher) {
        this.jobRepository = jobRepository;
        this.publisher = publisher;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> findAll() {
        return jobRepository.findAll().stream().map(JobResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse findById(long id) {
        return jobRepository.findById(id).map(JobResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
    }

    public JobResponse create(JobCreateRequest request) {
        Job job = jobRepository.save(new Job(request.name(), request.description(),
                request.available() == null || request.available(),
                request.date() == null ? LocalDate.now() : request.date()));
        publisher.publish(job);
        return JobResponse.from(job);
    }

    public JobResponse setAvailability(long id, boolean available) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        job.setAvailable(available);
        return JobResponse.from(jobRepository.save(job));
    }
}
