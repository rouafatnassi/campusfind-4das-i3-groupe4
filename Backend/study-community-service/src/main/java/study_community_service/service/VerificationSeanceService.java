package study_community_service.service;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import study_community_service.api.ApiException;
import study_community_service.client.RoomReservationClient;
import study_community_service.client.UserManagementClient;
import study_community_service.dto.DisponibiliteSalleDto;
import study_community_service.dto.EtudiantDto;
import study_community_service.dto.VerificationSeanceResponse;

/**
 * Demonstration S6 : deux appels OpenFeign successifs (MS1 puis MS2).
 * Les erreurs Feign (404 / 503 / 502) sont traduites dans ApiErrors.
 */
@Service
public class VerificationSeanceService {

    private final UserManagementClient userClient;
    private final RoomReservationClient roomClient;

    public VerificationSeanceService(UserManagementClient userClient, RoomReservationClient roomClient) {
        this.userClient = userClient;
        this.roomClient = roomClient;
    }

    public VerificationSeanceResponse verifier(String etudiantId, Long salleId,
                                               LocalDateTime debut, LocalDateTime fin) {
        if (!debut.isBefore(fin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de debut doit preceder la date de fin.");
        }

        // 1. Appel synchrone vers User Management (MS1)
        EtudiantDto etudiant = userClient.getEtudiantById(etudiantId);

        // 2. Appel synchrone vers Room Reservation (MS2)
        DisponibiliteSalleDto salle = roomClient.verifierDisponibilite(salleId, debut.toString(), fin.toString());

        if (etudiant == null || etudiant.id() == null || salle == null || salle.disponible() == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Reponse incomplete du service distant.");
        }

        String message = salle.disponible()
                ? "La salle est disponible pour cette seance"
                : "La salle n'est pas disponible";

        return new VerificationSeanceResponse(etudiant.id(), etudiant.nom(), salle.salleId(),
                salle.disponible(), message);
    }
}
