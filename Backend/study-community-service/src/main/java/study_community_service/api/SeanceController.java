package study_community_service.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import study_community_service.api.Requests.*;
import study_community_service.domain.ParticipationSeance;
import study_community_service.service.ActorContext;
import study_community_service.service.SeanceService;
import java.util.List;

@RestController
@RequestMapping("/api/community/sessions")
public class SeanceController {
    private final SeanceService service;
    private final ActorContext actors;
    public SeanceController(SeanceService service, ActorContext actors) {
        this.service = service; this.actors = actors;
    }

    @GetMapping
    public List<SeanceVue> list(@RequestParam Long groupId, @RequestHeader("X-Student-Id") String id) {
        return service.lister(groupId, actors.fromHeader(id));
    }

    @GetMapping("/{sessionId}")
    public SeanceVue get(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.voir(sessionId, actors.fromHeader(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SeanceVue create(@RequestHeader("X-Student-Id") String id,
            @Valid @RequestBody SeanceCreate request) { return service.creer(request, actors.fromHeader(id)); }

    @PostMapping("/{sessionId}/join")
    public ParticipationSeance join(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.rejoindre(sessionId, actors.fromHeader(id));
    }

    @PostMapping("/{sessionId}/leave")
    public ParticipationSeance leave(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.quitter(sessionId, actors.fromHeader(id));
    }

    @PostMapping("/{sessionId}/cancel")
    public SeanceVue cancel(@PathVariable Long sessionId, @RequestHeader("X-Student-Id") String id) {
        return service.annuler(sessionId, actors.fromHeader(id));
    }

    @GetMapping("/{sessionId}/participants")
    public List<ParticipationSeance> participants(@PathVariable Long sessionId,
            @RequestHeader("X-Student-Id") String id) { return service.participants(sessionId, actors.fromHeader(id)); }
}
