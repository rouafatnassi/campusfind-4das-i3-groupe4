package com.example.expressionservice.reaction;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(
        name = "reactions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reaction_publication_utilisateur",
                columnNames = {"publication_id", "utilisateur_id"}
        )
)
public class Reaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publication_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Publication publication;

    @Column(name = "utilisateur_id", nullable = false)
    private Integer utilisateurId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReactionType type;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    protected Reaction() {
    }

    public Reaction(Publication publication, Integer utilisateurId, ReactionType type) {
        this.publication = publication;
        this.utilisateurId = utilisateurId;
        this.type = type;
    }

    @PrePersist
    void onCreate() {
        dateCreation = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getPublicationId() {
        return publication.getId();
    }

    public Integer getUtilisateurId() {
        return utilisateurId;
    }

    public ReactionType getType() {
        return type;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public void setType(ReactionType type) {
        this.type = type;
    }
}
