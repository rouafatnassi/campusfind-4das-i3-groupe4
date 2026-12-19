
package lostfoundservice.entity;

import jakarta.persistence.*;
import lostfoundservice.enumeration.TypeAnnonce;
import lostfoundservice.enumeration.CategorieAnnonce;
import lostfoundservice.enumeration.StatutAnnonce;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Annonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idAnnonce;

    private String titre;

    private String description;

    @Enumerated(EnumType.STRING)
    private TypeAnnonce type;

    @Enumerated(EnumType.STRING)
    private CategorieAnnonce categorie;

    private String lieu;

    private LocalDate datePublication;

    @Enumerated(EnumType.STRING)
    private StatutAnnonce statut;

    private Long idPublieur;
    private String nomPublieur;
    @ElementCollection
    @CollectionTable(
            name = "annonce_photos",
            joinColumns = @JoinColumn(name = "annonce_id")
    )
    @Column(name = "photo_url")
    private List<String> photos = new ArrayList<>();
    @OneToMany(mappedBy = "annonce", cascade = CascadeType.ALL,orphanRemoval = true)
    @JsonIgnore
    private List<Message> messages = new ArrayList<>();
}
