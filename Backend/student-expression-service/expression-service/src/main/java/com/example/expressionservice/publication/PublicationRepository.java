package com.example.expressionservice.publication;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PublicationRepository extends JpaRepository<Publication, Long> {

    Page<Publication> findAllByStatutOrderByDateCreationDesc(String statut, Pageable pageable);

    Optional<Publication> findByIdAndStatut(Long id, String statut);
}
