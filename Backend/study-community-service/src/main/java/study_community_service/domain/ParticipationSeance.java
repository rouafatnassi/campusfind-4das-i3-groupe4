package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "participations_seance", uniqueConstraints = @UniqueConstraint(
        name = "uk_participation_seance_etudiant", columnNames = {"seance_id", "etudiant_id"}))
public class ParticipationSeance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seance_id", nullable = false)
    private Long seanceId;
    @Column(name = "etudiant_id", nullable = false, length = 100)
    private String etudiantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutParticipation statut = StatutParticipation.INSCRIT;

    @Column(nullable = false, updatable = false)
    private LocalDateTime inscritLe;
    private LocalDateTime annuleLe;

    @PrePersist
    void onCreate() { inscritLe = LocalDateTime.now(); }
    public void annuler() {
        statut = StatutParticipation.ANNULE;
        annuleLe = LocalDateTime.now();
    }
    public void inscrire() {
        statut = StatutParticipation.INSCRIT;
        annuleLe = null;
    }
    public Long getId() { return id; }
    public Long getSeanceId() { return seanceId; }
    public void setSeanceId(Long seanceId) { this.seanceId = seanceId; }
    public String getEtudiantId() { return etudiantId; }
    public void setEtudiantId(String etudiantId) { this.etudiantId = etudiantId; }
    public StatutParticipation getStatut() { return statut; }
    public void setStatut(StatutParticipation statut) { this.statut = statut; }
    public LocalDateTime getInscritLe() { return inscritLe; }
    public LocalDateTime getAnnuleLe() { return annuleLe; }
}
