package com.campusfind.workshop.candidature.dto;

public record CandidateDto(Long id, String firstname, String lastname, String email, AddressDto address) {
    public record AddressDto(Long id, String street, String houseNumber, String zipCode, Long candidateId) {
    }
}
