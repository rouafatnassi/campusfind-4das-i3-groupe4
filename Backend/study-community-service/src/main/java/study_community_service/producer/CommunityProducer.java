package study_community_service.producer;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import study_community_service.config.RabbitMQConfig;
import study_community_service.dto.NotificationMessage;

import java.time.Instant;
import java.util.UUID;

/**
 * Producteur RabbitMQ du Study Community Service (meme structure que JobProducer du TP).
 *
 * @Service       : permet a Spring d'injecter CommunityProducer dans les services metier.
 * RabbitTemplate : composant Spring AMQP qui publie les messages.
 */
@Service
public class CommunityProducer {

    private final RabbitTemplate rabbitTemplate;

    public CommunityProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publie une notification pour un etudiant.
     *
     * @param type          type d'evenement, ex. "session.created"
     * @param destinataire  identifiant de l'etudiant qui doit recevoir la notification
     * @param ressourceId   id du groupe / de la seance / du message concerne
     * @param texte         texte lisible affiche par le Notification Service
     */
    public void envoyerNotification(String type, String destinataire, Long ressourceId, String texte) {
        NotificationMessage message = new NotificationMessage(
                UUID.randomUUID().toString(),
                "community." + type,
                "study-community-service",
                destinataire,
                titre(type),
                texte,
                ressourceId,
                Instant.now().toString()
        );
        try {
            // Exchange par defaut : la routing key est le nom de la queue (comme dans le TP)
            rabbitTemplate.convertAndSend(RabbitMQConfig.NOTIFICATION_QUEUE, message);
            System.out.println("Notification envoyee a RabbitMQ : " + message.eventType()
                    + " -> " + destinataire + " : " + texte);
        } catch (AmqpException e) {
            // Si RabbitMQ est arrete, l'operation metier (CRUD) ne doit pas echouer.
            System.out.println("RabbitMQ indisponible, notification non envoyee : " + e.getMessage());
        }
    }

    private String titre(String type) {
        return switch (type) {
            case "group.member-joined" -> "Nouveau membre dans votre groupe";
            case "group.join-requested" -> "Nouvelle demande d'adhesion";
            case "group.join-approved" -> "Demande d'adhesion acceptee";
            case "group.join-rejected" -> "Demande d'adhesion refusee";
            case "group.member-removed" -> "Vous avez ete retire d'un groupe";
            case "group.archived" -> "Groupe archive";
            case "group.deleted" -> "Groupe supprime";
            case "message.created" -> "Nouveau message dans votre groupe";
            case "session.created" -> "Nouvelle seance de revision";
            case "session.updated" -> "Seance de revision modifiee";
            case "session.joined" -> "Nouvelle inscription a votre seance";
            case "session.cancelled" -> "Seance de revision annulee";
            default -> "Activite Study Community";
        };
    }
}
