package study_community_service.controller;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import study_community_service.dto.VerificationSeanceResponse;
import study_community_service.service.VerificationSeanceService;

@RestController
@Tag(name = "S6 - OpenFeign", description = "Demonstration de la communication synchrone avec MS1 et MS2")
public class S6IntegrationController {

    private final VerificationSeanceService service;

    public S6IntegrationController(VerificationSeanceService service) {
        this.service = service;
    }

    @GetMapping("/api/community/s6/verifier")
    @Operation(summary = "Verifier un etudiant (MS1) et la disponibilite d'une salle (MS2)")
    public VerificationSeanceResponse verifier(
            @RequestParam String etudiantId,
            @RequestParam Long salleId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return service.verifier(etudiantId, salleId, debut, fin);
    }
}
