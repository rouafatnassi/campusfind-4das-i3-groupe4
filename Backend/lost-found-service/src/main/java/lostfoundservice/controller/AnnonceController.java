
package lostfoundservice.controller;

import lostfoundservice.entity.Annonce;
import lostfoundservice.service.AnnonceService;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RestController
@Tag(
        name = "Annonces",
        description = "Gestion des annonces d'objets perdus et trouvés"
)
@RequestMapping("/api/annonces")
@CrossOrigin(origins = "*")
public class AnnonceController {

    private final AnnonceService annonceService;

    public AnnonceController(AnnonceService annonceService) {
        this.annonceService = annonceService;
    }

    // ajouter une annonce
    @Operation(summary = "Ajouter une nouvelle annonce")
    @PostMapping
    public Annonce ajouterAnnonce(@RequestBody Annonce annonce) {
        return annonceService.ajouterAnnonce(annonce);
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
    @Operation(summary = "Modifier une annonce existante")
    @PutMapping("/{id}")
    public Annonce modifierAnnonce(
            @PathVariable Integer id,
            @RequestBody Annonce annonce) {
        return annonceService.modifierAnnonce(id, annonce);
    }

    // supprimer une annonce
    @Operation(summary = "Supprimer une annonce")
    @DeleteMapping("/{id}")
    public void supprimerAnnonce(@PathVariable Integer id) {
        annonceService.supprimerAnnonce(id);
    }
}
