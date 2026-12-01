
package lostfoundservice.controller;

import lostfoundservice.entity.Message;
import lostfoundservice.service.MessageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@CrossOrigin(origins = "*")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // ajouter un message sous une annonce
    @PostMapping("/annonce/{idAnnonce}")
    public Message ajouterMessage(
            @PathVariable Integer idAnnonce,
            @RequestBody Message message) {
        return messageService.ajouterMessage(idAnnonce, message);
    }

    // afficher tous les messages
    @GetMapping
    public List<Message> afficherMessages() {
        return messageService.afficherMessages();
    }

    // afficher les messages d'une annonce
    @GetMapping("/annonce/{idAnnonce}")
    public List<Message> afficherMessagesParAnnonce(
            @PathVariable Integer idAnnonce) {
        return messageService.afficherMessagesParAnnonce(idAnnonce);
    }

    // rechercher un message par son id
    @GetMapping("/{id}")
    public Message chercherMessage(@PathVariable Integer id) {
        return messageService.chercherMessage(id);
    }

    // modifier un message
    @PutMapping("/{id}")
    public Message modifierMessage(
            @PathVariable Integer id,
            @RequestBody Message message) {
        return messageService.modifierMessage(id, message);
    }

    // supprimer un message
    @DeleteMapping("/{id}")
    public void supprimerMessage(@PathVariable Integer id) {
        messageService.supprimerMessage(id);
    }
}
