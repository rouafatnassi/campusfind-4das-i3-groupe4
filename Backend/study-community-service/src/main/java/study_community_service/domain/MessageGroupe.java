package study_community_service.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages_groupe")
public class MessageGroupe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "groupe_id", nullable = false)
    private Long groupeId;

    @Column(nullable = false, length = 100)
    private String auteurId;

    @Column(nullable = false, length = 4000)
    private String contenu;

    @Column(nullable = false, updatable = false)
    private LocalDateTime envoyeLe;
    private LocalDateTime modifieLe;
    private LocalDateTime supprimeLe;

    @PrePersist
    void onCreate() { envoyeLe = LocalDateTime.now(); }
    public void modifier(String texte) {
        contenu = texte;
        modifieLe = LocalDateTime.now();
    }
    public void supprimer() { supprimeLe = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Long getGroupeId() { return groupeId; }
    public void setGroupeId(Long groupeId) { this.groupeId = groupeId; }
    public String getAuteurId() { return auteurId; }
    public void setAuteurId(String auteurId) { this.auteurId = auteurId; }
    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }
    public LocalDateTime getEnvoyeLe() { return envoyeLe; }
    public LocalDateTime getModifieLe() { return modifieLe; }
    public LocalDateTime getSupprimeLe() { return supprimeLe; }
}
