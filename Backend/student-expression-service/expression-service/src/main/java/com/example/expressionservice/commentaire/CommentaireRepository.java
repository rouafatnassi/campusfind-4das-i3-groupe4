package com.example.expressionservice.commentaire;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    Page<Commentaire> findAllByPublication_IdAndStatutOrderByDateCreationAsc(
            Long publicationId,
            CommentStatus statut,
            Pageable pageable
    );

    List<Commentaire> findAllByParentCommentaire_Id(Long parentId);
}
