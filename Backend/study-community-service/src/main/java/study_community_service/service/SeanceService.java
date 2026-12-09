package study_community_service.service;

import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study_community_service.api.ApiException;
import study_community_service.api.Requests.*;
import study_community_service.domain.*;
import study_community_service.integration.RoomReservationClient;
import study_community_service.integration.CommunityEvents;
import study_community_service.repository.*;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SeanceService {
    private final SeanceRepository seances;
    private final ParticipationRepository participations;
    private final CommunityService community;
    private final RoomReservationClient reservations;
    private final CommunityEvents events;
    private final boolean checkAvailability;

    public SeanceService(SeanceRepository seances, ParticipationRepository participations,
            CommunityService community, RoomReservationClient reservations, CommunityEvents events,
            @Value("${community.reservations.check-availability:false}") boolean checkAvailability) {
        this.seances = seances; this.participations = participations;
        this.community = community; this.reservations = reservations;
        this.events = events; this.checkAvailability = checkAvailability;
    }

    @Transactional(readOnly = true)
    public List<SeanceVue> lister(Long groupId, String actor) {
        community.actif(groupId, actor);
        return seances.findByGroupeIdOrderByDebutAsc(groupId).stream().map(s -> vue(s, actor)).toList();
    }

    @Transactional(readOnly = true)
    public SeanceVue voir(Long id, String actor) {
        SeanceRevision s = seance(id); community.actif(s.getGroupeId(), actor); return vue(s, actor);
    }

    @Transactional
    public SeanceVue creer(SeanceCreate input, String actor) {
        GroupeEtude g = community.groupe(input.groupeId()); community.act(g);
        community.actif(g.getId(), actor);
        if (!input.debut().isAfter(LocalDateTime.now().plusMinutes(4)))
            CommunityService.conflict("La séance doit commencer dans le futur.");
        if (!input.fin().isAfter(input.debut()))
            CommunityService.conflict("L'heure de fin doit être après le début.");
        if (input.capaciteMax() > g.getCapaciteMax())
            CommunityService.conflict("La capacité de la séance dépasse celle du groupe.");
        boolean physique = input.mode() != ModeSeance.EN_LIGNE;
        boolean visio = input.mode() != ModeSeance.PRESENTIEL;
        if (physique && input.espaceId() == null)
            CommunityService.conflict("Un espace doit être sélectionné pour une séance sur campus.");
        if (visio && (input.lienVisio() == null || input.lienVisio().isBlank()))
            CommunityService.conflict("Un lien de visioconférence est obligatoire.");

        if (physique && checkAvailability) {
            try {
                var answer = reservations.availability(input.espaceId(), input.debut(), input.fin());
                if (answer == null || !answer.disponible())
                    CommunityService.conflict("La salle n'est pas disponible.");
            } catch (FeignException e) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Le Room Reservation Service est inaccessible. Réessaie plus tard.");
            }
        }

        SeanceRevision s = new SeanceRevision();
        s.setGroupeId(g.getId()); s.setOrganisateurId(actor);
        s.setTitre(input.titre().trim()); s.setDescription(input.description());
        s.setDebut(input.debut()); s.setFin(input.fin()); s.setMode(input.mode());
        s.setEspaceId(input.espaceId()); s.setLienVisio(input.lienVisio());
        s.setCapaciteMax(input.capaciteMax());
        // Une disponibilité n'est PAS une réservation ! Confirmation après intégration S6.
        s.setStatut(physique ? StatutSeance.PENDING_ROOM : StatutSeance.CONFIRMED);
        seances.saveAndFlush(s);
        ParticipationSeance p = new ParticipationSeance(); p.setSeanceId(s.getId());
        p.setEtudiantId(actor); participations.save(p);
        events.publish("session.created", actor, s.getId());
        return vue(s, actor);
    }

    @Transactional
    public ParticipationSeance rejoindre(Long id, String actor) {
        SeanceRevision s = seances.verrouiller(id).orElseThrow(() -> CommunityService.notFound("Séance introuvable."));
        community.actif(s.getGroupeId(), actor);
        if (s.getStatut() != StatutSeance.CONFIRMED)
            CommunityService.conflict("Cette séance n'est pas encore confirmée.");
        if (!s.getDebut().isAfter(LocalDateTime.now()))
            CommunityService.conflict("La séance a déjà commencé.");
        var old = participations.findBySeanceIdAndEtudiantId(id, actor);
        if (old.isPresent() && old.get().getStatut() != StatutParticipation.ANNULE)
            CommunityService.conflict("Tu es déjà inscrit(e) à cette séance.");
        if (participations.countBySeanceIdAndStatut(id, StatutParticipation.INSCRIT) >= s.getCapaciteMax())
            CommunityService.conflict("La séance est complète.");
        ParticipationSeance p = old.orElseGet(ParticipationSeance::new);
        if (p.getId() == null) { p.setEtudiantId(actor); p.setSeanceId(id); }
        else p.inscrire();
        participations.save(p);
        events.publish("session.joined", s.getOrganisateurId(), id);
        return p;
    }

    @Transactional
    public ParticipationSeance quitter(Long id, String actor) {
        SeanceRevision s = seance(id); community.actif(s.getGroupeId(), actor);
        ParticipationSeance p = participations.findBySeanceIdAndEtudiantId(id, actor)
                .orElseThrow(() -> CommunityService.notFound("Tu n'es pas inscrit(e)."));
        if (p.getStatut() != StatutParticipation.INSCRIT)
            CommunityService.conflict("Cette inscription n'est pas active.");
        p.annuler(); return p;
    }

    @Transactional
    public SeanceVue annuler(Long id, String actor) {
        SeanceRevision s = seance(id);
        if (!s.getOrganisateurId().equals(actor)) community.verifierModerateur(s.getGroupeId(), actor);
        if (s.getStatut() == StatutSeance.COMPLETED || s.getStatut() == StatutSeance.CANCELLED)
            CommunityService.conflict("Impossible d'annuler cette séance.");
        s.annuler();
        events.publish("session.cancelled", actor, id);
        return vue(s, actor);
    }

    @Transactional(readOnly = true)
    public List<ParticipationSeance> participants(Long id, String actor) {
        SeanceRevision s = seance(id); community.actif(s.getGroupeId(), actor);
        return participations.findBySeanceIdOrderByInscritLeAsc(id);
    }

    private SeanceVue vue(SeanceRevision s, String actor) {
        var me = participations.findBySeanceIdAndEtudiantId(s.getId(), actor);
        return new SeanceVue(s, participations.countBySeanceIdAndStatut(s.getId(), StatutParticipation.INSCRIT),
                me.map(p -> p.getStatut().name()).orElse(null));
    }

    private SeanceRevision seance(Long id) {
        return seances.findById(id).orElseThrow(() -> CommunityService.notFound("Séance introuvable."));
    }
}
