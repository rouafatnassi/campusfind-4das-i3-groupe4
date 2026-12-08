
package lostfoundservice.service;

import lostfoundservice.entity.Annonce;
import lostfoundservice.repository.AnnonceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserDTO;
import lostfoundservice.producer.AnnonceProducer;
@Service
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final UserClient userClient ;
    private final AnnonceProducer annonceProducer;
    public AnnonceService(
            AnnonceRepository annonceRepository,
            UserClient userClient,
            AnnonceProducer annonceProducer) {

        this.annonceRepository = annonceRepository;
        this.userClient = userClient;
        this.annonceProducer = annonceProducer;
    }

    // Ajouter une annonce
    public Annonce ajouterAnnonce(Annonce annonce) {

        // Vérifier que l'identifiant du publieur est fourni
        if (annonce.getIdPublieur() == null) {
            throw new RuntimeException("L'identifiant du publieur est obligatoire.");
        }

        // Récupérer les informations de l'utilisateur
        UserDTO utilisateur = userClient.findById(annonce.getIdPublieur());

        // Construire le nom complet du publieur
        String nomComplet = utilisateur.prenom() + " " + utilisateur.nom();

        // Affecter automatiquement le nom du publieur
        annonce.setNomPublieur(nomComplet);

        // Enregistrer l'annonce
        Annonce annonceEnregistree = annonceRepository.save(annonce);

        // Construire le message
        String message = "Nouvelle annonce disponible : "
                + annonceEnregistree.getTitre();

        // Envoyer le message à RabbitMQ
        annonceProducer.envoyerNotification(message);

        return annonceEnregistree;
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
