
package lostfoundservice.service;

import lostfoundservice.entity.Annonce;
import lostfoundservice.entity.Message;
import lostfoundservice.enumeration.StatutAnnonce;
import lostfoundservice.repository.AnnonceRepository;
import lostfoundservice.repository.MessageRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserDTO;
@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final AnnonceRepository annonceRepository;
    private final UserClient userClient;
    public MessageService(MessageRepository messageRepository,
                          AnnonceRepository annonceRepository,UserClient userClient) {
        this.messageRepository = messageRepository;
        this.annonceRepository = annonceRepository;
        this.userClient = userClient;
    }

    // Ajouter un message sous une annonce
    public Message ajouterMessage(Integer idAnnonce, Message message) {

        // Vérifier que l'identifiant de l'expéditeur est fourni
        if (message.getIdExpediteur() == null) {
            throw new RuntimeException("L'identifiant de l'expéditeur est obligatoire.");
        }

        // Rechercher l'annonce
        Annonce annonce = annonceRepository.findById(idAnnonce)
                .orElseThrow(() ->
                        new RuntimeException("Annonce introuvable avec id : " + idAnnonce));

        // Vérifier si l'annonce est clôturée
        if (annonce.getStatut() == StatutAnnonce.RECUPERE) {
            throw new RuntimeException(
                    "Impossible d'ajouter un message : cette annonce est clôturée."
            );
        }

        // Récupérer les informations de l'expéditeur depuis User Management
        UserDTO utilisateur = userClient.findById(message.getIdExpediteur());

        // Construire le nom complet de l'expéditeur
        String nomComplet = utilisateur.prenom() + " " + utilisateur.nom();

        // Affecter automatiquement les informations du message
        message.setNomExpediteur(nomComplet);
        message.setAnnonce(annonce);
        message.setDateEnvoi(LocalDateTime.now());

        return messageRepository.save(message);
    }

    // Afficher tous les messages
    public List<Message> afficherMessages() {
        return messageRepository.findAll();
    }

    // Afficher les messages d'une annonce
    public List<Message> afficherMessagesParAnnonce(Integer idAnnonce) {

        Annonce annonce = annonceRepository.findById(idAnnonce)
                .orElseThrow(() ->
                        new RuntimeException("Annonce introuvable avec id : " + idAnnonce));

        return messageRepository.findByAnnonce_IdAnnonce(idAnnonce);
    }

    // Rechercher un message par son identifiant
    public Message chercherMessage(Integer id) {
        return messageRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Message introuvable avec id : " + id));
    }

    // Modifier le contenu d'un message
    public Message modifierMessage(Integer id, Message nouveauMessage) {

        Message messageExistant = chercherMessage(id);

        messageExistant.setContenu(nouveauMessage.getContenu());

        return messageRepository.save(messageExistant);
    }

    // Supprimer un message
    public void supprimerMessage(Integer id) {

        Message message = chercherMessage(id);

        messageRepository.delete(message);
    }
}
