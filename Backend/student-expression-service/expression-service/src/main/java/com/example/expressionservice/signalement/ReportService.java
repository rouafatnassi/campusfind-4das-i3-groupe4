package com.example.expressionservice.signalement;

import com.example.expressionservice.commentaire.CommentStatus;
import com.example.expressionservice.commentaire.CommentNotFoundException;
import com.example.expressionservice.commentaire.Commentaire;
import com.example.expressionservice.commentaire.CommentaireRepository;
import com.example.expressionservice.publication.Publication;
import com.example.expressionservice.publication.PublicationNotFoundException;
import com.example.expressionservice.publication.PublicationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.Queue;

@Service
@Transactional
public class ReportService {

    private final SignalementRepository reportRepository;
    private final PublicationRepository publicationRepository;
    private final CommentaireRepository commentRepository;

    public ReportService(
            SignalementRepository reportRepository,
            PublicationRepository publicationRepository,
            CommentaireRepository commentRepository
    ) {
        this.reportRepository = reportRepository;
        this.publicationRepository = publicationRepository;
        this.commentRepository = commentRepository;
    }

    public Signalement create(
            Integer auteurId,
            Long publicationId,
            Long commentaireId,
            String motif
    ) {
        if ((publicationId == null) == (commentaireId == null)) {
            throw new IllegalArgumentException("Un signalement doit cibler une publication ou un commentaire");
        }
        Publication publication = null;
        Commentaire comment = null;
        if (publicationId != null) {
            publication = publicationRepository.findByIdAndStatut(publicationId, "PUBLISHED")
                    .orElseThrow(() -> new PublicationNotFoundException(publicationId));
        } else {
            comment = commentRepository.findById(commentaireId)
                    .orElseThrow(() -> new CommentNotFoundException(commentaireId));
            if (comment.getStatut() != CommentStatus.ACTIVE
                    || !"PUBLISHED".equals(comment.getPublication().getStatut())) {
                throw new CommentNotFoundException(commentaireId);
            }
        }
        return reportRepository.save(new Signalement(auteurId, publication, comment, motif));
    }

    @Transactional(readOnly = true)
    public Page<Signalement> findAll(Pageable pageable) {
        return reportRepository.findAllByOrderByDateCreationDesc(pageable);
    }

    public Signalement moderate(Long id, ReportStatus statut, boolean masquerContenu) {
        if (statut != ReportStatus.RESOLVED && statut != ReportStatus.DISMISSED) {
            throw new IllegalArgumentException("Le traitement doit être RESOLVED ou DISMISSED");
        }
        if (masquerContenu && statut != ReportStatus.RESOLVED) {
            throw new IllegalArgumentException("Un contenu ne peut être masqué que lors de la résolution");
        }

        Signalement report = reportRepository.findById(id).orElseThrow(() -> new ReportNotFoundException(id));
        if (report.getStatut() != ReportStatus.PENDING) {
            throw new ReportConflictException(id);
        }

        if (masquerContenu) {
            if (report.getPublication() != null) {
                report.getPublication().setStatut("HIDDEN");
            } else {
                setCommentTreeVisibility(report.getCommentaire(), CommentStatus.HIDDEN);
            }
        }
        report.setStatut(statut);
        return reportRepository.save(report);
    }

    public void updatePublicationVisibility(Long id, ContentVisibility visibility) {
        Publication publication = publicationRepository.findById(id)
                .orElseThrow(() -> new PublicationNotFoundException(id));
        publication.setStatut(visibility == ContentVisibility.HIDDEN ? "HIDDEN" : "PUBLISHED");
    }

    public void updateCommentVisibility(Long id, ContentVisibility visibility) {
        Commentaire comment = commentRepository.findById(id)
                .orElseThrow(() -> new CommentNotFoundException(id));
        setCommentTreeVisibility(
                comment,
                visibility == ContentVisibility.HIDDEN ? CommentStatus.HIDDEN : CommentStatus.ACTIVE
        );
    }

    private void setCommentTreeVisibility(Commentaire root, CommentStatus status) {
        Queue<Commentaire> pending = new ArrayDeque<>();
        pending.add(root);
        while (!pending.isEmpty()) {
            Commentaire current = pending.remove();
            current.setStatut(status);
            pending.addAll(commentRepository.findAllByParentCommentaire_Id(current.getId()));
        }
    }
}
