package tn.campusfind.campusissues.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "issue_photos")
public class IssuePhoto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_id", nullable = false)
	private Issue issue;

	@Column(name = "image_url", nullable = false, length = 1000)
	private String imageUrl;

	@Column(name = "uploaded_at", nullable = false, updatable = false)
	private LocalDateTime uploadedAt;

	protected IssuePhoto() {
	}

	static IssuePhoto create(Issue issue, String imageUrl) {
		IssuePhoto photo = new IssuePhoto();
		photo.issue = issue;
		photo.imageUrl = imageUrl;
		photo.uploadedAt = LocalDateTime.now();
		return photo;
	}

	@PrePersist
	protected void onCreate() {
		if (this.uploadedAt == null) {
			this.uploadedAt = LocalDateTime.now();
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

	public String getImageUrl() {
		return imageUrl;
	}

	public LocalDateTime getUploadedAt() {
		return uploadedAt;
	}
}
