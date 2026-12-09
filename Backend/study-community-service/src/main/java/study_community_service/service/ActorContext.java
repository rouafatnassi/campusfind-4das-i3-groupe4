package study_community_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import study_community_service.api.ApiException;

@Component
public class ActorContext {
    private final boolean demoMode;
    public ActorContext(@Value("${community.demo-mode:false}") boolean demoMode) { this.demoMode = demoMode; }
    public String fromHeader(String studentId) {
        if (!demoMode) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "Authentification Keycloak requise hors profil de démonstration.");
        if (studentId == null || !studentId.matches("[a-zA-Z0-9_@.:-]{3,100}"))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Entête X-Student-Id requis (démo locale uniquement).");
        return studentId;
    }
}
