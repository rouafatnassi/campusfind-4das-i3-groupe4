package com.example.expressionservice.signalement;

import com.example.expressionservice.commentaire.Commentaire;
import com.example.expressionservice.publication.Publication;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "signalements")
@Check(constraints = "(publication_id IS NOT NULL AND commentaire_id IS NULL) OR "
        + "(publication_id IS NULL AND commentaire_id IS NOT NULL)")
public class Signalement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "auteur_id", nullable = false)
    private Integer auteurId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Publication publication;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commentaire_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Commentaire commentaire;

    @Column(nullable = false, length = 255)
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportStatus statut;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(name = "date_traitement")
    private Instant dateTraitement;

    protected Signalement() {
    }

    public Signalement(Integer auteurId, Publication publication, Commentaire commentaire, String motif) {
        this.auteurId = auteurId;
        this.publication = publication;
        this.commentaire = commentaire;
        this.motif = motif;
        this.statut = ReportStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        dateCreation = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        if (statut != ReportStatus.PENDING && dateTraitement == null) {
            dateTraitement = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Integer getAuteurId() {
        return auteurId;
    }

    public Publication getPublication() {
        return publication;
    }

    public Commentaire getCommentaire() {
        return commentaire;
    }

    public String getMotif() {
        return motif;
    }

    public ReportStatus getStatut() {
        return statut;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateTraitement() {
        return dateTraitement;
    }

    public ReportTargetType getTargetType() {
        return publication == null ? ReportTargetType.COMMENT : ReportTargetType.PUBLICATION;
    }

    public Long getTargetId() {
        return publication == null ? commentaire.getId() : publication.getId();
    }

    public void setStatut(ReportStatus statut) {
        this.statut = statut;
    }
}
