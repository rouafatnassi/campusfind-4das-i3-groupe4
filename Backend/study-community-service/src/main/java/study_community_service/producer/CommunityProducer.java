package study_community_service.producer;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import study_community_service.config.RabbitMQConfig;
import study_community_service.dto.CommunityEvent;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Producteur RabbitMQ du Study Community Service (meme structure que JobProducer du TP).
 *
 * Un seul evenement est publie par action, avec la liste de ses destinataires :
 * c'est le Notification Service (MS7) qui cree une notification par destinataire.
 */
@Service
public class CommunityProducer {

    public static final String SOURCE = "study-community-service";

    /** Actions importantes : affichees en evidence par le frontend. */
    private static final Set<String> IMPORTANTES = Set.of(
            "session.cancelled", "group.member-removed", "group.join-rejected", "group.deleted");

    private final RabbitTemplate rabbitTemplate;

    public CommunityProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Notification pour un seul etudiant. */
    public void envoyerNotification(String action, String destinataire, Long groupeId, String texte) {
        publier(action, List.of(destinataire), groupeId, texte);
    }

    /**
     * Publie un evenement dans l'exchange community.events.
     *
     * @param action       detail de l'action, ex. "session.created"
     * @param destinataires ids des etudiants a prevenir
     * @param groupeId     groupe concerne (le frontend ouvre ce groupe au clic)
     * @param texte        texte lisible de la notification
     */
    public void publier(String action, Collection<String> destinataires, Long groupeId, String texte) {
        List<String> ids = destinataires.stream().distinct().toList();
        if (ids.isEmpty()) {
            return; // personne a prevenir
        }
        boolean annulation = "session.cancelled".equals(action);
        CommunityEvent event = new CommunityEvent(
                UUID.randomUUID().toString(),
                SOURCE,
                annulation ? "GroupSessionCancelled" : "NewGroupActivity",
                Instant.now().toString(),
                ids,
                new CommunityEvent.Payload(
                        action,
                        titre(action),
                        texte,
                        IMPORTANTES.contains(action) ? "IMPORTANTE" : "NORMALE",
                        "GROUPE",
                        groupeId == null ? null : String.valueOf(groupeId)));
        String cle = annulation ? RabbitMQConfig.CLE_SEANCE_ANNULEE : RabbitMQConfig.CLE_ACTIVITE;
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, cle, event);
            System.out.println("Evenement publie : " + event.eventType() + " (" + action + ") -> "
                    + ids + " : " + texte);
        } catch (AmqpException e) {
            // Si RabbitMQ est arrete, l'operation metier (CRUD) ne doit pas echouer.
            System.out.println("RabbitMQ indisponible, notification non envoyee : " + e.getMessage());
        }
    }

    private String titre(String action) {
        return switch (action) {
            case "group.member-joined" -> "Nouveau membre dans votre groupe";
            case "group.join-requested" -> "Nouvelle demande d'adhésion";
            case "group.join-approved" -> "Demande d'adhésion acceptée";
            case "group.join-rejected" -> "Demande d'adhésion refusée";
            case "group.member-removed" -> "Vous avez été retiré d'un groupe";
            case "group.archived" -> "Groupe archivé";
            case "group.deleted" -> "Groupe supprimé";
            case "message.created" -> "Nouveau message dans votre groupe";
            case "session.created" -> "Nouvelle séance de révision";
            case "session.updated" -> "Séance de révision modifiée";
            case "session.joined" -> "Nouvelle inscription à votre séance";
            case "session.cancelled" -> "Séance de révision annulée";
            default -> "Activité Study Community";
        };
    }
}
