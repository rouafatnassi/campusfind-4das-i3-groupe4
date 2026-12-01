
package lostfoundservice.controller;

import lostfoundservice.entity.Annonce;
import lostfoundservice.service.AnnonceService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/annonces")
@CrossOrigin(origins = "*")
public class AnnonceController {

    private final AnnonceService annonceService;

    public AnnonceController(AnnonceService annonceService) {
        this.annonceService = annonceService;
    }

    // ajouter une annonce
    @PostMapping
    public Annonce ajouterAnnonce(@RequestBody Annonce annonce) {
        return annonceService.ajouterAnnonce(annonce);
    }

    // afficher toutes les annonces
    @GetMapping
    public List<Annonce> afficherAnnonces() {
        return annonceService.afficherAnnonces();
    }

    // rechercher une annonce par son id
    @GetMapping("/{id}")
    public Annonce chercherAnnonce(@PathVariable Integer id) {
        return annonceService.chercherAnnonce(id);
    }

    // modifier une annonce
    @PutMapping("/{id}")
    public Annonce modifierAnnonce(
            @PathVariable Integer id,
            @RequestBody Annonce annonce) {
        return annonceService.modifierAnnonce(id, annonce);
    }

    // supprimer une annonce
    @DeleteMapping("/{id}")
    public void supprimerAnnonce(@PathVariable Integer id) {
        annonceService.supprimerAnnonce(id);
    }
}
