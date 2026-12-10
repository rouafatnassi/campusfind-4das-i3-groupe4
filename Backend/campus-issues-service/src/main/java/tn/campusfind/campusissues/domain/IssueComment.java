package tn.campusfind.campusissues.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "issue_comments", indexes = {
		@Index(name = "idx_issue_comments_issue_id", columnList = "issue_id")
})
public class IssueComment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id", nullable = false)
	private Issue issue;

	@Column(name = "author_id", nullable = false)
	private Long authorId;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	protected IssueComment() {
	}

	static IssueComment create(Issue issue, Long authorId, String content) {
		IssueComment comment = new IssueComment();
		comment.issue = issue;
		comment.authorId = authorId;
		comment.content = content;
		comment.createdAt = LocalDateTime.now();
		return comment;
	}

	@PrePersist
	protected void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	public Long getIssueId() {
		return issue != null ? issue.getId() : null;
	}

	public Issue getIssue() {
		return issue;
	}

	public Long getAuthorId() {
		return authorId;
	}

	public String getContent() {
		return content;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
