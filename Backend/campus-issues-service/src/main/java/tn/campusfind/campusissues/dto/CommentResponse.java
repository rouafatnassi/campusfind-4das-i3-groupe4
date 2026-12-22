package tn.campusfind.campusissues.dto;

import java.time.LocalDateTime;

public record CommentResponse(Long id, Long issueId, Long authorId, String content, LocalDateTime createdAt) {
}
