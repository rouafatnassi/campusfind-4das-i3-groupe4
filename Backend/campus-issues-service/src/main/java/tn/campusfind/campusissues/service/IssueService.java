package tn.campusfind.campusissues.service;

import tn.campusfind.campusissues.config.SecurityProperties;
import tn.campusfind.campusissues.domain.Issue;
import tn.campusfind.campusissues.domain.IssueComment;
import tn.campusfind.campusissues.domain.IssueHistory;
import tn.campusfind.campusissues.domain.IssuePhoto;
import tn.campusfind.campusissues.domain.IssueStatus;
import tn.campusfind.campusissues.domain.IssueType;
import tn.campusfind.campusissues.dto.AddCommentRequest;
import tn.campusfind.campusissues.dto.AddPhotoUrlRequest;
import tn.campusfind.campusissues.dto.ChangeStatusRequest;
import tn.campusfind.campusissues.dto.CommentResponse;
import tn.campusfind.campusissues.dto.CreateIssueRequest;
import tn.campusfind.campusissues.dto.CurrentUserResponse;
import tn.campusfind.campusissues.dto.HistoryResponse;
import tn.campusfind.campusissues.dto.IssueDetailResponse;
import tn.campusfind.campusissues.dto.IssueMapper;
import tn.campusfind.campusissues.dto.IssueSummaryResponse;
import tn.campusfind.campusissues.dto.PhotoResponse;
import tn.campusfind.campusissues.dto.UpdateIssueRequest;
import tn.campusfind.campusissues.exception.ApiException;
import tn.campusfind.campusissues.messaging.IssueCommentAddedEvent;
import tn.campusfind.campusissues.messaging.IssueEventPublisher;
import tn.campusfind.campusissues.messaging.IssueStatusChangedEvent;
import tn.campusfind.campusissues.repository.IssueCommentRepository;
import tn.campusfind.campusissues.repository.IssueHistoryRepository;
import tn.campusfind.campusissues.repository.IssuePhotoRepository;
import tn.campusfind.campusissues.repository.IssueRepository;
import tn.campusfind.campusissues.repository.IssueSearch;
import tn.campusfind.campusissues.security.SecurityUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class IssueService {

	private final IssueRepository issueRepository;
	private final IssuePhotoRepository photoRepository;
	private final IssueCommentRepository commentRepository;
	private final IssueHistoryRepository historyRepository;
	private final PhotoStorage photoStorage;
	private final ApplicationEventPublisher eventPublisher;
	private final SecurityProperties securityProperties;

	public IssueService(IssueRepository issueRepository,
			IssuePhotoRepository photoRepository,
			IssueCommentRepository commentRepository,
			IssueHistoryRepository historyRepository,
			PhotoStorage photoStorage,
			ApplicationEventPublisher eventPublisher,
			SecurityProperties securityProperties) {
		this.issueRepository = issueRepository;
		this.photoRepository = photoRepository;
		this.commentRepository = commentRepository;
		this.historyRepository = historyRepository;
		this.photoStorage = photoStorage;
		this.eventPublisher = eventPublisher;
		this.securityProperties = securityProperties;
	}

	@Transactional(readOnly = true)
	public CurrentUserResponse getCurrentUser() {
		Long userId = SecurityUtils.requireUserId();
		boolean admin = SecurityUtils.isAdmin();
		return new CurrentUserResponse(userId, admin ? "ADMIN" : "STUDENT", admin, securityProperties.demoMode());
	}

	@Transactional
	public IssueDetailResponse createIssue(CreateIssueRequest request) {
		Long userId = SecurityUtils.requireUserId();
		Issue issue = Issue.createIssue(userId, request.spaceId(), request.title(), request.description(), request.type());
		if (request.photos() != null) {
			for (String url : request.photos()) {
				issue.addPhoto(url);
			}
		}
		Issue saved = issueRepository.save(issue);
		return IssueMapper.toDetail(saved);
	}

	@Transactional(readOnly = true)
	public Page<IssueSummaryResponse> listIssues(IssueStatus status, IssueType type, Long spaceId, String q, Pageable pageable) {
		Long userIdFilter = SecurityUtils.isAdmin() ? null : SecurityUtils.requireUserId();
		return issueRepository.findAll(IssueSearch.of(userIdFilter, status, type, spaceId, q), pageable)
				.map(IssueMapper::toSummary);
	}

	@Transactional(readOnly = true)
	public IssueDetailResponse getIssue(Long id) {
		return IssueMapper.toDetail(findAccessibleIssue(id));
	}

	@Transactional
	public IssueDetailResponse updateIssue(Long id, UpdateIssueRequest request) {
		Issue issue = findOwnedIssue(id);
		issue.updateIssue(request.title(), request.description(), request.type(), request.spaceId());
		return IssueMapper.toDetail(issueRepository.save(issue));
	}

	@Transactional
	public void deleteIssue(Long id) {
		Issue issue = findOwnedIssue(id);
		issue.ensureSubmitted("delete");
		List<String> photoUrls = issue.getPhotos().stream().map(IssuePhoto::getImageUrl).toList();
		issueRepository.delete(issue);
		photoUrls.forEach(photoStorage::deleteIfLocal);
	}

	@Transactional
	public IssueDetailResponse changeStatus(Long id, ChangeStatusRequest request) {
		if (!SecurityUtils.isAdmin()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Only administrators can change issue status");
		}
		Long adminId = SecurityUtils.requireUserId();
		Issue issue = findIssueOrThrow(id);
		IssueHistory history = issue.changeStatus(request.status(), adminId, request.note());
		Issue saved = issueRepository.save(issue);

		if (!adminId.equals(saved.getUserId())) {
			eventPublisher.publishEvent(new IssueStatusChangedEvent(
					UUID.randomUUID().toString(),
					Instant.now().toString(),
					IssueEventPublisher.STATUS_CHANGED_EVENT,
					saved.getId(),
					saved.getUserId(),
					saved.getSpaceId(),
					saved.getTitle(),
					history.getOldStatus().name(),
					history.getNewStatus().name(),
					adminId,
					history.getNote()
			));
		}
		return IssueMapper.toDetail(saved);
	}

	@Transactional
	public PhotoResponse uploadPhoto(Long id, MultipartFile file) {
		Issue issue = findOwnedIssue(id);
		issue.ensureSubmitted("add photos to");
		String imageUrl = photoStorage.store(file);
		IssuePhoto photo = issue.addPhoto(imageUrl);
		issueRepository.saveAndFlush(issue);
		return IssueMapper.toPhoto(photo);
	}

	@Transactional
	public PhotoResponse addPhotoUrl(Long id, AddPhotoUrlRequest request) {
		Issue issue = findOwnedIssue(id);
		IssuePhoto photo = issue.addPhoto(request.imageUrl());
		issueRepository.saveAndFlush(issue);
		return IssueMapper.toPhoto(photo);
	}

	@Transactional
	public void deletePhoto(Long id, Long photoId) {
		Issue issue = findOwnedIssue(id);
		IssuePhoto photo = photoRepository.findByIdAndIssue_Id(photoId, id)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Photo not found"));
		String imageUrl = photo.getImageUrl();
		issue.removePhoto(photo);
		issueRepository.save(issue);
		photoStorage.deleteIfLocal(imageUrl);
	}

	@Transactional
	public CommentResponse addComment(Long id, AddCommentRequest request) {
		Issue issue = findAccessibleIssue(id);
		Long authorId = SecurityUtils.requireUserId();
		IssueComment comment = issue.addComment(authorId, request.content());
		issueRepository.saveAndFlush(issue);

		if (!authorId.equals(issue.getUserId())) {
			eventPublisher.publishEvent(new IssueCommentAddedEvent(
					UUID.randomUUID().toString(),
					Instant.now().toString(),
					IssueEventPublisher.COMMENT_ADDED_EVENT,
					issue.getId(),
					comment.getId(),
					authorId,
					issue.getUserId(),
					issue.getTitle(),
					comment.getContent()
			));
		}
		return IssueMapper.toComment(comment);
	}

	@Transactional
	public void deleteComment(Long id, Long commentId) {
		findAccessibleIssue(id);
		IssueComment comment = commentRepository.findByIdAndIssue_Id(commentId, id)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
		Long currentUserId = SecurityUtils.requireUserId();
		if (!SecurityUtils.isAdmin() && !comment.getAuthorId().equals(currentUserId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own comments");
		}
		comment.getIssue().getComments().remove(comment);
		commentRepository.delete(comment);
	}

	@Transactional(readOnly = true)
	public List<HistoryResponse> getHistory(Long id) {
		findAccessibleIssue(id);
		return IssueMapper.toHistoryList(historyRepository.findByIssue_IdOrderByChangedAtAsc(id));
	}

	private Issue findIssueOrThrow(Long id) {
		return issueRepository.findById(id)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Issue not found"));
	}

	private Issue findAccessibleIssue(Long id) {
		Issue issue = findIssueOrThrow(id);
		if (!SecurityUtils.isAdmin()) {
			Long currentUserId = SecurityUtils.requireUserId();
			if (!issue.getUserId().equals(currentUserId)) {
				throw new ApiException(HttpStatus.NOT_FOUND, "Issue not found");
			}
		}
		return issue;
	}

	private Issue findOwnedIssue(Long id) {
		Issue issue = findIssueOrThrow(id);
		Long currentUserId = SecurityUtils.requireUserId();
		if (!issue.getUserId().equals(currentUserId)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Issue not found");
		}
		return issue;
	}
}
