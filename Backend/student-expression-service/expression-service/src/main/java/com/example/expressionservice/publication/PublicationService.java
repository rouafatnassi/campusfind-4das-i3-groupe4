package com.example.expressionservice.publication;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class PublicationService {

    private final PublicationRepository repository;

    public PublicationService(PublicationRepository repository) {
        this.repository = repository;
    }

    public Publication create(Integer auteurId, String contenu, boolean estAnonyme, PublicationCategory categorie) {
        return repository.save(new Publication(auteurId, contenu, estAnonyme, categorie));
    }

    @Transactional(readOnly = true)
    public List<Publication> findAll() {
        return repository.findAllByOrderByDateCreationDesc();
    }

    @Transactional(readOnly = true)
    public Publication findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new PublicationNotFoundException(id));
    }

    public Publication update(Long id, String contenu, boolean estAnonyme, PublicationCategory categorie) {
        Publication publication = findById(id);
        publication.update(contenu, estAnonyme, categorie);
        return repository.save(publication);
    }

    public void delete(Long id) {
        Publication publication = findById(id);
        repository.delete(publication);
    }
}
