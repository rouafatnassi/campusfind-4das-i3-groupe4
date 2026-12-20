package com.campusfind.workshop.candidature.service;

import com.campusfind.workshop.candidature.dto.ApplicationCreateRequest;
import com.campusfind.workshop.candidature.dto.ApplicationDetailsResponse;
import com.campusfind.workshop.candidature.dto.ApplicationResponse;
import com.campusfind.workshop.candidature.dto.ApplicationUpdateRequest;
import com.campusfind.workshop.candidature.dto.CandidateDto;
import com.campusfind.workshop.candidature.dto.JobDto;
import com.campusfind.workshop.candidature.entity.CandidateApplication;
import com.campusfind.workshop.candidature.feign.CandidateClient;
import com.campusfind.workshop.candidature.feign.JobClient;
import com.campusfind.workshop.candidature.repository.ApplicationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static com.campusfind.workshop.candidature.service.ApplicationExceptions.Conflict;
import static com.campusfind.workshop.candidature.service.ApplicationExceptions.InvalidRequest;
import static com.campusfind.workshop.candidature.service.ApplicationExceptions.NotFound;

@Service
@Transactional
public class ApplicationService {
    private final ApplicationRepository applicationRepository;
    private final CandidateClient candidateClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository applicationRepository, CandidateClient candidateClient,
                              JobClient jobClient) {
        this.applicationRepository = applicationRepository;
        this.candidateClient = candidateClient;
        this.jobClient = jobClient;
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long candidateId, Long jobId) {
        List<CandidateApplication> applications;
        if (candidateId != null && jobId != null) {
            applications = applicationRepository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            applications = applicationRepository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            applications = applicationRepository.findByJobId(jobId);
        } else {
            applications = applicationRepository.findAll();
        }
        return applications.stream().map(ApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationDetailsResponse findById(long id) {
        CandidateApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> new NotFound("Application not found"));
        CandidateDto candidate = candidateClient.findById(application.getCandidateId());
        JobDto job = jobClient.findById(application.getJobId());
        return new ApplicationDetailsResponse(ApplicationResponse.from(application), candidate, job);
    }

    @Transactional(readOnly = true)
    public CandidateDto getCandidateById(long id) {
        return candidateClient.findById(id);
    }

    public ApplicationResponse create(ApplicationCreateRequest request) {
        LocalDate applicationDate = request.applicationDate() == null ? LocalDate.now() : request.applicationDate();
        validateDate(applicationDate);
        candidateClient.findById(request.candidateId());
        JobDto job = jobClient.findById(request.jobId());
        if (!job.available()) {
            throw new Conflict("The job is not available");
        }
        if (applicationRepository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new Conflict("The candidate has already applied to this job");
        }
        try {
            CandidateApplication saved = applicationRepository.save(new CandidateApplication(
                    request.candidateId(), request.jobId(), request.motivation().trim(), applicationDate));
            return ApplicationResponse.from(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new Conflict("The candidate has already applied to this job");
        }
    }

    public ApplicationResponse update(long id, ApplicationUpdateRequest request) {
        if (request.motivation() == null && request.applicationDate() == null) {
            throw new InvalidRequest("At least one field must be provided");
        }
        if (request.motivation() != null && request.motivation().isBlank()) {
            throw new InvalidRequest("Motivation must not be blank");
        }
        if (request.applicationDate() != null) {
            validateDate(request.applicationDate());
        }
        CandidateApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> new NotFound("Application not found"));
        application.update(request.motivation() == null ? null : request.motivation().trim(),
                request.applicationDate());
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    public void delete(long id) {
        if (!applicationRepository.existsById(id)) {
            throw new NotFound("Application not found");
        }
        applicationRepository.deleteById(id);
    }

    private void validateDate(LocalDate date) {
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidRequest("Application date cannot be in the future");
        }
    }
}
