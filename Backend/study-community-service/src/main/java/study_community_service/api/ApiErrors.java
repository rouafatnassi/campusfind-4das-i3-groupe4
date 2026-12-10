package study_community_service.api;

import feign.FeignException;
import feign.RetryableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;

/**
 * Gestion centralisee des erreurs (@RestControllerAdvice).
 * Toutes les erreurs ont le meme format JSON : timestamp, status, message.
 */
@RestControllerAdvice
public class ApiErrors {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> api(ApiException e) {
        return error(e.status(), e.getMessage());
    }

    /** 400 : un champ ne respecte pas @NotBlank, @Size, @Min... */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .findFirst().orElse("Champs invalides");
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /** 400 : JSON mal forme ou valeur d'enum inconnue (ex. "visibilite": "OUVERT"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> unreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "Corps de requete absent ou JSON invalide.");
    }

    /** 400 : parametre d'URL du mauvais type (ex. /groups/abc). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> typeMismatch(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "Parametre '" + e.getName() + "' invalide : " + e.getValue());
    }

    /** 401 : entete X-Student-Id manquant (identification de demonstration avant Keycloak). */
    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<?> missingHeader(MissingRequestHeaderException e) {
        return error(HttpStatus.UNAUTHORIZED, "Entete " + e.getHeaderName() + " requis.");
    }

    /** 409 : contrainte d'unicite PostgreSQL violee. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(DataIntegrityViolationException e) {
        return error(HttpStatus.CONFLICT, "Conflit : une donnee existe deja ou est encore utilisee.");
    }

    /**
     * Erreurs de communication OpenFeign (tableau "Gestion des erreurs distantes" de l'atelier 3) :
     *  - ressource introuvable chez l'autre service      -> 404 Not Found
     *  - service arrete ou absent d'Eureka                -> 503 Service Unavailable
     *  - reponse illisible / autre erreur distante        -> 502 Bad Gateway
     */
    @ExceptionHandler(FeignException.class)
    ResponseEntity<?> feign(FeignException e) {
        if (e instanceof FeignException.NotFound) {
            return error(HttpStatus.NOT_FOUND, "Ressource introuvable dans le microservice distant.");
        }
        if (e instanceof RetryableException || e.status() == 503) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Microservice distant indisponible. Reessaie plus tard.");
        }
        return error(HttpStatus.BAD_GATEWAY, "Reponse invalide du microservice distant.");
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "message", message);
        return ResponseEntity.status(status).body(body);
    }
}
