package com.example.expressionservice.publication;

import com.example.expressionservice.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class PublicationService {

    private final PublicationRepository repository;
    private final FileStorageService fileStorage;

    public PublicationService(PublicationRepository repository, FileStorageService fileStorage) {
        this.repository = repository;
        this.fileStorage = fileStorage;
    }

    public Publication create(Integer auteurId, String contenu, boolean estAnonyme, PublicationCategory categorie, MultipartFile image) {
        String imageUrl = storeImage(image);
        return repository.save(new Publication(auteurId, contenu, estAnonyme, categorie, imageUrl));
    }

    @Transactional(readOnly = true)
    public Page<Publication> findAll(Pageable pageable) {
        return repository.findAllByStatutOrderByDateCreationDesc("PUBLISHED", pageable);
    }

    @Transactional(readOnly = true)
    public Publication findById(Long id) {
        return repository.findByIdAndStatut(id, "PUBLISHED")
                .orElseThrow(() -> new PublicationNotFoundException(id));
    }

    public Publication update(Long id, String contenu, boolean estAnonyme, PublicationCategory categorie, MultipartFile image, Boolean supprimerImage) {
        Publication publication = findById(id);
        String previousImage = publication.getImageUrl();
        boolean supprimer = Boolean.TRUE.equals(supprimerImage);
        String imageUrl;
        if (supprimer) {
            imageUrl = null;
        } else if (image != null && !image.isEmpty()) {
            imageUrl = storeImage(image);
        } else {
            imageUrl = previousImage;
        }
        publication.update(contenu, estAnonyme, categorie, imageUrl);
        Publication saved = repository.save(publication);
        if (previousImage != null && imageUrl != null && !previousImage.equals(imageUrl)) {
            fileStorage.delete(previousImage);
        }
        if (supprimer && previousImage != null) {
            fileStorage.delete(previousImage);
        }
        return saved;
    }

    public void delete(Long id) {
        Publication publication = findById(id);
        repository.delete(publication);
        fileStorage.delete(publication.getImageUrl());
    }

    private String storeImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return null;
        }
        return fileStorage.store(image);
    }
}
