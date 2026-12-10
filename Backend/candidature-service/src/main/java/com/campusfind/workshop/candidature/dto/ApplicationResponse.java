package com.campusfind.workshop.candidature.dto;

import com.campusfind.workshop.candidature.entity.CandidateApplication;

import java.time.LocalDate;

public record ApplicationResponse(
        Long id,
        Long candidateId,
        Long jobId,
        String motivation,
        LocalDate applicationDate
) {
    public static ApplicationResponse from(CandidateApplication application) {
        return new ApplicationResponse(application.getId(), application.getCandidateId(), application.getJobId(),
                application.getMotivation(), application.getApplicationDate());
    }
}
