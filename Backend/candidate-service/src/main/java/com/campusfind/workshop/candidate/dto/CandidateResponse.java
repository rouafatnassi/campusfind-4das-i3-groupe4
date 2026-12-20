package com.campusfind.workshop.candidate.dto;

import com.campusfind.workshop.candidate.entity.Candidate;

public record CandidateResponse(
        Long id,
        String firstname,
        String lastname,
        String email,
        AddressResponse address
) {
    public static CandidateResponse from(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getFirstname(),
                candidate.getLastname(),
                candidate.getEmail(),
                new AddressResponse(candidate.getId(), candidate.getAddress().getStreet(),
                        candidate.getAddress().getHouseNumber(), candidate.getAddress().getZipCode(),
                        candidate.getId())
        );
    }

    public record AddressResponse(Long id, String street, String houseNumber, String zipCode, Long candidateId) {
    }
}
