package com.example.expressionservice.reaction;

import jakarta.validation.Valid;
import com.example.expressionservice.user.CurrentUser;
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
@RequestMapping("/api/publications/{publicationId}/reactions")
public class ReactionController {

    private final ReactionService service;
    private final UserManagementClient userManagementClient;
    private final CurrentUser currentUser;

    public ReactionController(ReactionService service, UserManagementClient userManagementClient, CurrentUser currentUser) {
        this.service = service;
        this.userManagementClient = userManagementClient;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<ReactionResponse> create(
            @PathVariable Long publicationId,
            @Valid @RequestBody CreateReactionRequest request
    ) {
        currentUser.requireSelf(request.utilisateurId());
        userManagementClient.getUserById(request.utilisateurId().longValue());
        Reaction reaction = service.create(publicationId, request.utilisateurId(), request.type());
        return ResponseEntity.created(URI.create(
                        "/api/publications/" + publicationId + "/reactions/" + reaction.getUtilisateurId()
                ))
                .body(ReactionResponse.from(reaction));
    }

    @GetMapping
    public PagedModel<ReactionResponse> findAll(
            @PathVariable Long publicationId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return new PagedModel<>(service.findAll(publicationId, pageable).map(ReactionResponse::from));
    }

    @PutMapping("/{utilisateurId}")
    public ReactionResponse update(
            @PathVariable Long publicationId,
            @PathVariable Integer utilisateurId,
            @Valid @RequestBody UpdateReactionRequest request
    ) {
        currentUser.requireSelf(utilisateurId);
        userManagementClient.getUserById(utilisateurId.longValue());
        return ReactionResponse.from(service.update(publicationId, utilisateurId, request.type()));
    }

    @DeleteMapping("/{utilisateurId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long publicationId,
            @PathVariable Integer utilisateurId
    ) {
        currentUser.requireSelf(utilisateurId);
        userManagementClient.getUserById(utilisateurId.longValue());
        service.delete(publicationId, utilisateurId);
        return ResponseEntity.noContent().build();
    }
}
