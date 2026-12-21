package study_community_service.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import study_community_service.dto.EtudiantDto;
import study_community_service.service.Annuaire;

import java.util.Arrays;
import java.util.List;

/**
 * Annuaire des etudiants, lu chez MS1 User Management par OpenFeign.
 *
 *  - GET /api/community/students/{id}      : page de connexion (l'etudiant existe-t-il dans MS1 ?)
 *  - GET /api/community/students?ids=1,2,3 : noms affiches dans les groupes, messages et seances
 *
 * Le frontend ne peut pas appeler MS1 directement (MS1 exige le role Keycloak ADMIN) :
 * Study Community l'appelle avec son propre jeton client_credentials.
 */
@RestController
@RequestMapping("/api/community/students")
@Tag(name = "Etudiants (MS1)", description = "Profils lus chez User Management par OpenFeign")
public class EtudiantController {

    private static final int MAX_IDS = 50;

    private final Annuaire annuaire;

    public EtudiantController(Annuaire annuaire) {
        this.annuaire = annuaire;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Profil d'un etudiant (404 s'il n'existe pas dans User Management)")
    public EtudiantDto etudiant(@PathVariable String id) {
        return annuaire.profil(verifier(id));
    }

    @GetMapping
    @Operation(summary = "Noms de plusieurs etudiants ; 'Etudiant n°id' si User Management ne repond pas")
    public List<EtudiantDto> etudiants(@RequestParam String ids) {
        List<String> liste = Arrays.stream(ids.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).distinct().limit(MAX_IDS)
                .map(EtudiantController::verifier).toList();
        return liste.stream().map(id -> new EtudiantDto(id, annuaire.nom(id))).toList();
    }

    /** Les ids User Management sont numeriques. */
    private static String verifier(String id) {
        if (id == null || !id.matches("\\d{1,18}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Identifiant etudiant invalide : " + id);
        }
        return id;
    }
}
