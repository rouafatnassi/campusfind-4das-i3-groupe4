package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "seances_revision")
public class SeanceRevision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "groupe_id", nullable = false)
    private Long groupeId;

    @Column(nullable = false, length = 100)
    private String organisateurId;

    @Column(nullable = false, length = 160)
    private String titre;

    @Column(length = 3000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime debut;
    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModeSeance mode;

    private Long espaceId;
    private Long reservationId;
    private String lienVisio;

    @Column(nullable = false)
    private int capaciteMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutSeance statut;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @PrePersist
    void onCreate() { creeLe = LocalDateTime.now(); }
    public void annuler() { statut = StatutSeance.CANCELLED; }

    public Long getId() { return id; }
    public Long getGroupeId() { return groupeId; }
    public void setGroupeId(Long groupeId) { this.groupeId = groupeId; }
    public String getOrganisateurId() { return organisateurId; }
    public void setOrganisateurId(String organisateurId) { this.organisateurId = organisateurId; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDebut() { return debut; }
    public void setDebut(LocalDateTime debut) { this.debut = debut; }
    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }
    public ModeSeance getMode() { return mode; }
    public void setMode(ModeSeance mode) { this.mode = mode; }
    public Long getEspaceId() { return espaceId; }
    public void setEspaceId(Long espaceId) { this.espaceId = espaceId; }
    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    public String getLienVisio() { return lienVisio; }
    public void setLienVisio(String lienVisio) { this.lienVisio = lienVisio; }
    public int getCapaciteMax() { return capaciteMax; }
    public void setCapaciteMax(int capaciteMax) { this.capaciteMax = capaciteMax; }
    public StatutSeance getStatut() { return statut; }
    public void setStatut(StatutSeance statut) { this.statut = statut; }
    public LocalDateTime getCreeLe() { return creeLe; }
}
