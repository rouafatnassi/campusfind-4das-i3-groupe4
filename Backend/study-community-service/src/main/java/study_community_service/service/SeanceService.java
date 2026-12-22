package study_community_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import study_community_service.api.Requests.*;
import study_community_service.client.RoomReservationClient;
import study_community_service.domain.*;
import study_community_service.dto.ReservationSalleRequest;
import study_community_service.dto.ReservationSalleResponse;
import study_community_service.producer.CommunityProducer;
import study_community_service.repository.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Logique metier : SeanceRevision et ParticipationSeance.
 */
@Service
public class SeanceService {

    /** Format des heures attendu par Room Reservation (LocalTime) : "14:00:00". */
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");
    /** Date lisible dans les notifications : "22/12 a 14:00". */
    private static final DateTimeFormatter DATE_TEXTE = DateTimeFormatter.ofPattern("dd/MM 'a' HH:mm");

    private final SeanceRepository seances;
    private final ParticipationRepository participations;
    private final AdhesionRepository adhesions;
    private final CommunityService community;
    private final RoomReservationClient reservations;
    private final CommunityProducer producer;
    private final boolean reservationsEnabled;

    public SeanceService(SeanceRepository seances,
                         ParticipationRepository participations,
                         AdhesionRepository adhesions,
                         CommunityService community,
                         RoomReservationClient reservations,
                         CommunityProducer producer,
                         @Value("${community.reservations.enabled:true}") boolean reservationsEnabled) {
        this.seances = seances;
        this.participations = participations;
        this.adhesions = adhesions;
        this.community = community;
        this.reservations = reservations;
        this.producer = producer;
        this.reservationsEnabled = reservationsEnabled;
    }

    // =========================================================
    // SEANCES : lecture
    // =========================================================

    @Transactional(readOnly = true)
    public List<SeanceVue> lister(Long groupId, String actor) {
        community.actif(groupId, actor);
        return seances.findByGroupeIdOrderByDebutAsc(groupId).stream().map(s -> vue(s, actor)).toList();
    }

    /** Toutes les seances des groupes dont l'etudiant est membre actif (page "Mes seances"). */
    @Transactional(readOnly = true)
    public List<SeanceVue> mesSeances(String actor) {
        List<Long> mesGroupes = adhesions.findByEtudiantIdAndStatut(actor, StatutAdhesion.ACTIVE)
                .stream().map(AdhesionGroupe::getGroupeId).toList();
        if (mesGroupes.isEmpty()) {
            return List.of();
        }
        return seances.findByGroupeIdInOrderByDebutAsc(mesGroupes).stream().map(s -> vue(s, actor)).toList();
    }

    @Transactional(readOnly = true)
    public SeanceVue voir(Long id, String actor) {
        SeanceRevision s = seance(id);
        community.actif(s.getGroupeId(), actor);
        return vue(s, actor);
    }

    // =========================================================
    // SEANCES : creation (avec appel OpenFeign vers MS2)
    // =========================================================

    @Transactional
    public SeanceVue creer(SeanceCreate input, String actor) {
        GroupeEtude g = community.groupe(input.groupeId());
        community.act(g);
        community.actif(g.getId(), actor);

        verifierCreneau(input.debut(), input.fin());
        if (input.capaciteMax() > g.getCapaciteMax()) {
            CommunityService.conflict("La capacite de la seance depasse celle du groupe.");
        }

        boolean physique = input.mode() != ModeSeance.EN_LIGNE;
        boolean visio = input.mode() != ModeSeance.PRESENTIEL;
        if (physique && input.espaceId() == null) {
            CommunityService.conflict("Un espace (salle) doit etre choisi pour une seance sur campus.");
        }
        if (visio && (input.lienVisio() == null || input.lienVisio().isBlank())) {
            CommunityService.conflict("Un lien de visioconference est obligatoire.");
        }

        SeanceRevision s = new SeanceRevision();
        s.setGroupeId(g.getId());
        s.setOrganisateurId(actor);
        s.setTitre(input.titre().trim());
        s.setDescription(input.description());
        s.setDebut(input.debut());
        s.setFin(input.fin());
        s.setMode(input.mode());
        s.setEspaceId(input.espaceId());
        s.setLienVisio(input.lienVisio());
        s.setCapaciteMax(input.capaciteMax());

        if (physique && !input.debut().toLocalDate().equals(input.fin().toLocalDate())) {
            CommunityService.conflict("Une seance sur campus doit commencer et finir le meme jour (reservation de salle).");
        }

        // La seance est d'abord enregistree pour obtenir son id (envoye a MS2 comme sessionId)
        s.setStatut(physique ? StatutSeance.PENDING_ROOM : StatutSeance.CONFIRMED);
        seances.saveAndFlush(s);

        if (physique && reservationsEnabled) {
            // Appel synchrone OpenFeign : POST /api/reservations sur room-reservation-service.
            // Si MS2 refuse (409 salle prise, 400 horaires / capacite, 404 salle inconnue) ou est arrete (503),
            // ApiErrors renvoie l'erreur au frontend et la transaction annule la creation de la seance.
            ReservationSalleResponse r = reservations.reserver(new ReservationSalleRequest(
                    actor,
                    input.debut().toLocalDate().toString(),
                    input.debut().toLocalTime().format(HEURE),
                    input.fin().toLocalTime().format(HEURE),
                    input.capaciteMax(),
                    String.valueOf(s.getId()),
                    String.valueOf(g.getId()),
                    input.espaceId()));
            if (r == null || r.id() == null || !"CONFIRMED".equalsIgnoreCase(r.status())) {
                CommunityService.conflict("La salle n'est pas disponible sur ce creneau.");
            }
            s.setReservationId(r.id());
            s.setStatut(StatutSeance.CONFIRMED);
        }
        // Sinon (community.reservations.enabled=false) : la seance reste PENDING_ROOM

        // L'organisateur est automatiquement inscrit.
        ParticipationSeance p = new ParticipationSeance();
        p.setSeanceId(s.getId());
        p.setEtudiantId(actor);
        participations.save(p);

        community.notifierMembres(g.getId(), actor, "session.created",
                community.nom(actor) + " a planifie la seance \"" + s.getTitre() + "\" le " + s.getDebut().format(DATE_TEXTE) + ".");
        return vue(s, actor);
    }

    // =========================================================
    // SEANCES : modification
    // =========================================================

    @Transactional
    public SeanceVue modifier(Long id, SeanceUpdate input, String actor) {
        SeanceRevision s = seances.verrouiller(id)
                .orElseThrow(() -> CommunityService.notFound("Seance introuvable."));
        verifierOrganisateurOuResponsable(s, actor);
        if (s.getStatut() == StatutSeance.CANCELLED || s.getStatut() == StatutSeance.COMPLETED) {
            CommunityService.conflict("Une seance annulee ou terminee ne peut plus etre modifiee.");
        }
        verifierCreneau(input.debut(), input.fin());

        boolean horaireChange = !input.debut().equals(s.getDebut()) || !input.fin().equals(s.getFin());
        if (horaireChange && s.getMode() != ModeSeance.EN_LIGNE) {
            CommunityService.conflict("La salle est reservee pour ce creneau : annule la seance "
                    + "et cree-en une nouvelle pour changer l'horaire.");
        }
        if (s.getMode() != ModeSeance.PRESENTIEL
                && (input.lienVisio() == null || input.lienVisio().isBlank())) {
            CommunityService.conflict("Un lien de visioconference est obligatoire.");
        }
        long inscrits = participations.countBySeanceIdAndStatut(id, StatutParticipation.INSCRIT);
        if (input.capaciteMax() < inscrits) {
            CommunityService.conflict("La capacite ne peut pas etre inferieure au nombre d'inscrits.");
        }
        if (input.capaciteMax() > community.groupe(s.getGroupeId()).getCapaciteMax()) {
            CommunityService.conflict("La capacite de la seance depasse celle du groupe.");
        }

        s.setTitre(input.titre().trim());
        s.setDescription(input.description());
        s.setDebut(input.debut());
        s.setFin(input.fin());
        s.setLienVisio(input.lienVisio());
        s.setCapaciteMax(input.capaciteMax());

        notifierInscrits(s, actor, "session.updated", "La seance \"" + s.getTitre() + "\" a ete modifiee.");
        return vue(s, actor);
    }

    // =========================================================
    // SEANCES : annulation (annuler() du diagramme), fin, suppression
    // =========================================================

    @Transactional
    public SeanceVue annuler(Long id, String actor) {
        SeanceRevision s = seance(id);
        verifierOrganisateurOuResponsable(s, actor);
        if (s.getStatut() == StatutSeance.COMPLETED || s.getStatut() == StatutSeance.CANCELLED) {
            CommunityService.conflict("Impossible d'annuler cette seance.");
        }
        s.annuler();
        libererSalle(s);
        notifierInscrits(s, actor, "session.cancelled", "La seance \"" + s.getTitre() + "\" a ete annulee.");
        return vue(s, actor);
    }

    /** Statut COMPLETED du diagramme : l'organisateur cloture la seance. */
    @Transactional
    public SeanceVue terminer(Long id, String actor) {
        SeanceRevision s = seance(id);
        verifierOrganisateurOuResponsable(s, actor);
        if (s.getStatut() != StatutSeance.CONFIRMED) {
            CommunityService.conflict("Seule une seance confirmee peut etre terminee.");
        }
        s.setStatut(StatutSeance.COMPLETED);
        return vue(s, actor);
    }

    /** Suppression physique de la seance et de ses participations. */
    @Transactional
    public void supprimer(Long id, String actor) {
        SeanceRevision s = seance(id);
        verifierOrganisateurOuResponsable(s, actor);
        if (s.getStatut() != StatutSeance.CANCELLED && s.getStatut() != StatutSeance.COMPLETED) {
            notifierInscrits(s, actor, "session.cancelled",
                    "La seance \"" + s.getTitre() + "\" a ete supprimee.");
        }
        if (s.getStatut() != StatutSeance.CANCELLED) {
            libererSalle(s);
        }
        participations.deleteBySeanceId(id);
        seances.delete(s);
    }

    // =========================================================
    // PARTICIPATIONS
    // =========================================================

    @Transactional
    public ParticipationSeance rejoindre(Long id, String actor) {
        SeanceRevision s = seances.verrouiller(id)
                .orElseThrow(() -> CommunityService.notFound("Seance introuvable."));
        community.actif(s.getGroupeId(), actor);

        if (s.getStatut() != StatutSeance.CONFIRMED) {
            CommunityService.conflict("Cette seance n'est pas encore confirmee.");
        }
        if (!s.getDebut().isAfter(LocalDateTime.now())) {
            CommunityService.conflict("La seance a deja commence.");
        }

        var old = participations.findBySeanceIdAndEtudiantId(id, actor);
        if (old.isPresent() && old.get().getStatut() != StatutParticipation.ANNULE) {
            CommunityService.conflict("Tu es deja inscrit(e) a cette seance.");
        }
        if (participations.countBySeanceIdAndStatut(id, StatutParticipation.INSCRIT) >= s.getCapaciteMax()) {
            CommunityService.conflict("La seance est complete.");
        }

        ParticipationSeance p = old.orElseGet(ParticipationSeance::new);
        if (p.getId() == null) {
            p.setEtudiantId(actor);
            p.setSeanceId(id);
        } else {
            p.inscrire();
        }
        participations.save(p);

        producer.envoyerNotification("session.joined", s.getOrganisateurId(), s.getGroupeId(),
                community.nom(actor) + " s'est inscrit(e) a ta seance \"" + s.getTitre() + "\".");
        return p;
    }

    /** Methode annuler() de ParticipationSeance (suppression logique). */
    @Transactional
    public ParticipationSeance quitter(Long id, String actor) {
        SeanceRevision s = seance(id);
        community.actif(s.getGroupeId(), actor);
        ParticipationSeance p = participations.findBySeanceIdAndEtudiantId(id, actor)
                .orElseThrow(() -> CommunityService.notFound("Tu n'es pas inscrit(e)."));
        if (p.getStatut() != StatutParticipation.INSCRIT) {
            CommunityService.conflict("Cette inscription n'est pas active.");
        }
        p.annuler();
        return p;
    }

    @Transactional(readOnly = true)
    public List<ParticipationSeance> participants(Long id, String actor) {
        SeanceRevision s = seance(id);
        community.actif(s.getGroupeId(), actor);
        return participations.findBySeanceIdOrderByInscritLeAsc(id);
    }

    /** Update de ParticipationSeance : l'organisateur note PRESENT ou ABSENT. */
    @Transactional
    public ParticipationSeance marquerPresence(Long id, Long participationId,
                                               StatutParticipation statut, String actor) {
        SeanceRevision s = seance(id);
        verifierOrganisateurOuResponsable(s, actor);
        if (statut != StatutParticipation.PRESENT && statut != StatutParticipation.ABSENT) {
            CommunityService.conflict("Statut autorise : PRESENT ou ABSENT.");
        }
        if (s.getStatut() != StatutSeance.CONFIRMED && s.getStatut() != StatutSeance.COMPLETED) {
            CommunityService.conflict("La presence se note sur une seance confirmee ou terminee.");
        }
        ParticipationSeance p = participations.findById(participationId)
                .orElseThrow(() -> CommunityService.notFound("Participation introuvable."));
        if (!p.getSeanceId().equals(id)) {
            throw CommunityService.notFound("Participation introuvable dans cette seance.");
        }
        if (p.getStatut() == StatutParticipation.ANNULE) {
            CommunityService.conflict("Cette inscription a ete annulee.");
        }
        p.setStatut(statut);
        return p;
    }

    // =========================================================
    // UTILITAIRES
    // =========================================================

    private void verifierCreneau(LocalDateTime debut, LocalDateTime fin) {
        if (!debut.isAfter(LocalDateTime.now().plusMinutes(4))) {
            CommunityService.conflict("La seance doit commencer dans le futur.");
        }
        if (!fin.isAfter(debut)) {
            CommunityService.conflict("L'heure de fin doit etre apres le debut.");
        }
    }

    /** L'organisateur, ou un moderateur / proprietaire du groupe. */
    private void verifierOrganisateurOuResponsable(SeanceRevision s, String actor) {
        if (!s.getOrganisateurId().equals(actor)) {
            community.verifierModerateur(s.getGroupeId(), actor);
        }
    }

    /** Publie UN evenement pour les inscrits de la seance, sauf l'auteur de l'action. */
    private void notifierInscrits(SeanceRevision s, String auteur, String action, String texte) {
        List<String> destinataires = participations.findBySeanceIdOrderByInscritLeAsc(s.getId())
                .stream()
                .filter(p -> p.getStatut() == StatutParticipation.INSCRIT)
                .map(ParticipationSeance::getEtudiantId)
                .filter(studentId -> !studentId.equals(auteur))
                .toList();
        producer.publier(action, destinataires, s.getGroupeId(), texte);
    }

    /**
     * Libere la salle chez MS2 (POST /api/reservations/{id}/cancel).
     * Si MS2 ne repond pas, l'annulation de la seance n'est pas bloquee : on l'ecrit dans les logs.
     */
    private void libererSalle(SeanceRevision s) {
        if (s.getReservationId() == null || !reservationsEnabled) {
            return;
        }
        try {
            reservations.annuler(s.getReservationId(), s.getOrganisateurId());
        } catch (RuntimeException e) {
            System.out.println("Reservation " + s.getReservationId() + " non annulee chez Room Reservation : "
                    + e.getMessage());
        }
    }

    private SeanceVue vue(SeanceRevision s, String actor) {
        var me = participations.findBySeanceIdAndEtudiantId(s.getId(), actor);
        return new SeanceVue(s,
                participations.countBySeanceIdAndStatut(s.getId(), StatutParticipation.INSCRIT),
                me.map(p -> p.getStatut().name()).orElse(null));
    }

    private SeanceRevision seance(Long id) {
        return seances.findById(id).orElseThrow(() -> CommunityService.notFound("Seance introuvable."));
    }
}
