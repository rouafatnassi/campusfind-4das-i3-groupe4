
package lostfoundservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idMessage;

    private String contenu;

    private LocalDateTime dateEnvoi;

    private String nomExpediteur;
    private Long idExpediteur;

    @ManyToOne
    @JoinColumn(name = "id_annonce")
    private Annonce annonce;
}
