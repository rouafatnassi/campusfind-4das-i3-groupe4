
package lostfoundservice.service;

import lostfoundservice.entity.Annonce;
import lostfoundservice.repository.AnnonceRepository;
import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final UserClient userClient;

    public AnnonceService(
            AnnonceRepository annonceRepository,
            UserClient userClient) {
        this.annonceRepository = annonceRepository;
        this.userClient = userClient;
    }

    // Ajouter une annonce avec récupération des informations du publieur
    public Annonce ajouterAnnonce(Annonce annonce) {

        if (annonce.getIdPublieur() == null) {
            throw new RuntimeException("L'identifiant du publieur est obligatoire.");
        }

        // Communication synchrone avec MS1
        UserResponse user = userClient.findById(annonce.getIdPublieur());

        // Récupérer automatiquement le nom du publieur
        annonce.setNomPublieur(
                user.firstName() + " " + user.lastName()
        );

        return annonceRepository.save(annonce);
    }

    // Afficher toutes les annonces
    public List<Annonce> afficherAnnonces() {
        return annonceRepository.findAll();
    }

    // Rechercher une annonce par son identifiant
    public Annonce chercherAnnonce(Integer id) {
        return annonceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Annonce introuvable avec id : " + id));
    }

    // Modifier une annonce
    public Annonce modifierAnnonce(Integer id, Annonce nouvelleAnnonce) {

        Annonce annonceExistante = chercherAnnonce(id);

        annonceExistante.setTitre(nouvelleAnnonce.getTitre());
        annonceExistante.setDescription(nouvelleAnnonce.getDescription());
        annonceExistante.setType(nouvelleAnnonce.getType());
        annonceExistante.setCategorie(nouvelleAnnonce.getCategorie());
        annonceExistante.setLieu(nouvelleAnnonce.getLieu());
        annonceExistante.setDatePublication(nouvelleAnnonce.getDatePublication());
        annonceExistante.setStatut(nouvelleAnnonce.getStatut());

        return annonceRepository.save(annonceExistante);
    }

    // Supprimer une annonce
    public void supprimerAnnonce(Integer id) {
        Annonce annonce = chercherAnnonce(id);
        annonceRepository.delete(annonce);
    }
}
