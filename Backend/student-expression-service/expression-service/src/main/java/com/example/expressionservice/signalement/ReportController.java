package com.example.expressionservice.signalement;

import jakarta.validation.Valid;
import com.example.expressionservice.user.CurrentUser;
import com.example.expressionservice.user.UserManagementClient;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/signalements")
public class ReportController {

    private final ReportService service;
    private final UserManagementClient userManagementClient;
    private final CurrentUser currentUser;

    public ReportController(ReportService service, UserManagementClient userManagementClient, CurrentUser currentUser) {
        this.service = service;
        this.userManagementClient = userManagementClient;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> create(@Valid @RequestBody CreateReportRequest request) {
        currentUser.requireSelf(request.auteurId());
        userManagementClient.getUserById(request.auteurId().longValue());
        Signalement report = service.create(
                request.auteurId(),
                request.publicationId(),
                request.commentaireId(),
                request.motif()
        );
        return ResponseEntity.created(URI.create("/api/signalements/" + report.getId()))
                .body(ReportResponse.from(report));
    }

    @GetMapping
    public PagedModel<ReportResponse> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(service.findAll(pageable).map(ReportResponse::from));
    }

    @PatchMapping("/{id}/moderation")
    public ReportResponse moderate(
            @PathVariable Long id,
            @Valid @RequestBody ModerateReportRequest request
    ) {
        return ReportResponse.from(service.moderate(id, request.statut(), request.masquerContenu()));
    }

    @PatchMapping("/moderation/publications/{id}/visibilite")
    public ResponseEntity<Void> updatePublicationVisibility(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVisibilityRequest request
    ) {
        service.updatePublicationVisibility(id, request.visibilite());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/moderation/commentaires/{id}/visibilite")
    public ResponseEntity<Void> updateCommentVisibility(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVisibilityRequest request
    ) {
        service.updateCommentVisibility(id, request.visibilite());
        return ResponseEntity.noContent().build();
    }
}
