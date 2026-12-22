
package lostfoundservice.controller;

import lostfoundservice.entity.Message;
import lostfoundservice.service.MessageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(
        name = "Messages",
        description = "Gestion des messages associés aux annonces"
)
@RequestMapping("/api/messages")
@CrossOrigin(origins = "*")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // ajouter un message sous une annonce
    @Operation(summary = "Ajouter un message à une annonce")
    @PostMapping("/annonce/{idAnnonce}")
    public Message ajouterMessage(
            @PathVariable Integer idAnnonce,
            @RequestBody Message message) {
        return messageService.ajouterMessage(idAnnonce, message);
    }

    // afficher tous les messages
    @Operation(summary = "Afficher tous les messages")
    @GetMapping
    public List<Message> afficherMessages() {
        return messageService.afficherMessages();
    }

    // afficher les messages d'une annonce
    @Operation(summary = "Afficher les messages d'une annonce")
    @GetMapping("/annonce/{idAnnonce}")
    public List<Message> afficherMessagesParAnnonce(
            @PathVariable Integer idAnnonce) {
        return messageService.afficherMessagesParAnnonce(idAnnonce);
    }

    // rechercher un message par son id
    @Operation(summary = "Rechercher un message par son identifiant")
    @GetMapping("/{id}")
    public Message chercherMessage(@PathVariable Integer id) {
        return messageService.chercherMessage(id);
    }

    // modifier un message
    @Operation(summary = "Modifier un message")
    @PutMapping("/{id}")
    public Message modifierMessage(
            @PathVariable Integer id,
            @RequestBody Message message) {
        return messageService.modifierMessage(id, message);
    }

    // supprimer un message
    @Operation(summary = "Supprimer un message")
    @DeleteMapping("/{id}")
    public void supprimerMessage(@PathVariable Integer id) {
        messageService.supprimerMessage(id);
    }
}
