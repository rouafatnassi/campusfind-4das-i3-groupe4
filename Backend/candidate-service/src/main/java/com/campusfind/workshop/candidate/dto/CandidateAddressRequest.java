package com.campusfind.workshop.candidate.dto;

import jakarta.validation.constraints.NotBlank;

public record CandidateAddressRequest(
        @NotBlank String street,
        @NotBlank String houseNumber,
        @NotBlank String zipCode
) {
}
