package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.Issue;
import tn.campusfind.campusissues.domain.IssueComment;
import tn.campusfind.campusissues.domain.IssueHistory;
import tn.campusfind.campusissues.domain.IssuePhoto;

import java.util.List;

public final class IssueMapper {

	private IssueMapper() {
	}

	public static IssueSummaryResponse toSummary(Issue issue) {
		return new IssueSummaryResponse(
				issue.getId(),
				issue.getUserId(),
				issue.getSpaceId(),
				issue.getTitle(),
				issue.getDescription(),
				issue.getType(),
				issue.getStatus(),
				issue.getCreatedAt(),
				issue.getUpdatedAt());
	}

	public static IssueDetailResponse toDetail(Issue issue) {
		return new IssueDetailResponse(
				issue.getId(),
				issue.getUserId(),
				issue.getSpaceId(),
				issue.getTitle(),
				issue.getDescription(),
				issue.getType(),
				issue.getStatus(),
				issue.getCreatedAt(),
				issue.getUpdatedAt(),
				issue.getPhotos().stream().map(IssueMapper::toPhoto).toList(),
				issue.getComments().stream().map(IssueMapper::toComment).toList(),
				issue.getHistory().stream().map(IssueMapper::toHistory).toList());
	}

	public static PhotoResponse toPhoto(IssuePhoto photo) {
		return new PhotoResponse(photo.getId(), photo.getIssueId(), photo.getImageUrl(), photo.getUploadedAt());
	}

	public static CommentResponse toComment(IssueComment comment) {
		return new CommentResponse(
				comment.getId(),
				comment.getIssueId(),
				comment.getAuthorId(),
				comment.getContent(),
				comment.getCreatedAt());
	}

	public static HistoryResponse toHistory(IssueHistory history) {
		return new HistoryResponse(
				history.getId(),
				history.getIssueId(),
				history.getOldStatus(),
				history.getNewStatus(),
				history.getChangedBy(),
				history.getNote(),
				history.getChangedAt());
	}

	public static List<HistoryResponse> toHistoryList(List<IssueHistory> history) {
		return history.stream().map(IssueMapper::toHistory).toList();
	}
}
