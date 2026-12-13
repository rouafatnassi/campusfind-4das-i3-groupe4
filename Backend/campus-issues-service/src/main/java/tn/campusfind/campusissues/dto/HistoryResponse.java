package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.IssueStatus;

import java.time.LocalDateTime;

public record HistoryResponse(
		Long id,
		Long issueId,
		IssueStatus oldStatus,
		IssueStatus newStatus,
		Long changedBy,
		String note,
		LocalDateTime changedAt
) {
}
