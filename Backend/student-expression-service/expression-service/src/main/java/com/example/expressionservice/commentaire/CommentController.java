package com.example.expressionservice.commentaire;

import jakarta.validation.Valid;
import com.example.expressionservice.user.UserManagementClient;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/publications/{publicationId}/commentaires")
public class CommentController {

    private final CommentService service;
    private final UserManagementClient userManagementClient;

    public CommentController(CommentService service, UserManagementClient userManagementClient) {
        this.service = service;
        this.userManagementClient = userManagementClient;
    }

    @PostMapping
    public ResponseEntity<CommentResponse> create(
            @PathVariable Long publicationId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        userManagementClient.getUserById(request.auteurId().longValue());
        Commentaire comment = service.create(
                publicationId,
                request.auteurId(),
                request.contenu(),
                request.parentCommentaireId()
        );
        return ResponseEntity.created(URI.create(
                        "/api/publications/" + publicationId + "/commentaires/" + comment.getId()
                ))
                .body(CommentResponse.from(comment));
    }

    @GetMapping
    public PagedModel<CommentResponse> findAll(
            @PathVariable Long publicationId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return new PagedModel<>(service.findAll(publicationId, pageable).map(CommentResponse::from));
    }

    @GetMapping("/{commentId}")
    public CommentResponse findById(@PathVariable Long publicationId, @PathVariable Long commentId) {
        return CommentResponse.from(service.findById(publicationId, commentId));
    }

    @PutMapping("/{commentId}")
    public CommentResponse update(
            @PathVariable Long publicationId,
            @PathVariable Long commentId,
            @Valid @RequestBody UpdateCommentRequest request
    ) {
        return CommentResponse.from(service.update(publicationId, commentId, request.contenu()));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable Long publicationId, @PathVariable Long commentId) {
        service.delete(publicationId, commentId);
        return ResponseEntity.noContent().build();
    }
}
