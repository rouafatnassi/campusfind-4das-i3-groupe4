package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "adhesions_groupe", uniqueConstraints = @UniqueConstraint(
        name = "uk_adhesion_groupe_etudiant", columnNames = {"groupe_id", "etudiant_id"}))
public class AdhesionGroupe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "groupe_id", nullable = false)
    private Long groupeId;

    @Column(name = "etudiant_id", nullable = false, length = 100)
    private String etudiantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private RoleMembre role = RoleMembre.MEMBRE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatutAdhesion statut = StatutAdhesion.EN_ATTENTE;

    @Column(nullable = false, updatable = false)
    private LocalDateTime demandeLe;

    private LocalDateTime valideeLe;
    private LocalDateTime sortieLe;

    @PrePersist
    void onCreate() { demandeLe = LocalDateTime.now(); }
    public void accepter() {
        statut = StatutAdhesion.ACTIVE;
        valideeLe = LocalDateTime.now();
        sortieLe = null;
    }
    public void quitter() {
        statut = StatutAdhesion.QUITTEE;
        sortieLe = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getGroupeId() { return groupeId; }
    public void setGroupeId(Long groupeId) { this.groupeId = groupeId; }
    public String getEtudiantId() { return etudiantId; }
    public void setEtudiantId(String etudiantId) { this.etudiantId = etudiantId; }
    public RoleMembre getRole() { return role; }
    public void setRole(RoleMembre role) { this.role = role; }
    public StatutAdhesion getStatut() { return statut; }
    public void setStatut(StatutAdhesion statut) { this.statut = statut; }
    public LocalDateTime getDemandeLe() { return demandeLe; }
    public LocalDateTime getValideeLe() { return valideeLe; }
    public LocalDateTime getSortieLe() { return sortieLe; }
    public void setSortieLe(LocalDateTime sortieLe) { this.sortieLe = sortieLe; }
}
