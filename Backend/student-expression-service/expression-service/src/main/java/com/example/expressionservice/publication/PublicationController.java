package com.example.expressionservice.publication;

import com.example.expressionservice.user.UserManagementClient;
import jakarta.validation.Validated;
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

    public PublicationController(PublicationService service, UserManagementClient userManagementClient) {
        this.service = service;
        this.userManagementClient = userManagementClient;
    }

    @PostMapping
    public ResponseEntity<PublicationResponse> create(@Validated @ModelAttribute CreatePublicationRequest request) {
        userManagementClient.getUserById(request.auteurId().longValue());
        Publication publication = service.create(
                request.auteurId(),
                request.contenu(),
                request.estAnonyme(),
                request.categorie(),
                request.image()
        );
        return ResponseEntity.created(URI.create("/api/publications/" + publication.getId()))
                .body(PublicationResponse.from(publication));
    }

    @GetMapping
    public PagedModel<PublicationResponse> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(service.findAll(pageable).map(PublicationResponse::from));
    }

    @GetMapping("/{id}")
    public PublicationResponse findById(@PathVariable Long id) {
        return PublicationResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    public PublicationResponse update(
            @PathVariable Long id,
            @Validated @ModelAttribute UpdatePublicationRequest request
    ) {
        Publication publication = service.update(
                id,
                request.contenu(),
                request.estAnonyme(),
                request.categorie(),
                request.image(),
                request.supprimerImage()
        );
        return PublicationResponse.from(publication);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
