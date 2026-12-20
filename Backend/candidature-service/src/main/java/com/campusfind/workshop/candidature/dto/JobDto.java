package com.campusfind.workshop.candidature.dto;

import java.time.LocalDate;

public record JobDto(Long id, String name, String description, boolean available, LocalDate date) {
}
