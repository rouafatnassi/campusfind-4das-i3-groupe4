package tn.campusfind.campusissues.dto;

import java.time.LocalDateTime;

public record PhotoResponse(Long id, Long issueId, String imageUrl, LocalDateTime uploadedAt) {
}
