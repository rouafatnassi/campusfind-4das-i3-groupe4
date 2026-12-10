package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.IssueStatus;
import tn.campusfind.campusissues.domain.IssueType;

import java.time.LocalDateTime;
import java.util.List;

public record IssueDetailResponse(
		Long id,
		Long userId,
		Long spaceId,
		String title,
		String description,
		IssueType type,
		IssueStatus status,
		LocalDateTime createdAt,
		LocalDateTime updatedAt,
		List<PhotoResponse> photos,
		List<CommentResponse> comments,
		List<HistoryResponse> history
) {
}
