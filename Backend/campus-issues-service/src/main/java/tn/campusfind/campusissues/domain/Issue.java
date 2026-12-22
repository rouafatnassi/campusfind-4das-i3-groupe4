package tn.campusfind.campusissues.domain;

import tn.campusfind.campusissues.exception.ApiException;
import jakarta.persistence.*;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "issues", indexes = {
		@Index(name = "idx_issues_user_id", columnList = "user_id"),
		@Index(name = "idx_issues_space_id", columnList = "space_id"),
		@Index(name = "idx_issues_status", columnList = "status"),
		@Index(name = "idx_issues_type", columnList = "type")
})
public class Issue {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "space_id")
	private Long spaceId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private IssueType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private IssueStatus status = IssueStatus.SUBMITTED;

	@OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id ASC")
	private List<IssuePhoto> photos = new ArrayList<>();

	@OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("createdAt ASC")
	private List<IssueComment> comments = new ArrayList<>();

	@OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("changedAt ASC")
	private List<IssueHistory> history = new ArrayList<>();

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected Issue() {
	}

	public static Issue createIssue(Long userId, Long spaceId, String title, String description, IssueType type) {
		if (userId == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "User ID is required");
		}
		if (title == null || title.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Title is required");
		}
		if (description == null || description.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Description is required");
		}
		if (type == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Issue type is required");
		}
		Issue issue = new Issue();
		issue.userId = userId;
		issue.spaceId = spaceId;
		issue.title = title.trim();
		issue.description = description.trim();
		issue.type = type;
		issue.status = IssueStatus.SUBMITTED;
		return issue;
	}

	@PrePersist
	protected void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
		if (this.status == null) {
			this.status = IssueStatus.SUBMITTED;
		}
	}

	@PreUpdate
	protected void onUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public void updateIssue(String title, String description, IssueType type, Long spaceId) {
		ensureSubmitted("update");
		if (title != null) {
			if (title.isBlank()) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "Title cannot be blank");
			}
			this.title = title.trim();
		}
		if (description != null) {
			if (description.isBlank()) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "Description cannot be blank");
			}
			this.description = description.trim();
		}
		if (type != null) {
			this.type = type;
		}
		if (spaceId != null) {
			this.spaceId = spaceId;
		}
	}

	public void ensureSubmitted(String action) {
		if (this.status != IssueStatus.SUBMITTED) {
			throw new ApiException(HttpStatus.CONFLICT,
					"Cannot " + action + " an issue whose status is " + this.status);
		}
	}

	public IssuePhoto addPhoto(String imageUrl) {
		ensureSubmitted("add photos to");
		if (imageUrl == null || imageUrl.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Image URL is required");
		}
		IssuePhoto photo = IssuePhoto.create(this, imageUrl.trim());
		this.photos.add(photo);
		return photo;
	}

	public void removePhoto(IssuePhoto photo) {
		ensureSubmitted("delete photos from");
		this.photos.remove(photo);
	}

	public IssueComment addComment(Long authorId, String content) {
		if (authorId == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Author ID is required");
		}
		if (content == null || content.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Comment content is required");
		}
		IssueComment comment = IssueComment.create(this, authorId, content.trim());
		this.comments.add(comment);
		return comment;
	}

	public IssueHistory changeStatus(IssueStatus newStatus, Long changedBy, String note) {
		if (newStatus == null || newStatus == IssueStatus.SUBMITTED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Target status must be IN_PROGRESS, RESOLVED, or REJECTED");
		}
		if (note == null || note.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "A note is required when changing issue status");
		}
		if (this.status == newStatus) {
			throw new ApiException(HttpStatus.CONFLICT, "Issue is already in status " + newStatus);
		}
		if (this.status == IssueStatus.RESOLVED || this.status == IssueStatus.REJECTED) {
			throw new ApiException(HttpStatus.CONFLICT, "Cannot change status of a finalized issue (" + this.status + ")");
		}
		IssueStatus previous = this.status;
		this.status = newStatus;
		String cleanNote = note.trim();
		IssueHistory entry = IssueHistory.recordChange(this, previous, newStatus, changedBy, cleanNote);
		this.history.add(entry);
		return entry;
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
	}

	public Long getSpaceId() {
		return spaceId;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public IssueType getType() {
		return type;
	}

	public IssueStatus getStatus() {
		return status;
	}

	public List<IssuePhoto> getPhotos() {
		return photos;
	}

	public List<IssueComment> getComments() {
		return comments;
	}

	public List<IssueHistory> getHistory() {
		return history;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}
}
