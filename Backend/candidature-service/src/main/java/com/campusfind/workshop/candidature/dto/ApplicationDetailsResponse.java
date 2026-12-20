package com.campusfind.workshop.candidature.dto;

public record ApplicationDetailsResponse(
        ApplicationResponse application,
        CandidateDto candidate,
        JobDto job
) {
}
