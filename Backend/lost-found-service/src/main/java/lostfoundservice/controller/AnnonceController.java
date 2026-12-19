
package lostfoundservice.controller;

import lostfoundservice.entity.Annonce;
import lostfoundservice.service.AnnonceService;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
@RestController
@Tag(
        name = "Annonces",
        description = "Gestion des annonces d'objets perdus et trouvés"
)
@RequestMapping("/api/annonces")
@CrossOrigin(origins = "*")
public class AnnonceController {

    private final AnnonceService annonceService;
    private final ObjectMapper objectMapper;
    public AnnonceController(
            AnnonceService annonceService,
            ObjectMapper objectMapper) {
        this.annonceService = annonceService;
        this.objectMapper = objectMapper;
    }
    // ajouter une annonce
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Annonce ajouterAnnonce(
            @RequestPart("annonce") String annonceJson,
            @RequestPart(value = "photos", required = false)
            List<MultipartFile> photos) throws Exception {

        Annonce annonce = objectMapper.readValue(
                annonceJson, Annonce.class
        );

        return annonceService.ajouterAnnonce(annonce, photos);
    }

    // afficher toutes les annonces
    @Operation(summary = "Afficher toutes les annonces")
    @GetMapping
    public List<Annonce> afficherAnnonces() {
        return annonceService.afficherAnnonces();
    }

    // rechercher une annonce par son id
    @Operation(summary = "Rechercher une annonce par son identifiant")
    @GetMapping("/{id}")
    public Annonce chercherAnnonce(@PathVariable Integer id) {
        return annonceService.chercherAnnonce(id);
    }

    // modifier une annonce
    @PutMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Annonce modifierAnnonce(
            @PathVariable Integer id,
            @RequestPart("annonce") String annonceJson,
            @RequestPart(value = "photos", required = false)
            List<MultipartFile> photos) throws Exception {

        Annonce annonce = objectMapper.readValue(
                annonceJson, Annonce.class
        );

        return annonceService.modifierAnnonce(id, annonce, photos);
    }
    // supprimer une annonce
    @Operation(summary = "Supprimer une annonce")
    @DeleteMapping("/{id}")
    public void supprimerAnnonce(@PathVariable Integer id) {
        annonceService.supprimerAnnonce(id);
    }
}
