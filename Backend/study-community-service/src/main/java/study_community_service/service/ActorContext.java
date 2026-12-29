package study_community_service.service;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import study_community_service.api.ApiException;
import study_community_service.client.UserProfileClient;
import study_community_service.dto.UtilisateurDto;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Identite de l'etudiant qui fait l'action.
 *
 * 1. Cas normal (frontend, Postman) : la requete arrive par la Gateway avec un jeton Keycloak
 *    "Authorization: Bearer ...". La Gateway a deja verifie le jeton ; Study Community demande
 *    a User Management (GET /api/users/me, OpenFeign, meme jeton) l'id numerique de la personne.
 *    L'entete X-Student-Id est alors ignore : impossible de se faire passer pour un autre.
 * 2. Mode demonstration (community.demo-mode=true), sans jeton : l'entete X-Student-Id est
 *    accepte (tests curl/Swagger directs sur le port 8085, ateliers Docker).
 *
 * Petit cache : un meme jeton n'interroge User Management qu'une fois toutes les 5 minutes.
 */
@Component
public class ActorContext {

    private static final Logger log = LoggerFactory.getLogger(ActorContext.class);
    private static final Duration DUREE_CACHE = Duration.ofMinutes(5);

    private record Entree(String id, Instant expire) { }

    private final boolean demoMode;
    private final UserProfileClient profils;
    private final Map<String, Entree> cache = new ConcurrentHashMap<>();

    public ActorContext(@Value("${community.demo-mode:false}") boolean demoMode, UserProfileClient profils) {
        this.demoMode = demoMode;
        this.profils = profils;
    }

    public String fromHeader(String studentId) {
        String bearer = bearerCourant();
        if (bearer != null) {
            String id = idDepuisJeton(bearer, studentId);
            if (id != null) {
                return id;
            }
        }
        if (!demoMode) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "Authentification Keycloak requise hors profil de démonstration.");
        // Identifiant User Management (MS1) : un nombre, comme l'attendent Room Reservation et Lost & Found
        if (studentId == null || !studentId.matches("[0-9]{1,19}"))
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Entête X-Student-Id requis : identifiant numérique User Management (démo locale uniquement).");
        return studentId;
    }

    /** Id User Management de la personne du jeton ; null pour se rabattre sur le mode demo. */
    private String idDepuisJeton(String bearer, String entete) {
        Instant maintenant = Instant.now();
        Entree connue = cache.get(bearer);
        if (connue != null && maintenant.isBefore(connue.expire())) {
            return connue.id();
        }
        try {
            UtilisateurDto moi = profils.moi(bearer);
            if (moi == null || moi.id() == null) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Profil User Management introuvable pour ce jeton.");
            }
            String id = String.valueOf(moi.id());
            if (cache.size() > 1000) {
                cache.clear();
            }
            cache.put(bearer, new Entree(id, maintenant.plus(DUREE_CACHE)));
            return id;
        } catch (FeignException e) {
            if (e.status() == 401) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Jeton Keycloak invalide ou expiré.");
            }
            if (e.status() == 403) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Compte désactivé ou sans rôle STUDENT/ADMIN.");
            }
            // User Management indisponible : en demo, on accepte l'entete ; sinon 503
            if (demoMode && entete != null) {
                log.warn("User Management indisponible ({}), identite prise dans X-Student-Id (mode demo)", e.status());
                return null;
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User Management indisponible : impossible de vérifier votre identité.");
        }
    }

    private static String bearerCourant() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributs) {
            String valeur = attributs.getRequest().getHeader("Authorization");
            if (valeur != null && valeur.startsWith("Bearer ")) {
                return valeur;
            }
        }
        return null;
    }
}
