
package lostfoundservice.service;

import lostfoundservice.entity.Annonce;
import lostfoundservice.repository.AnnonceRepository;
import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserResponse;
import lostfoundservice.producer.AnnonceProducer;
import lostfoundservice.enumeration.StatutAnnonce;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final PhotoStorageService photoStorageService;
    private final UserClient userClient;
    private final AnnonceProducer annonceProducer;

    public AnnonceService(
            AnnonceRepository annonceRepository,
            UserClient userClient,
            PhotoStorageService photoStorageService,
            AnnonceProducer annonceProducer) {

        this.annonceRepository = annonceRepository;
        this.userClient = userClient;
        this.photoStorageService = photoStorageService;
        this.annonceProducer = annonceProducer;
    }

    // Ajouter une annonce avec notification asynchrone
    public Annonce ajouterAnnonce(
            Annonce annonce,
            List<MultipartFile> photos) {

        if (annonce.getIdPublieur() == null) {
            throw new RuntimeException(
                    "L'identifiant du publieur est obligatoire."
            );
        }

        // 1. Communication synchrone avec MS1
        UserResponse user = userClient.findById(
                annonce.getIdPublieur()
        );

        // 2. Récupérer automatiquement le nom du publieur
        annonce.setNomPublieur(
                user.firstName() + " " + user.lastName()
        );

        // 3. Statut par défaut
        annonce.setStatut(StatutAnnonce.NON_RECUPERE);

        // 4. Enregistrer l'annonce
        Annonce annonceEnregistree =
                annonceRepository.save(annonce);

        // 5. Enregistrer les photos
        List<String> chemins = photoStorageService.enregistrerPhotos(
                annonceEnregistree.getIdAnnonce(),
                photos
        );

        annonceEnregistree.setPhotos(chemins);

        // 6. Sauvegarder les chemins des photos
        annonceEnregistree =
                annonceRepository.save(annonceEnregistree);

        // 7. Récupérer les étudiants sauf le publieur
        List<String> destinataires = recupererDestinataires();

        // 8. Publier l'événement RabbitMQ
        if (!destinataires.isEmpty()) {
            annonceProducer.publierAnnonce(
                    annonceEnregistree,
                    destinataires
            );
        }

        return annonceEnregistree;
    }

    // Récupérer tous les étudiants sauf le publieur
    private List<String> recupererDestinataires(){

        System.out.println("Appel de MS1 pour recuperer les utilisateurs...");

        List<UserResponse> utilisateurs = userClient.findAll();

        System.out.println(" UTILISATEURS DE MS1 ");

        utilisateurs.forEach(user ->
                System.out.println(
                        "ID : " + user.id()
                                + " | ROLE : " + user.role()
                )
        );

        return utilisateurs.stream()
                .filter(user -> user.id() != null)
                .filter(user ->
                        "STUDENT".equalsIgnoreCase(
                                String.valueOf(user.role())
                        )
                                ||
                                "ADMIN".equalsIgnoreCase(
                                        String.valueOf(user.role())
                                )
                )
                .map(user -> String.valueOf(user.id()))
                .toList();
    }

    // Afficher toutes les annonces
    public List<Annonce> afficherAnnonces() {
        return annonceRepository.findAll();
    }

    // Rechercher une annonce par son identifiant
    public Annonce chercherAnnonce(Integer id) {
        return annonceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Annonce introuvable avec id : " + id
                        ));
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
        annonceExistante.setDatePublication(
                nouvelleAnnonce.getDatePublication()
        );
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
