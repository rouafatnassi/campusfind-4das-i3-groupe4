package tn.campusfind.campusissues.web;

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
import tn.campusfind.campusissues.dto.IssueSummaryResponse;
import tn.campusfind.campusissues.dto.PhotoResponse;
import tn.campusfind.campusissues.dto.UpdateIssueRequest;
import tn.campusfind.campusissues.service.IssueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
@Tag(name = "Campus issues")
@SecurityRequirement(name = "bearer-jwt")
public class IssueController {

	private final IssueService issueService;

	public IssueController(IssueService issueService) {
		this.issueService = issueService;
	}

	@GetMapping("/me")
	@Operation(summary = "Current authenticated user id and role as seen by MS6")
	public CurrentUserResponse me() {
		return issueService.getCurrentUser();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('STUDENT')")
	@Operation(summary = "Create a report. Status starts at SUBMITTED. userId comes from the authenticated user.")
	public IssueDetailResponse create(@Valid @RequestBody CreateIssueRequest request) {
		return issueService.createIssue(request);
	}

	@GetMapping
	@Operation(summary = "List reports. Students see their own. Administrators see every report and can filter.")
	public Page<IssueSummaryResponse> list(
			@RequestParam(required = false) IssueStatus status,
			@RequestParam(required = false) IssueType type,
			@RequestParam(required = false) Long spaceId,
			@RequestParam(required = false) String q,
			@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return issueService.listIssues(status, type, spaceId, q, pageable);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Report detail, including photos, comments and history")
	public IssueDetailResponse get(@PathVariable Long id) {
		return issueService.getIssue(id);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('STUDENT')")
	@Operation(summary = "Update a report. Allowed only for the author while status is SUBMITTED.")
	public IssueDetailResponse update(@PathVariable Long id, @Valid @RequestBody UpdateIssueRequest request) {
		return issueService.updateIssue(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('STUDENT')")
	@Operation(summary = "Delete a report. Allowed only for the author while status is SUBMITTED.")
	public void delete(@PathVariable Long id) {
		issueService.deleteIssue(id);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Change status and append history in the same transaction")
	public IssueDetailResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
		return issueService.changeStatus(id, request);
	}

	@PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('STUDENT')")
	@Operation(summary = "Upload a photo while the report is SUBMITTED")
	public PhotoResponse uploadPhoto(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
		return issueService.uploadPhoto(id, file);
	}

	@PostMapping(value = "/{id}/photos", consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('STUDENT')")
	@Operation(summary = "Attach a photo by URL while the report is SUBMITTED")
	public PhotoResponse addPhotoUrl(@PathVariable Long id, @Valid @RequestBody AddPhotoUrlRequest request) {
		return issueService.addPhotoUrl(id, request);
	}

	@DeleteMapping("/{id}/photos/{photoId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('STUDENT')")
	public void deletePhoto(@PathVariable Long id, @PathVariable Long photoId) {
		issueService.deletePhoto(id, photoId);
	}

	@PostMapping("/{id}/comments")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Comment on a report. Students comment on their own reports. Administrators comment on any.")
	public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody AddCommentRequest request) {
		return issueService.addComment(id, request);
	}

	@DeleteMapping("/{id}/comments/{commentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteComment(@PathVariable Long id, @PathVariable Long commentId) {
		issueService.deleteComment(id, commentId);
	}

	@GetMapping("/{id}/history")
	@Operation(summary = "Status history of a report")
	public List<HistoryResponse> history(@PathVariable Long id) {
		return issueService.getHistory(id);
	}
}
