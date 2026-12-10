package study_community_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import study_community_service.api.ApiException;
import study_community_service.api.Requests.*;
import study_community_service.client.UserManagementClient;
import study_community_service.domain.*;
import study_community_service.dto.EtudiantDto;
import study_community_service.dto.MembreProfil;
import study_community_service.producer.CommunityProducer;
import study_community_service.repository.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Logique metier : Matiere, GroupeEtude, AdhesionGroupe, MessageGroupe.
 */
@Service
public class CommunityService {

    private final MatiereRepository matieres;
    private final GroupeRepository groupes;
    private final AdhesionRepository adhesions;
    private final MessageRepository messages;
    private final SeanceRepository seances;
    private final ParticipationRepository participations;
    private final CommunityProducer producer;
    private final UserManagementClient userClient;

    public CommunityService(MatiereRepository matieres,
                            GroupeRepository groupes,
                            AdhesionRepository adhesions,
                            MessageRepository messages,
                            SeanceRepository seances,
                            ParticipationRepository participations,
                            CommunityProducer producer,
                            UserManagementClient userClient) {
        this.matieres = matieres;
        this.groupes = groupes;
        this.adhesions = adhesions;
        this.messages = messages;
        this.seances = seances;
        this.participations = participations;
        this.producer = producer;
        this.userClient = userClient;
    }

    // =========================================================
    // MATIERES : CRUD complet
    // =========================================================

    @Transactional(readOnly = true)
    public List<Matiere> matieres(boolean toutes) {
        return toutes ? matieres.findAll() : matieres.findByActiveTrueOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public Matiere matiere(Long id) {
        return matieres.findById(id).orElseThrow(() -> notFound("Matiere introuvable."));
    }

    @Transactional
    public Matiere ajouterMatiere(MatiereCreate input) {
        String code = input.code().trim().toUpperCase(Locale.ROOT);
        if (matieres.existsByCodeIgnoreCase(code)) {
            conflict("Cette matiere existe deja.");
        }
        Matiere m = new Matiere();
        m.setCode(code);
        m.setNom(input.nom().trim());
        m.setNiveau(input.niveau().trim());
        return matieres.save(m);
    }

    @Transactional
    public Matiere modifierMatiere(Long id, MatiereCreate input) {
        Matiere m = matiere(id);
        String code = input.code().trim().toUpperCase(Locale.ROOT);
        if (!m.getCode().equalsIgnoreCase(code) && matieres.existsByCodeIgnoreCase(code)) {
            conflict("Ce code de matiere est deja utilise.");
        }
        m.setCode(code);
        m.setNom(input.nom().trim());
        m.setNiveau(input.niveau().trim());
        return matieres.save(m); // sauvegarde explicite de la modification
    }

    /** Reactiver une matiere desactivee. */
    @Transactional
    public Matiere activerMatiere(Long id) {
        Matiere m = matiere(id);
        m.setActive(true);
        return matieres.save(m);
    }

    /** Methode desactiver() du diagramme de classes (suppression logique). */
    @Transactional
    public Matiere desactiverMatiere(Long id) {
        Matiere m = matiere(id);
        m.desactiver();
        return matieres.save(m);
    }

    /** Suppression physique, refusee si un groupe utilise encore la matiere. */
    @Transactional
    public void supprimerMatiere(Long id) {
        Matiere m = matiere(id);
        if (groupes.existsByMatiereId(id)) {
            conflict("Des groupes utilisent cette matiere : desactive-la plutot.");
        }
        matieres.delete(m);
    }

    // =========================================================
    // GROUPES D'ETUDE
    // =========================================================

    @Transactional(readOnly = true)
    public List<GroupeVue> lister(String actor, String recherche, Long matiereId, boolean archives) {
        String texte = recherche == null ? "" : recherche.toLowerCase(Locale.ROOT).trim();
        List<GroupeEtude> source = archives
                ? groupes.findAllByOrderByCreeLeDesc()
                : groupes.findByStatutOrderByCreeLeDesc(StatutGroupe.ACTIF);
        return source
                .stream()
                .filter(g -> matiereId == null || matiereId.equals(g.getMatiereId()))
                .filter(g -> texte.isEmpty()
                        || g.getNom().toLowerCase(Locale.ROOT).contains(texte)
                        || (g.getDescription() != null
                        && g.getDescription().toLowerCase(Locale.ROOT).contains(texte)))
                .map(g -> vue(g, actor))
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupeVue voir(Long id, String actor) {
        return vue(groupe(id), actor);
    }

    @Transactional
    public GroupeVue creer(GroupeCreate input, String actor) {
        Matiere m = matieres.findById(input.matiereId())
                .orElseThrow(() -> notFound("Matiere introuvable."));
        if (!m.isActive()) {
            conflict("Cette matiere est desactivee.");
        }

        GroupeEtude g = new GroupeEtude();
        g.setMatiereId(input.matiereId());
        g.setCreateurId(actor);
        g.setNom(input.nom().trim());
        g.setDescription(input.description());
        g.setCapaciteMax(input.capaciteMax());
        g.setVisibilite(input.visibilite());
        groupes.saveAndFlush(g);

        // Le createur devient automatiquement PROPRIETAIRE du groupe.
        AdhesionGroupe owner = new AdhesionGroupe();
        owner.setGroupeId(g.getId());
        owner.setEtudiantId(actor);
        owner.setRole(RoleMembre.PROPRIETAIRE);
        owner.accepter();
        adhesions.save(owner);

        return vue(g, actor);
    }

    @Transactional
    public GroupeVue modifier(Long id, GroupeUpdate input, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        verifierProprietaire(id, actor);
        act(g);
        if (input.capaciteMax() < adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE)) {
            conflict("La capacite ne peut pas etre inferieure au nombre actuel de membres.");
        }
        g.setNom(input.nom().trim());
        g.setDescription(input.description());
        g.setCapaciteMax(input.capaciteMax());
        g.setVisibilite(input.visibilite());
        return vue(g, actor);
    }

    /** Methode archiver() du diagramme (suppression logique). */
    @Transactional
    public GroupeVue archiver(Long id, String actor) {
        GroupeEtude g = groupe(id);
        verifierProprietaire(id, actor);
        act(g);
        g.archiver();
        notifierMembres(id, actor, "group.archived", id,
                "Le groupe \"" + g.getNom() + "\" a ete archive.");
        return vue(g, actor);
    }

    /** Suppression physique du groupe et de toutes ses donnees (proprietaire uniquement). */
    @Transactional
    public void supprimerGroupe(Long id, String actor) {
        GroupeEtude g = groupe(id);
        verifierProprietaire(id, actor);

        notifierMembres(id, actor, "group.deleted", id,
                "Le groupe \"" + g.getNom() + "\" a ete supprime.");

        // Supprimer d'abord les "enfants" (relations 1 a 0..* du diagramme)
        for (SeanceRevision s : seances.findByGroupeIdOrderByDebutAsc(id)) {
            participations.deleteBySeanceId(s.getId());
            seances.delete(s);
        }
        messages.deleteByGroupeId(id);
        adhesions.deleteByGroupeId(id);
        groupes.delete(g);
    }

    // =========================================================
    // ADHESIONS AUX GROUPES
    // =========================================================

    @Transactional
    public AdhesionGroupe rejoindre(Long id, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        act(g);

        AdhesionGroupe adh = adhesions.findByGroupeIdAndEtudiantId(id, actor).orElse(null);
        if (adh != null && (adh.getStatut() == StatutAdhesion.ACTIVE
                || adh.getStatut() == StatutAdhesion.EN_ATTENTE)) {
            conflict("Tu as deja une adhesion ou une demande en attente.");
        }
        if (adh != null && adh.getStatut() == StatutAdhesion.EXCLUE) {
            forbidden("Tu as ete exclu(e) de ce groupe.");
        }
        if (g.estComplet(adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE))) {
            conflict("Ce groupe est complet.");
        }

        if (adh == null) {
            adh = new AdhesionGroupe();
            adh.setGroupeId(id);
            adh.setEtudiantId(actor);
        }
        adh.setRole(RoleMembre.MEMBRE);

        if (g.getVisibilite() == VisibiliteGroupe.PUBLIC) {
            // Groupe public : adhesion immediate
            adh.accepter();
            adhesions.save(adh);
            producer.envoyerNotification("group.member-joined", g.getCreateurId(), id,
                    actor + " a rejoint votre groupe \"" + g.getNom() + "\".");
        } else {
            // Groupe prive : demande en attente de validation
            adh.setStatut(StatutAdhesion.EN_ATTENTE);
            adh.setSortieLe(null);
            adhesions.save(adh);
            producer.envoyerNotification("group.join-requested", g.getCreateurId(), id,
                    actor + " demande a rejoindre votre groupe \"" + g.getNom() + "\".");
        }
        return adh;
    }

    @Transactional
    public AdhesionGroupe quitter(Long id, String actor) {
        AdhesionGroupe adh = actif(id, actor);
        if (adh.getRole() == RoleMembre.PROPRIETAIRE) {
            conflict("Le proprietaire doit archiver son groupe ou transferer la propriete.");
        }
        adh.quitter();
        return adh;
    }

    @Transactional(readOnly = true)
    public List<AdhesionGroupe> membres(Long id, String actor) {
        actif(id, actor);
        return adhesions.findByGroupeIdOrderByDemandeLeAsc(id);
    }

    @Transactional(readOnly = true)
    public AdhesionGroupe membre(Long id, Long membershipId, String actor) {
        actif(id, actor);
        return adhesionDuGroupe(id, membershipId);
    }

    /**
     * Profil d'un membre : adhesion locale + profil MS1 recupere par OpenFeign.
     * (ArchitectureGlobale : "MS5 appelle MS1 (profil membre)")
     */
    @Transactional(readOnly = true)
    public MembreProfil profilMembre(Long id, Long membershipId, String actor) {
        AdhesionGroupe a = membre(id, membershipId, actor);
        EtudiantDto profil = userClient.getEtudiantById(a.getEtudiantId());
        return new MembreProfil(a, profil);
    }

    @Transactional
    public AdhesionGroupe decider(Long id, Long adhesionId, boolean accepter, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        act(g);
        verifierModerateur(id, actor);

        AdhesionGroupe a = adhesions.findById(adhesionId)
                .orElseThrow(() -> notFound("Demande introuvable."));
        if (!a.getGroupeId().equals(id) || a.getStatut() != StatutAdhesion.EN_ATTENTE) {
            conflict("Cette demande n'est plus en attente.");
        }

        if (accepter) {
            if (g.estComplet(adhesions.countByGroupeIdAndStatut(id, StatutAdhesion.ACTIVE))) {
                conflict("Ce groupe est complet.");
            }
            a.accepter();
            producer.envoyerNotification("group.join-approved", a.getEtudiantId(), id,
                    "Ta demande pour rejoindre \"" + g.getNom() + "\" a ete acceptee.");
        } else {
            a.setStatut(StatutAdhesion.REFUSEE);
            producer.envoyerNotification("group.join-rejected", a.getEtudiantId(), id,
                    "Ta demande pour rejoindre \"" + g.getNom() + "\" a ete refusee.");
        }
        return a;
    }

    @Transactional
    public AdhesionGroupe changerRole(Long id, Long membershipId, RoleMembre role, String actor) {
        verifierProprietaire(id, actor);
        AdhesionGroupe a = adhesionDuGroupe(id, membershipId);
        if (a.getStatut() != StatutAdhesion.ACTIVE || a.getRole() == RoleMembre.PROPRIETAIRE) {
            conflict("Cette adhesion ne peut pas etre modifiee.");
        }
        if (role == RoleMembre.PROPRIETAIRE) {
            conflict("Utilise le transfert de propriete pour cette action.");
        }
        a.setRole(role);
        return a;
    }

    @Transactional
    public AdhesionGroupe transferer(Long id, Long membershipId, String actor) {
        GroupeEtude g = groupes.verrouiller(id).orElseThrow(() -> notFound("Groupe introuvable."));
        verifierProprietaire(id, actor);
        AdhesionGroupe cible = adhesionDuGroupe(id, membershipId);
        if (cible.getStatut() != StatutAdhesion.ACTIVE || cible.getEtudiantId().equals(actor)) {
            conflict("Choisis un autre membre actif.");
        }
        AdhesionGroupe precedent = actif(id, actor);
        precedent.setRole(RoleMembre.MODERATEUR);
        cible.setRole(RoleMembre.PROPRIETAIRE);
        g.setCreateurId(cible.getEtudiantId());
        return cible;
    }

    @Transactional
    public AdhesionGroupe exclure(Long id, Long membershipId, String actor) {
        verifierModerateur(id, actor);
        AdhesionGroupe cible = adhesionDuGroupe(id, membershipId);
        if (cible.getRole() == RoleMembre.PROPRIETAIRE || cible.getEtudiantId().equals(actor)) {
            forbidden("Impossible d'exclure le proprietaire ou soi-meme.");
        }
        if (actif(id, actor).getRole() == RoleMembre.MODERATEUR && cible.getRole() == RoleMembre.MODERATEUR) {
            forbidden("Un moderateur ne peut pas exclure un autre moderateur.");
        }
        if (cible.getStatut() != StatutAdhesion.ACTIVE) {
            conflict("Ce membre n'est pas actif.");
        }
        cible.setStatut(StatutAdhesion.EXCLUE);
        cible.setSortieLe(LocalDateTime.now());
        producer.envoyerNotification("group.member-removed", cible.getEtudiantId(), id,
                "Tu as ete retire(e) du groupe \"" + groupe(id).getNom() + "\".");
        return cible;
    }

    private AdhesionGroupe adhesionDuGroupe(Long groupId, Long membershipId) {
        AdhesionGroupe a = adhesions.findById(membershipId)
                .orElseThrow(() -> notFound("Membre introuvable."));
        if (!a.getGroupeId().equals(groupId)) {
            throw notFound("Membre introuvable dans ce groupe.");
        }
        return a;
    }

    // =========================================================
    // MESSAGES DU GROUPE : CRUD complet
    // =========================================================

    @Transactional(readOnly = true)
    public List<MessageGroupe> messages(Long id, String actor) {
        actif(id, actor);
        return messages.findByGroupeIdAndSupprimeLeIsNullOrderByEnvoyeLeAsc(id);
    }

    @Transactional(readOnly = true)
    public MessageGroupe lireMessage(Long messageId, String actor) {
        MessageGroupe m = message(messageId);
        actif(m.getGroupeId(), actor);
        if (m.getSupprimeLe() != null) {
            throw notFound("Message introuvable.");
        }
        return m;
    }

    @Transactional
    public MessageGroupe envoyer(Long id, String actor, MessageCreate input) {
        GroupeEtude g = groupe(id);
        act(g);
        actif(id, actor);

        MessageGroupe m = new MessageGroupe();
        m.setGroupeId(id);
        m.setAuteurId(actor);
        m.setContenu(input.contenu().trim());
        messages.saveAndFlush(m);

        notifierMembres(id, actor, "message.created", m.getId(),
                actor + " a ecrit dans \"" + g.getNom() + "\".");
        return m;
    }

    @Transactional
    public MessageGroupe editerMessage(Long id, String actor, MessageCreate input) {
        MessageGroupe m = message(id);
        if (!m.getAuteurId().equals(actor)) {
            forbidden("Tu ne peux modifier que tes messages.");
        }
        if (m.getSupprimeLe() != null) {
            conflict("Ce message a ete supprime.");
        }
        m.modifier(input.contenu().trim());
        return m;
    }

    /** Methode supprimer() du diagramme : suppression logique (supprimeLe renseigne). */
    @Transactional
    public void supprimerMessage(Long id, String actor) {
        MessageGroupe m = message(id);
        if (!m.getAuteurId().equals(actor)) {
            verifierModerateur(m.getGroupeId(), actor);
        }
        if (m.getSupprimeLe() == null) {
            m.supprimer();
        }
    }

    // =========================================================
    // METHODES UTILITAIRES (utilisees aussi par SeanceService)
    // =========================================================

    /** Envoie une notification a tous les membres actifs du groupe, sauf l'auteur de l'action. */
    void notifierMembres(Long groupeId, String auteur, String type, Long ressourceId, String texte) {
        adhesions.findByGroupeIdAndStatut(groupeId, StatutAdhesion.ACTIVE)
                .stream()
                .map(AdhesionGroupe::getEtudiantId)
                .filter(studentId -> !studentId.equals(auteur))
                .forEach(studentId -> producer.envoyerNotification(type, studentId, ressourceId, texte));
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
        if (actif(groupId, actor).getRole() == RoleMembre.MEMBRE) {
            forbidden("Acces reserve aux responsables du groupe.");
        }
    }

    public void verifierProprietaire(Long groupId, String actor) {
        if (actif(groupId, actor).getRole() != RoleMembre.PROPRIETAIRE) {
            forbidden("Acces reserve au proprietaire.");
        }
    }

    private GroupeVue vue(GroupeEtude g, String actor) {
        AdhesionGroupe a = adhesions.findByGroupeIdAndEtudiantId(g.getId(), actor).orElse(null);
        return new GroupeVue(
                g,
                adhesions.countByGroupeIdAndStatut(g.getId(), StatutAdhesion.ACTIVE),
                a == null ? null : a.getStatut().name(),
                a == null ? null : a.getRole().name());
    }

    public void act(GroupeEtude g) {
        if (g.getStatut() != StatutGroupe.ACTIF) {
            conflict("Ce groupe est archive.");
        }
    }

    private MessageGroupe message(Long id) {
        return messages.findById(id).orElseThrow(() -> notFound("Message introuvable."));
    }

    public static ApiException notFound(String text) {
        return new ApiException(HttpStatus.NOT_FOUND, text);
    }

    public static void conflict(String text) {
        throw new ApiException(HttpStatus.CONFLICT, text);
    }

    public static void forbidden(String text) {
        throw new ApiException(HttpStatus.FORBIDDEN, text);
    }
}
