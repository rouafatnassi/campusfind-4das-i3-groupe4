package tn.campusfind.campusissues.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "issue_history", indexes = {
		@Index(name = "idx_issue_history_issue_id", columnList = "issue_id")
})
public class IssueHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id", nullable = false)
	private Issue issue;

	@Enumerated(EnumType.STRING)
	@Column(name = "old_status", length = 30)
	private IssueStatus oldStatus;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_status", nullable = false, length = 30)
	private IssueStatus newStatus;

	@Column(name = "changed_by", nullable = false)
	private Long changedBy;

	@Column(length = 1000)
	private String note;

	@Column(name = "changed_at", nullable = false, updatable = false)
	private LocalDateTime changedAt;

	protected IssueHistory() {
	}

	static IssueHistory recordChange(Issue issue, IssueStatus oldStatus, IssueStatus newStatus, Long changedBy, String note) {
		IssueHistory entry = new IssueHistory();
		entry.issue = issue;
		entry.oldStatus = oldStatus;
		entry.newStatus = newStatus;
		entry.changedBy = changedBy;
		entry.note = note;
		entry.changedAt = LocalDateTime.now();
		return entry;
	}

	@PrePersist
	protected void onCreate() {
		if (this.changedAt == null) {
			this.changedAt = LocalDateTime.now();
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

	public IssueStatus getOldStatus() {
		return oldStatus;
	}

	public IssueStatus getNewStatus() {
		return newStatus;
	}

	public Long getChangedBy() {
		return changedBy;
	}

	public String getNote() {
		return note;
	}

	public LocalDateTime getChangedAt() {
		return changedAt;
	}
}
