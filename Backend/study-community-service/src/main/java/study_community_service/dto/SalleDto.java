package study_community_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** DTO distant : salle d'etude de MS2, GET /api/study-spaces/{id}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SalleDto(Long id, String name, Integer capacity, String status,
                       String openingTime, String closingTime) {
}
