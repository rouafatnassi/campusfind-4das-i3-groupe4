package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "groupes_etude")
public class GroupeEtude {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matiere_id", nullable = false)
    private Long matiereId;

    @Column(nullable = false, length = 100)
    private String createurId;

    @Column(nullable = false, length = 140)
    private String nom;

    @Column(length = 3000)
    private String description;

    @Column(nullable = false)
    private int capaciteMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibiliteGroupe visibilite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutGroupe statut = StatutGroupe.ACTIF;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creeLe;
    private LocalDateTime modifieLe;

    @PrePersist
    void onCreate() { creeLe = LocalDateTime.now(); }
    @PreUpdate
    void onUpdate() { modifieLe = LocalDateTime.now(); }

    public boolean estComplet(long nbMembres) { return nbMembres >= capaciteMax; }
    public void archiver() { this.statut = StatutGroupe.ARCHIVE; }

    public Long getId() { return id; }
    public Long getMatiereId() { return matiereId; }
    public void setMatiereId(Long matiereId) { this.matiereId = matiereId; }
    public String getCreateurId() { return createurId; }
    public void setCreateurId(String createurId) { this.createurId = createurId; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getCapaciteMax() { return capaciteMax; }
    public void setCapaciteMax(int capaciteMax) { this.capaciteMax = capaciteMax; }
    public VisibiliteGroupe getVisibilite() { return visibilite; }
    public void setVisibilite(VisibiliteGroupe visibilite) { this.visibilite = visibilite; }
    public StatutGroupe getStatut() { return statut; }
    public void setStatut(StatutGroupe statut) { this.statut = statut; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public LocalDateTime getModifieLe() { return modifieLe; }
}
