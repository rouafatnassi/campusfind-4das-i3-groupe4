package study_community_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study_community_service.api.ApiException;
import study_community_service.api.Requests.*;
import study_community_service.domain.*;
import study_community_service.integration.CommunityEvents;
import study_community_service.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class CommunityService {
    private final MatiereRepository matieres;
    private final GroupeRepository groupes;
    private final AdhesionRepository adhesions;
    private final MessageRepository messages;
    private final CommunityEvents events;

    public CommunityService(MatiereRepository matieres, GroupeRepository groupes,
            AdhesionRepository adhesions, MessageRepository messages, CommunityEvents events) {
        this.matieres = matieres; this.groupes = groupes; this.adhesions = adhesions;
        this.messages = messages; this.events = events;
    }

    @Transactional(readOnly = true)
    public List<Matiere> matieres() { return matieres.findByActiveTrueOrderByNomAsc(); }

    @Transactional
    public Matiere ajouterMatiere(MatiereCreate input) {
        String code = input.code().trim().toUpperCase(Locale.ROOT);
        if (matieres.existsByCodeIgnoreCase(code)) conflict("Cette matière existe déjà.");
        Matiere m = new Matiere(); m.setCode(code); m.setNom(input.nom().trim());
        m.setNiveau(input.niveau().trim()); return matieres.save(m);
    }

    @Transactional(readOnly = true)
    public List<GroupeVue> lister(String actor, String recherche, Long matiereId) {
        String texte = recherche == null ? "" : recherche.toLowerCase(Locale.ROOT).trim();
        return groupes.findByStatutOrderByCreeLeDesc(StatutGroupe.ACTIF).stream()
                .filter(g -> matiereId == null || matiereId.equals(g.getMatiereId()))
                .filter(g -> texte.isEmpty() || g.getNom().toLowerCase(Locale.ROOT).contains(texte)
                        || (g.getDescription() != null && g.getDescription().toLowerCase(Locale.ROOT).contains(texte)))
                .map(g -> vue(g, actor)).toList();
    }

    @Transactional(readOnly = true)
    public GroupeVue voir(Long id, String actor) { return vue(groupe(id), actor); }

    @Transactional
    public GroupeVue creer(GroupeCreate input, String actor) {
        Matiere m = matieres.findById(input.matiereId()).orElseThrow(() -> notFound("Matière introuvable."));
        if (!m.isActive()) conflict("Cette matière est désactivée.");
        GroupeEtude g = new GroupeEtude(); g.setMatiereId(input.matiereId()); g.setCreateurId(actor);
        g.setNom(input.nom().trim()); g.setDescription(input.description());
        g.setCapaciteMax(input.capaciteMax()); g.setVisibilite(input.visibilite());
        groupes.saveAndFlush(g);
        AdhesionGroupe owner = new AdhesionGroupe(); owner.setGroupeId(g.getId());
        owner.setEtudiantId(actor); owner.setRole(RoleMembre.PROPRIETAIRE);
        owner.accepter(); adhesions.save(owner);
        return vue(g, actor);
    }

    @Transactional
    public GroupeVue modifier(Long id, GroupeUpdate input, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        verifierProprietaire(id, actor);
        act(g);
        if (input.capaciteMax() < adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE))
            conflict("La capacité ne peut pas être inférieure au nombre actuel de membres.");
        g.setNom(input.nom().trim()); g.setDescription(input.description());
        g.setCapaciteMax(input.capaciteMax()); g.setVisibilite(input.visibilite());
        return vue(g, actor);
    }

    @Transactional
    public GroupeVue archiver(Long id, String actor) {
        GroupeEtude g = groupe(id); verifierProprietaire(id, actor); g.archiver(); return vue(g, actor);
    }


    @Transactional
    public AdhesionGroupe rejoindre(Long id, String actor) {

        GroupeEtude g = groupes.verrouiller(id)
                .orElseThrow(() -> notFound("Groupe introuvable."));

        act(g);

        // 1. Vérifier si une adhésion existe déjà
        AdhesionGroupe adh = adhesions
                .findByGroupeIdAndEtudiantId(id, actor)
                .orElse(null);

        // 2. Refuser uniquement si une adhésion existante
        // est déjà active ou en attente
        if (adh != null &&
                (adh.getStatut() == StatutAdhesion.ACTIVE ||
                        adh.getStatut() == StatutAdhesion.EN_ATTENTE)) {

            conflict("Tu as déjà une adhésion ou une demande en attente.");
        }

        // 3. Vérifier la capacité du groupe
        if (g.estComplet(
                adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE))) {

            conflict("Ce groupe est complet.");
        }

        // 4. Créer une nouvelle adhésion uniquement si nécessaire
        if (adh == null) {
            adh = new AdhesionGroupe();
            adh.setGroupeId(id);
            adh.setEtudiantId(actor);
        }

        // 5. Définir le rôle du membre
        adh.setRole(RoleMembre.MEMBRE);

        // 6. Gérer le groupe public ou privé
        if (g.getVisibilite() == VisibiliteGroupe.PUBLIC) {
            adh.accepter();
        } else {
            adh.setStatut(StatutAdhesion.EN_ATTENTE);
            adh.setSortieLe(null);
        }

        // 7. Enregistrer l'adhésion
        adhesions.save(adh);

        // 8. Publier l'événement
        events.publish("group.join-requested", g.getCreateurId(), id);

        return adh;
    }

    @Transactional
    public AdhesionGroupe quitter(Long id, String actor) {
        AdhesionGroupe adh = actif(id, actor);
        if (adh.getRole() == RoleMembre.PROPRIETAIRE)
            conflict("Le propriétaire doit archiver son groupe, ou transférer la propriété.");
        adh.quitter(); return adh;
    }

    @Transactional(readOnly = true)
    public List<AdhesionGroupe> membres(Long id, String actor) {
        actif(id, actor); return adhesions.findByGroupeIdOrderByDemandeLeAsc(id);
    }

    @Transactional
    public AdhesionGroupe decider(Long id, Long adhesionId, boolean accepter, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        act(g); verifierModerateur(id, actor);
        AdhesionGroupe a = adhesions.findById(adhesionId).orElseThrow(() -> notFound("Demande introuvable."));
        if (!a.getGroupeId().equals(id) || a.getStatut() != StatutAdhesion.EN_ATTENTE)
            conflict("Cette demande n'est plus en attente.");
        if (accepter) {
            if (g.estComplet(adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE)))
                conflict("Ce groupe est complet.");
            a.accepter();
            events.publish("group.join-approved", a.getEtudiantId(), id);
        } else {
            a.setStatut(StatutAdhesion.REFUSEE);
            events.publish("group.join-rejected", a.getEtudiantId(), id);
        }
        return a;
    }

    @Transactional
    public AdhesionGroupe changerRole(Long id, Long membershipId, RoleMembre role, String actor) {
        verifierProprietaire(id, actor);
        AdhesionGroupe a = adhesionDuGroupe(id, membershipId);
        if (a.getStatut() != StatutAdhesion.ACTIVE || a.getRole() == RoleMembre.PROPRIETAIRE)
            conflict("Cette adhésion ne peut pas être modifiée.");
        if (role == RoleMembre.PROPRIETAIRE)
            conflict("Utilise le transfert de propriété pour cette action.");
        a.setRole(role); return a;
    }

    @Transactional
    public AdhesionGroupe transferer(Long id, Long membershipId, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        verifierProprietaire(id, actor);
        AdhesionGroupe cible = adhesionDuGroupe(id, membershipId);
        if (cible.getStatut() != StatutAdhesion.ACTIVE || cible.getEtudiantId().equals(actor))
            conflict("Choisis un autre membre actif.");
        var precedent = actif(id, actor);
        precedent.setRole(RoleMembre.MODERATEUR);
        cible.setRole(RoleMembre.PROPRIETAIRE);
        g.setCreateurId(cible.getEtudiantId());
        return cible;
    }

    @Transactional
    public AdhesionGroupe exclure(Long id, Long membershipId, String actor) {
        verifierModerateur(id, actor);
        AdhesionGroupe cible = adhesionDuGroupe(id, membershipId);
        if (cible.getRole() == RoleMembre.PROPRIETAIRE || cible.getEtudiantId().equals(actor))
            forbidden("Impossible d'exclure le propriétaire ou soi-même.");
        if (actif(id, actor).getRole() == RoleMembre.MODERATEUR && cible.getRole() == RoleMembre.MODERATEUR)
            forbidden("Un modérateur ne peut pas exclure un autre modérateur.");
        if (cible.getStatut() != StatutAdhesion.ACTIVE) conflict("Ce membre n'est pas actif.");
        cible.setStatut(StatutAdhesion.EXCLUE);
        cible.setSortieLe(LocalDateTime.now());
        events.publish("group.member-removed", cible.getEtudiantId(), id);
        return cible;
    }

    private AdhesionGroupe adhesionDuGroupe(Long groupId, Long membershipId) {
        AdhesionGroupe a = adhesions.findById(membershipId).orElseThrow(() -> notFound("Membre introuvable."));
        if (!a.getGroupeId().equals(groupId)) throw notFound("Membre introuvable dans ce groupe.");
        return a;
    }

    @Transactional(readOnly = true)
    public List<MessageGroupe> messages(Long id, String actor) {
        actif(id, actor); return messages.findByGroupeIdAndSupprimeLeIsNullOrderByEnvoyeLeAsc(id);
    }

    @Transactional
    public MessageGroupe envoyer(Long id, String actor, MessageCreate input) {
        act(groupe(id)); actif(id, actor);
        MessageGroupe m = new MessageGroupe(); m.setGroupeId(id);
        m.setAuteurId(actor); m.setContenu(input.contenu().trim());
        return messages.save(m);
    }

    @Transactional
    public MessageGroupe editerMessage(Long id, String actor, MessageCreate input) {
        MessageGroupe m = message(id);
        if (!m.getAuteurId().equals(actor)) forbidden("Tu ne peux modifier que tes messages.");
        if (m.getSupprimeLe() != null) conflict("Ce message a été supprimé.");
        m.modifier(input.contenu().trim()); return m;
    }

    @Transactional
    public void supprimerMessage(Long id, String actor) {
        MessageGroupe m = message(id);
        if (!m.getAuteurId().equals(actor)) verifierModerateur(m.getGroupeId(), actor);
        if (m.getSupprimeLe() == null) m.supprimer();
    }

    public GroupeEtude groupe(Long id) {
        return groupes.findById(id).orElseThrow(() -> notFound("Groupe introuvable."));
    }

    public AdhesionGroupe actif(Long groupeId, String actor) {
        return adhesions.findByGroupeIdAndEtudiantId(groupeId, actor)
                .filter(a -> a.getStatut() == StatutAdhesion.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Rejoins d'abord ce groupe."));
    }

    public void verifierModerateur(Long groupId, String actor) {
        if (actif(groupId, actor).getRole() == RoleMembre.MEMBRE) forbidden("Accès réservé aux responsables du groupe.");
    }

    public void verifierProprietaire(Long groupId, String actor) {
        if (actif(groupId, actor).getRole() != RoleMembre.PROPRIETAIRE) forbidden("Accès réservé au propriétaire.");
    }

    private GroupeVue vue(GroupeEtude g, String actor) {
        AdhesionGroupe a = adhesions.findByGroupeIdAndEtudiantId(g.getId(), actor).orElse(null);
        return new GroupeVue(g, adhesions.countByGroupeIdAndStatut(g.getId(), StatutAdhesion.ACTIVE),
                a == null ? null : a.getStatut().name(), a == null ? null : a.getRole().name());
    }

    public void act(GroupeEtude g) {
        if (g.getStatut() != StatutGroupe.ACTIF) conflict("Ce groupe est archivé.");
    }

    private MessageGroupe message(Long id) {
        return messages.findById(id).orElseThrow(() -> notFound("Message introuvable."));
    }

    public static ApiException notFound(String text) { return new ApiException(HttpStatus.NOT_FOUND, text); }
    public static void conflict(String text) { throw new ApiException(HttpStatus.CONFLICT, text); }
    public static void forbidden(String text) { throw new ApiException(HttpStatus.FORBIDDEN, text); }
}
