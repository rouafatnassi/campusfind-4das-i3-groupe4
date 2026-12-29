package com.example.expressionservice.reaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReactionRepository extends JpaRepository<Reaction, Long> {

    Page<Reaction> findAllByPublication_IdOrderByDateCreationDesc(Long publicationId, Pageable pageable);

    Optional<Reaction> findByPublication_IdAndUtilisateurId(Long publicationId, Integer utilisateurId);

    void deleteByPublication_IdAndUtilisateurId(Long publicationId, Integer utilisateurId);
}
