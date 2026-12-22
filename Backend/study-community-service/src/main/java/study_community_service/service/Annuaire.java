package study_community_service.service;

import org.springframework.stereotype.Component;

import study_community_service.client.UserManagementClient;
import study_community_service.dto.EtudiantDto;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Noms des etudiants, recuperes chez MS1 User Management (OpenFeign).
 *
 * - profil(id) : page de connexion et onglet "Profil" ; une erreur MS1 remonte au frontend (404 / 503...).
 * - nom(id)    : noms affiches et texte des notifications ; si MS1 ne repond pas,
 *                on ecrit "Etudiant n°id" au lieu de faire echouer l'action.
 *
 * Petit cache memoire : un nom connu est garde 10 minutes ; un echec est retenu 30 secondes
 * pour ne pas rappeler MS1 a chaque ligne quand il est arrete.
 */
@Component
public class Annuaire {

    private static final Duration DUREE_NOM = Duration.ofMinutes(10);
    private static final Duration DUREE_ECHEC = Duration.ofSeconds(30);

    private record Entree(String nom, Instant expire) { }

    private final UserManagementClient users;
    private final Map<String, Entree> cache = new ConcurrentHashMap<>();
    private final Map<String, Instant> echecs = new ConcurrentHashMap<>();

    public Annuaire(UserManagementClient users) {
        this.users = users;
    }

    public EtudiantDto profil(String etudiantId) {
        EtudiantDto profil = EtudiantDto.depuis(users.getUtilisateur(etudiantId));
        cache.put(etudiantId, new Entree(profil.nom(), Instant.now().plus(DUREE_NOM)));
        echecs.remove(etudiantId);
        return profil;
    }

    public String nom(String etudiantId) {
        Instant maintenant = Instant.now();
        Entree connu = cache.get(etudiantId);
        if (connu != null && maintenant.isBefore(connu.expire())) {
            return connu.nom();
        }
        Instant echec = echecs.get(etudiantId);
        if (echec == null || maintenant.isAfter(echec)) {
            try {
                return profil(etudiantId).nom();
            } catch (RuntimeException e) {
                echecs.put(etudiantId, maintenant.plus(DUREE_ECHEC));
            }
        }
        // Ancien nom encore en memoire, sinon nom par defaut
        return connu != null ? connu.nom() : "Étudiant n°" + etudiantId;
    }
}
