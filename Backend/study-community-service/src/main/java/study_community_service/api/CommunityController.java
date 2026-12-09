package study_community_service.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import study_community_service.api.Requests.*;
import study_community_service.domain.*;
import study_community_service.service.ActorContext;
import study_community_service.service.CommunityService;
import java.util.List;

@RestController
@RequestMapping("/api/community")
public class CommunityController {
    private final CommunityService service;
    private final ActorContext actors;
    public CommunityController(CommunityService service, ActorContext actors) {
        this.service = service; this.actors = actors;
    }

    private String actor(String id) { return actors.fromHeader(id); }

    @GetMapping("/subjects")
    public List<Matiere> subjects() { return service.matieres(); }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public Matiere subject(@RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody MatiereCreate request) {
        actor(id); // La création de matières doit être réservée aux admins avec Keycloak (S8).
        return service.ajouterMatiere(request);
    }

    @GetMapping("/groups")
    public List<GroupeVue> list(@RequestHeader("X-Student-Id") String id,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long matiereId) {
        return service.lister(actor(id), search, matiereId);
    }

    @GetMapping("/groups/{groupId}")
    public GroupeVue group(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.voir(groupId, actor(id));
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupeVue create(@RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody GroupeCreate request) { return service.creer(request, actor(id)); }

    @PutMapping("/groups/{groupId}")
    public GroupeVue update(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody GroupeUpdate request) { return service.modifier(groupId, request, actor(id)); }

    @PostMapping("/groups/{groupId}/archive")
    public GroupeVue archive(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.archiver(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/join")
    public AdhesionGroupe join(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.rejoindre(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/leave")
    public AdhesionGroupe leave(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.quitter(groupId, actor(id));
    }

    @GetMapping("/groups/{groupId}/members")
    public List<AdhesionGroupe> members(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.membres(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/decision")
    public AdhesionGroupe decide(@PathVariable Long groupId, @PathVariable Long membershipId,
            @RequestHeader("X-Student-Id") String id, @Valid @RequestBody AdhesionDecision request) {
        return service.decider(groupId, membershipId, request.accepter(), actor(id));
    }

    @PutMapping("/groups/{groupId}/members/{membershipId}/role")
    public AdhesionGroupe role(@PathVariable Long groupId, @PathVariable Long membershipId,
            @RequestHeader("X-Student-Id") String id, @Valid @RequestBody RoleChange request) {
        return service.changerRole(groupId, membershipId, request.role(), actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/transfer")
    public AdhesionGroupe transfer(@PathVariable Long groupId, @PathVariable Long membershipId,
            @RequestHeader("X-Student-Id") String id) {
        return service.transferer(groupId, membershipId, actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/remove")
    public AdhesionGroupe remove(@PathVariable Long groupId, @PathVariable Long membershipId,
            @RequestHeader("X-Student-Id") String id) {
        return service.exclure(groupId, membershipId, actor(id));
    }

    @GetMapping("/groups/{groupId}/messages")
    public List<MessageGroupe> messages(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.messages(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageGroupe send(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody MessageCreate request) { return service.envoyer(groupId, actor(id), request); }

    @PutMapping("/messages/{messageId}")
    public MessageGroupe edit(@PathVariable Long messageId, @RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody MessageCreate request) { return service.editerMessage(messageId, actor(id), request); }

    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<Void> delete(@PathVariable Long messageId, @RequestHeader("X-Student-Id") String id) {
        service.supprimerMessage(messageId, actor(id)); return ResponseEntity.noContent().build();
    }
}
