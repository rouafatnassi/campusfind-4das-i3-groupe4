package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "matieres", uniqueConstraints = @UniqueConstraint(name = "uk_matiere_code", columnNames = "code"))
public class Matiere {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 25)
    private String code;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, length = 50)
    private String niveau;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @PrePersist
    void onCreate() { creeLe = LocalDateTime.now(); }

    /** Methode du diagramme de classes : une matiere desactivee n'accepte plus de nouveaux groupes. */
    public void desactiver() { this.active = false; }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreeLe() { return creeLe; }
}
