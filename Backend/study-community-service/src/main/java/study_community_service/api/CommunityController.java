package study_community_service.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import study_community_service.api.Requests.*;
import study_community_service.domain.*;
import study_community_service.dto.MembreProfil;
import study_community_service.service.ActorContext;
import study_community_service.service.CommunityService;
import java.util.List;

/**
 * API REST : matieres, groupes d'etude, adhesions et messages.
 * L'entete X-Student-Id identifie l'etudiant tant que Keycloak (S8) n'est pas integre.
 */
@RestController
@RequestMapping("/api/community")
@Tag(name = "Study Community", description = "Matieres, groupes d'etude, membres et messages")
public class CommunityController {

    private final CommunityService service;
    private final ActorContext actors;

    public CommunityController(CommunityService service, ActorContext actors) {
        this.service = service;
        this.actors = actors;
    }

    private String actor(String id) { return actors.fromHeader(id); }

    // ===================== MATIERES =====================

    @GetMapping("/subjects")
    @Operation(summary = "Lister les matieres (actives par defaut, toutes avec ?all=true)")
    public List<Matiere> subjects(@RequestParam(defaultValue = "false") boolean all) {
        return service.matieres(all);
    }

    @GetMapping("/subjects/{id}")
    @Operation(summary = "Consulter une matiere")
    public Matiere subject(@PathVariable Long id) {
        return service.matiere(id);
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une matiere")
    public Matiere createSubject(@RequestHeader("X-Student-Id") String id,
                                 @Valid @RequestBody MatiereCreate request) {
        actor(id); // a reserver au role ADMIN avec Keycloak (S8)
        return service.ajouterMatiere(request);
    }

    @PutMapping("/subjects/{subjectId}")
    @Operation(summary = "Modifier une matiere")
    public Matiere updateSubject(@PathVariable Long subjectId, @RequestHeader("X-Student-Id") String id,
                                 @Valid @RequestBody MatiereCreate request) {
        actor(id);
        return service.modifierMatiere(subjectId, request);
    }

    @PostMapping("/subjects/{subjectId}/deactivate")
    @Operation(summary = "Desactiver une matiere (desactiver() du diagramme)")
    public Matiere deactivateSubject(@PathVariable Long subjectId, @RequestHeader("X-Student-Id") String id) {
        actor(id);
        return service.desactiverMatiere(subjectId);
    }

    @PostMapping("/subjects/{subjectId}/activate")
    @Operation(summary = "Reactiver une matiere")
    public Matiere activateSubject(@PathVariable Long subjectId, @RequestHeader("X-Student-Id") String id) {
        actor(id);
        return service.activerMatiere(subjectId);
    }

    @DeleteMapping("/subjects/{subjectId}")
    @Operation(summary = "Supprimer une matiere non utilisee")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long subjectId, @RequestHeader("X-Student-Id") String id) {
        actor(id);
        service.supprimerMatiere(subjectId);
        return ResponseEntity.noContent().build();
    }

    // ===================== GROUPES =====================

    @GetMapping("/groups")
    @Operation(summary = "Lister les groupes (actifs ; archives aussi avec ?archives=true)")
    public List<GroupeVue> list(@RequestHeader("X-Student-Id") String id,
                                @RequestParam(required = false) String search,
                                @RequestParam(required = false) Long matiereId,
                                @RequestParam(defaultValue = "false") boolean archives) {
        return service.lister(actor(id), search, matiereId, archives);
    }

    @GetMapping("/groups/{groupId}")
    @Operation(summary = "Consulter un groupe")
    public GroupeVue group(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.voir(groupId, actor(id));
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un groupe (le createur devient PROPRIETAIRE)")
    public GroupeVue create(@RequestHeader("X-Student-Id") String id,
                            @Valid @RequestBody GroupeCreate request) {
        return service.creer(request, actor(id));
    }

    @PutMapping("/groups/{groupId}")
    @Operation(summary = "Modifier un groupe (proprietaire)")
    public GroupeVue update(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id,
                            @Valid @RequestBody GroupeUpdate request) {
        return service.modifier(groupId, request, actor(id));
    }

    @PostMapping("/groups/{groupId}/archive")
    @Operation(summary = "Archiver un groupe (archiver() du diagramme)")
    public GroupeVue archive(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.archiver(groupId, actor(id));
    }

    @DeleteMapping("/groups/{groupId}")
    @Operation(summary = "Supprimer definitivement un groupe et ses donnees (proprietaire)")
    public ResponseEntity<Void> deleteGroup(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        service.supprimerGroupe(groupId, actor(id));
        return ResponseEntity.noContent().build();
    }

    // ===================== ADHESIONS =====================

    @PostMapping("/groups/{groupId}/join")
    @Operation(summary = "Rejoindre un groupe (PUBLIC : immediat, PRIVE : demande EN_ATTENTE)")
    public AdhesionGroupe join(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.rejoindre(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/leave")
    @Operation(summary = "Quitter un groupe (quitter() du diagramme)")
    public AdhesionGroupe leave(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.quitter(groupId, actor(id));
    }

    @GetMapping("/groups/{groupId}/members")
    @Operation(summary = "Lister les adhesions du groupe")
    public List<AdhesionGroupe> members(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.membres(groupId, actor(id));
    }

    @GetMapping("/groups/{groupId}/members/{membershipId}")
    @Operation(summary = "Consulter une adhesion")
    public AdhesionGroupe member(@PathVariable Long groupId, @PathVariable Long membershipId,
                                 @RequestHeader("X-Student-Id") String id) {
        return service.membre(groupId, membershipId, actor(id));
    }

    @GetMapping("/groups/{groupId}/members/{membershipId}/profile")
    @Operation(summary = "Profil d'un membre recupere chez MS1 User Management (OpenFeign)")
    public MembreProfil memberProfile(@PathVariable Long groupId, @PathVariable Long membershipId,
                                      @RequestHeader("X-Student-Id") String id) {
        return service.profilMembre(groupId, membershipId, actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/decision")
    @Operation(summary = "Accepter ou refuser une demande (accepter() du diagramme)")
    public AdhesionGroupe decide(@PathVariable Long groupId, @PathVariable Long membershipId,
                                 @RequestHeader("X-Student-Id") String id,
                                 @Valid @RequestBody AdhesionDecision request) {
        return service.decider(groupId, membershipId, request.accepter(), actor(id));
    }

    @PutMapping("/groups/{groupId}/members/{membershipId}/role")
    @Operation(summary = "Changer le role d'un membre (MODERATEUR / MEMBRE)")
    public AdhesionGroupe role(@PathVariable Long groupId, @PathVariable Long membershipId,
                               @RequestHeader("X-Student-Id") String id,
                               @Valid @RequestBody RoleChange request) {
        return service.changerRole(groupId, membershipId, request.role(), actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/transfer")
    @Operation(summary = "Transferer la propriete du groupe")
    public AdhesionGroupe transfer(@PathVariable Long groupId, @PathVariable Long membershipId,
                                   @RequestHeader("X-Student-Id") String id) {
        return service.transferer(groupId, membershipId, actor(id));
    }

    @PostMapping("/groups/{groupId}/members/{membershipId}/remove")
    @Operation(summary = "Exclure un membre (statut EXCLUE)")
    public AdhesionGroupe remove(@PathVariable Long groupId, @PathVariable Long membershipId,
                                 @RequestHeader("X-Student-Id") String id) {
        return service.exclure(groupId, membershipId, actor(id));
    }

    // ===================== MESSAGES =====================

    @GetMapping("/groups/{groupId}/messages")
    @Operation(summary = "Lister les messages du groupe")
    public List<MessageGroupe> messages(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.messages(groupId, actor(id));
    }

    @PostMapping("/groups/{groupId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer un message dans le groupe")
    public MessageGroupe send(@PathVariable Long groupId, @RequestHeader("X-Student-Id") String id,
                              @Valid @RequestBody MessageCreate request) {
        return service.envoyer(groupId, actor(id), request);
    }

    @GetMapping("/messages/{messageId}")
    @Operation(summary = "Consulter un message")
    public MessageGroupe message(@PathVariable Long messageId, @RequestHeader("X-Student-Id") String id) {
        return service.lireMessage(messageId, actor(id));
    }

    @PutMapping("/messages/{messageId}")
    @Operation(summary = "Modifier son message (modifier() du diagramme)")
    public MessageGroupe edit(@PathVariable Long messageId, @RequestHeader("X-Student-Id") String id,
                              @Valid @RequestBody MessageCreate request) {
        return service.editerMessage(messageId, actor(id), request);
    }

    @DeleteMapping("/messages/{messageId}")
    @Operation(summary = "Supprimer un message (supprimer() du diagramme)")
    public ResponseEntity<Void> delete(@PathVariable Long messageId, @RequestHeader("X-Student-Id") String id) {
        service.supprimerMessage(messageId, actor(id));
        return ResponseEntity.noContent().build();
    }
}
