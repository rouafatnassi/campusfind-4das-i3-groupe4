package com.example.expressionservice.commentaire;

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
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "commentaires")
public class Commentaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publication_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Publication publication;

    @Column(name = "auteur_id", nullable = false)
    private Integer auteurId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_commentaire_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Commentaire parentCommentaire;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(name = "date_modification", nullable = false)
    private Instant dateModification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommentStatus statut;

    protected Commentaire() {
    }

    public Commentaire(Publication publication, Integer auteurId, Commentaire parentCommentaire, String contenu) {
        this.publication = publication;
        this.auteurId = auteurId;
        this.parentCommentaire = parentCommentaire;
        this.contenu = contenu;
        this.statut = CommentStatus.ACTIVE;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        dateCreation = now;
        dateModification = now;
    }

    @PreUpdate
    void onUpdate() {
        dateModification = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Publication getPublication() {
        return publication;
    }

    public Integer getAuteurId() {
        return auteurId;
    }

    public Commentaire getParentCommentaire() {
        return parentCommentaire;
    }

    public String getContenu() {
        return contenu;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateModification() {
        return dateModification;
    }

    public CommentStatus getStatut() {
        return statut;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public void setStatut(CommentStatus statut) {
        this.statut = statut;
    }
}
