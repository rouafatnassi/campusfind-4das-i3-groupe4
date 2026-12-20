package com.campusfind.workshop.candidature.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "applications", uniqueConstraints = @UniqueConstraint(
        name = "uk_application_candidate_job", columnNames = {"candidate_id", "job_id"}))
public class CandidateApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;
    @Column(name = "job_id", nullable = false)
    private Long jobId;
    @Column(nullable = false)
    private String motivation;
    @Column(nullable = false)
    private LocalDate applicationDate;

    protected CandidateApplication() {
    }

    public CandidateApplication(Long candidateId, Long jobId, String motivation, LocalDate applicationDate) {
        this.candidateId = candidateId;
        this.jobId = jobId;
        this.motivation = motivation;
        this.applicationDate = applicationDate;
    }

    public Long getId() {
        return id;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public Long getJobId() {
        return jobId;
    }

    public String getMotivation() {
        return motivation;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public void update(String motivation, LocalDate applicationDate) {
        if (motivation != null) {
            this.motivation = motivation;
        }
        if (applicationDate != null) {
            this.applicationDate = applicationDate;
        }
    }
}
