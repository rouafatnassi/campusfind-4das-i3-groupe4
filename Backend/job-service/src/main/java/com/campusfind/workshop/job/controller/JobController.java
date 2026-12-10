package com.campusfind.workshop.job.controller;

import com.campusfind.workshop.job.dto.JobCreateRequest;
import com.campusfind.workshop.job.dto.JobResponse;
import com.campusfind.workshop.job.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public List<JobResponse> findAll() {
        return jobService.findAll();
    }

    @GetMapping("/{id}")
    public JobResponse findById(@PathVariable long id) {
        return jobService.findById(id);
    }

    @PostMapping
    public ResponseEntity<JobResponse> create(@Valid @RequestBody JobCreateRequest request) {
        JobResponse created = jobService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}/availability")
    public JobResponse setAvailability(@PathVariable long id, @RequestParam boolean available) {
        return jobService.setAvailability(id, available);
    }
}
