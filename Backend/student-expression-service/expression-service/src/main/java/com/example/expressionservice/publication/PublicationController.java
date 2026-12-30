package com.example.expressionservice.publication;

import com.example.expressionservice.user.CurrentUser;
import com.example.expressionservice.user.UserManagementClient;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/publications")
public class PublicationController {

    private final PublicationService service;
    private final UserManagementClient userManagementClient;
    private final CurrentUser currentUser;

    public PublicationController(PublicationService service, UserManagementClient userManagementClient, CurrentUser currentUser) {
        this.service = service;
        this.userManagementClient = userManagementClient;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<PublicationResponse> create(@ParameterObject @Valid @ModelAttribute CreatePublicationRequest request) {
        currentUser.requireSelf(request.auteurId());
        userManagementClient.getUserById(request.auteurId().longValue());
        Publication publication = service.create(
                request.auteurId(),
                request.contenu(),
                request.estAnonyme(),
                request.categorie(),
                request.image()
        );
        return ResponseEntity.created(URI.create("/api/publications/" + publication.getId()))
                .body(PublicationResponse.from(publication, true));
    }

    @GetMapping
    public PagedModel<PublicationResponse> findAll(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        Long me = currentUser.idOrNull();
        return new PagedModel<>(service.findAll(pageable)
                .map(publication -> PublicationResponse.from(publication, isMine(publication, me))));
    }

    @GetMapping("/{id}")
    public PublicationResponse findById(@PathVariable Long id) {
        Publication publication = service.findById(id);
        return PublicationResponse.from(publication, isMine(publication, currentUser.idOrNull()));
    }

    @PutMapping("/{id}")
    public PublicationResponse update(
            @PathVariable Long id,
            @ParameterObject @Valid @ModelAttribute UpdatePublicationRequest request
    ) {
        currentUser.requireOwnerOrAdmin(service.findById(id).getAuteurId());
        Publication publication = service.update(
                id,
                request.contenu(),
                request.estAnonyme(),
                request.categorie(),
                request.image(),
                request.supprimerImage()
        );
        return PublicationResponse.from(publication, isMine(publication, currentUser.idOrNull()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        currentUser.requireOwnerOrAdmin(service.findById(id).getAuteurId());
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static boolean isMine(Publication publication, Long userId) {
        return userId != null && userId == publication.getAuteurId().longValue();
    }
}
