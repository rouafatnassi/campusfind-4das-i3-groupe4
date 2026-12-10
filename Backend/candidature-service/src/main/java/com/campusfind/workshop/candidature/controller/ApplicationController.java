package com.campusfind.workshop.candidature.controller;

import com.campusfind.workshop.candidature.dto.ApplicationCreateRequest;
import com.campusfind.workshop.candidature.dto.ApplicationDetailsResponse;
import com.campusfind.workshop.candidature.dto.ApplicationResponse;
import com.campusfind.workshop.candidature.dto.ApplicationUpdateRequest;
import com.campusfind.workshop.candidature.dto.CandidateDto;
import com.campusfind.workshop.candidature.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/mic3/candidature")
public class ApplicationController {
    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/candidat/{id}")
    public CandidateDto findCandidateById(@PathVariable long id) {
        return applicationService.getCandidateById(id);
    }

    @GetMapping("/applications")
    public List<ApplicationResponse> findAll(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Long jobId) {
        return applicationService.findAll(candidateId, jobId);
    }

    @GetMapping("/applications/{id}")
    public ApplicationDetailsResponse findById(@PathVariable long id) {
        return applicationService.findById(id);
    }

    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationCreateRequest request) {
        ApplicationResponse created = applicationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/applications/{id}")
    public ApplicationResponse update(@PathVariable long id, @RequestBody ApplicationUpdateRequest request) {
        return applicationService.update(id, request);
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        applicationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
