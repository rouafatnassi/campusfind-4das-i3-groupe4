package com.example.expressionservice.publication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "publications")
public class Publication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "auteur_id", nullable = false)
    private Integer auteurId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Column(name = "est_anonyme", nullable = false)
    private boolean estAnonyme;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PublicationCategory categorie;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(name = "date_modification", nullable = false)
    private Instant dateModification;

    @Column(nullable = false, length = 30)
    private String statut;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    protected Publication() {
    }

    public Publication(Integer auteurId, String contenu, boolean estAnonyme, PublicationCategory categorie) {
        this.auteurId = auteurId;
        this.contenu = contenu;
        this.estAnonyme = estAnonyme;
        this.categorie = categorie;
    }

    public Publication(Integer auteurId, String contenu, boolean estAnonyme, PublicationCategory categorie, String imageUrl) {
        this(auteurId, contenu, estAnonyme, categorie);
        this.imageUrl = imageUrl;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        dateCreation = now;
        dateModification = now;
        if (statut == null) {
            statut = "PUBLISHED";
        }
    }

    @PreUpdate
    void onUpdate() {
        dateModification = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Integer getAuteurId() {
        return auteurId;
    }

    public String getContenu() {
        return contenu;
    }

    public boolean isEstAnonyme() {
        return estAnonyme;
    }

    public PublicationCategory getCategorie() {
        return categorie;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateModification() {
        return dateModification;
    }

    public String getStatut() {
        return statut;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void update(String contenu, boolean estAnonyme, PublicationCategory categorie) {
        this.contenu = contenu;
        this.estAnonyme = estAnonyme;
        this.categorie = categorie;
    }

    public void update(String contenu, boolean estAnonyme, PublicationCategory categorie, String imageUrl) {
        this.contenu = contenu;
        this.estAnonyme = estAnonyme;
        this.categorie = categorie;
        this.imageUrl = imageUrl;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
