package study_community_service.controller;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import study_community_service.dto.VerificationSeanceResponse;
import study_community_service.service.VerificationSeanceService;

@RestController
public class S6IntegrationController {

    private final VerificationSeanceService service;

    public S6IntegrationController(
            VerificationSeanceService service
    ) {
        this.service = service;
    }

    @GetMapping("/api/community/s6/verifier")
    public VerificationSeanceResponse verifier(
            @RequestParam Long etudiantId,
            @RequestParam Long salleId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime debut,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fin
    ) {

        return service.verifier(
                etudiantId,
                salleId,
                debut,
                fin
        );
    }
}