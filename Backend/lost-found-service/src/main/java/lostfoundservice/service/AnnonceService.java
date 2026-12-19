
package lostfoundservice.service;

import lostfoundservice.entity.Annonce;
import lostfoundservice.repository.AnnonceRepository;
import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserResponse;
import org.springframework.stereotype.Service;
import lostfoundservice.enumeration.StatutAnnonce;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final PhotoStorageService photoStorageService;
    private final UserClient userClient;

    public AnnonceService(
            AnnonceRepository annonceRepository,
            UserClient userClient,
            PhotoStorageService photoStorageService) {

        this.annonceRepository = annonceRepository;
        this.userClient = userClient;
        this.photoStorageService = photoStorageService;
    }

    // Ajouter une annonce avec récupération des informations du publieur
    public Annonce ajouterAnnonce(Annonce annonce,
                                  List<MultipartFile> photos) {

        if (annonce.getIdPublieur() == null) {
            throw new RuntimeException("L'identifiant du publieur est obligatoire.");
        }

        // Communication synchrone avec MS1
        UserResponse user = userClient.findById(annonce.getIdPublieur());

        // Récupérer automatiquement le nom du publieur
        annonce.setNomPublieur(
                user.firstName() + " " + user.lastName()
        );
        annonce.setStatut(StatutAnnonce.NON_RECUPERE);
        Annonce annonceEnregistree = annonceRepository.save(annonce);

        List<String> chemins = photoStorageService.enregistrerPhotos(
                annonceEnregistree.getIdAnnonce(),
                photos
        );

        annonceEnregistree.setPhotos(chemins);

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
    public Annonce modifierAnnonce(
            Integer id,
            Annonce nouvelleAnnonce,
            List<MultipartFile> photos) {

        Annonce annonceExistante = chercherAnnonce(id);

        annonceExistante.setTitre(nouvelleAnnonce.getTitre());
        annonceExistante.setDescription(nouvelleAnnonce.getDescription());
        annonceExistante.setType(nouvelleAnnonce.getType());
        annonceExistante.setCategorie(nouvelleAnnonce.getCategorie());
        annonceExistante.setLieu(nouvelleAnnonce.getLieu());
        annonceExistante.setDatePublication(nouvelleAnnonce.getDatePublication());
        annonceExistante.setStatut(nouvelleAnnonce.getStatut());

        if (photos != null && !photos.isEmpty()) {

            List<String> nouveauxChemins =
                    photoStorageService.enregistrerPhotos(id, photos);

            annonceExistante.getPhotos().addAll(nouveauxChemins);
        }

        return annonceRepository.save(annonceExistante);
    }

    // Supprimer une annonce
    public void supprimerAnnonce(Integer id) {
        Annonce annonce = chercherAnnonce(id);
        annonceRepository.delete(annonce);
    }
}
