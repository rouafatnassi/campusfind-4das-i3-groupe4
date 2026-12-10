package study_community_service.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import study_community_service.api.Requests.*;
import study_community_service.domain.ParticipationSeance;
import study_community_service.service.ActorContext;
import study_community_service.service.SeanceService;
import java.util.List;

/**
 * API REST : seances de revision et participations.
 */
@RestController
@RequestMapping("/api/community/sessions")
@Tag(name = "Seances de revision", description = "Seances et participations")
public class SeanceController {

    private final SeanceService service;
    private final ActorContext actors;

    public SeanceController(SeanceService service, ActorContext actors) {
        this.service = service;
        this.actors = actors;
    }

    // ===================== SEANCES =====================

    @GetMapping
    @Operation(summary = "Lister les seances d'un groupe")
    public List<SeanceVue> list(@RequestParam Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.lister(groupId, actors.fromHeader(id));
    }

    @GetMapping("/mine")
    @Operation(summary = "Mes seances : seances de tous les groupes dont je suis membre")
    public List<SeanceVue> mine(@RequestHeader("X-Student-Id") String id) {
        return service.mesSeances(actors.fromHeader(id));
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Consulter une seance")
    public SeanceVue get(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.voir(sessionId, actors.fromHeader(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une seance (sur campus : reservation de salle via OpenFeign vers MS2)")
    public SeanceVue create(@RequestHeader("X-Student-Id") String id,
                            @Valid @RequestBody SeanceCreate request) {
        return service.creer(request, actors.fromHeader(id));
    }

    @PutMapping("/{sessionId}")
    @Operation(summary = "Modifier une seance")
    public SeanceVue update(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id,
                            @Valid @RequestBody SeanceUpdate request) {
        return service.modifier(sessionId, request, actors.fromHeader(id));
    }

    @PostMapping("/{sessionId}/cancel")
    @Operation(summary = "Annuler une seance (annuler() du diagramme)")
    public SeanceVue cancel(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.annuler(sessionId, actors.fromHeader(id));
    }

    @PostMapping("/{sessionId}/complete")
    @Operation(summary = "Marquer une seance comme terminee (COMPLETED)")
    public SeanceVue complete(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.terminer(sessionId, actors.fromHeader(id));
    }

    @DeleteMapping("/{sessionId}")
    @Operation(summary = "Supprimer definitivement une seance")
    public ResponseEntity<Void> delete(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        service.supprimer(sessionId, actors.fromHeader(id));
        return ResponseEntity.noContent().build();
    }

    // ===================== PARTICIPATIONS =====================

    @PostMapping("/{sessionId}/join")
    @Operation(summary = "S'inscrire a une seance")
    public ParticipationSeance join(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.rejoindre(sessionId, actors.fromHeader(id));
    }

    @PostMapping("/{sessionId}/leave")
    @Operation(summary = "Se desinscrire (annuler() de ParticipationSeance)")
    public ParticipationSeance leave(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.quitter(sessionId, actors.fromHeader(id));
    }

    @GetMapping("/{sessionId}/participants")
    @Operation(summary = "Lister les participants")
    public List<ParticipationSeance> participants(@PathVariable Long sessionId,
                                                  @RequestHeader("X-Student-Id") String id) {
        return service.participants(sessionId, actors.fromHeader(id));
    }

    @PutMapping("/{sessionId}/participants/{participationId}/presence")
    @Operation(summary = "Noter la presence d'un participant (PRESENT / ABSENT)")
    public ParticipationSeance presence(@PathVariable Long sessionId, @PathVariable Long participationId,
                                        @RequestHeader("X-Student-Id") String id,
                                        @Valid @RequestBody PresenceUpdate request) {
        return service.marquerPresence(sessionId, participationId, request.statut(), actors.fromHeader(id));
    }
}
