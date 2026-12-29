package com.example.expressionservice.commentaire;

import com.example.expressionservice.publication.Publication;
import com.example.expressionservice.publication.PublicationNotFoundException;
import com.example.expressionservice.publication.PublicationRepository;
import com.example.expressionservice.notification.NotificationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CommentService {

    private final CommentaireRepository commentRepository;
    private final PublicationRepository publicationRepository;
    private final NotificationEventPublisher notificationEventPublisher;

    public CommentService(
            CommentaireRepository commentRepository,
            PublicationRepository publicationRepository,
            NotificationEventPublisher notificationEventPublisher
    ) {
        this.commentRepository = commentRepository;
        this.publicationRepository = publicationRepository;
        this.notificationEventPublisher = notificationEventPublisher;
    }

    public Commentaire create(Long publicationId, Integer auteurId, String contenu, Long parentId) {
        Publication publication = findVisiblePublication(publicationId);
        Commentaire parent = parentId == null ? null : findActiveComment(parentId);
        if (parent != null && !parent.getPublication().getId().equals(publicationId)) {
            throw new IllegalArgumentException("La réponse doit appartenir à la même publication");
        }
        Commentaire comment = commentRepository.save(new Commentaire(publication, auteurId, parent, contenu));
        notificationEventPublisher.publishPostCommented(comment);
        return comment;
    }

    @Transactional(readOnly = true)
    public Page<Commentaire> findAll(Long publicationId, Pageable pageable) {
        findVisiblePublication(publicationId);
        return commentRepository.findAllByPublication_IdAndStatutOrderByDateCreationAsc(
                publicationId,
                CommentStatus.ACTIVE,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Commentaire findById(Long publicationId, Long commentId) {
        Commentaire comment = findActiveComment(commentId);
        ensurePublication(comment, publicationId);
        return comment;
    }

    public Commentaire update(Long publicationId, Long commentId, String contenu) {
        Commentaire comment = findById(publicationId, commentId);
        comment.setContenu(contenu);
        return commentRepository.save(comment);
    }

    public void delete(Long publicationId, Long commentId) {
        Commentaire comment = findById(publicationId, commentId);
        commentRepository.delete(comment);
    }

    @Transactional(readOnly = true)
    public Commentaire findActiveComment(Long commentId) {
        Commentaire comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(commentId));
        if (comment.getStatut() != CommentStatus.ACTIVE) {
            throw new CommentNotFoundException(commentId);
        }
        return comment;
    }

    private void ensurePublication(Commentaire comment, Long publicationId) {
        if (!comment.getPublication().getId().equals(publicationId)) {
            throw new CommentNotFoundException(comment.getId());
        }
    }

    private Publication findVisiblePublication(Long publicationId) {
        return publicationRepository.findByIdAndStatut(publicationId, "PUBLISHED")
                .orElseThrow(() -> new PublicationNotFoundException(publicationId));
    }
}
