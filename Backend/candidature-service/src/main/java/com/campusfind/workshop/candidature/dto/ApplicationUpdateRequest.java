package com.campusfind.workshop.candidature.dto;

import java.time.LocalDate;

public record ApplicationUpdateRequest(String motivation, LocalDate applicationDate) {
}
