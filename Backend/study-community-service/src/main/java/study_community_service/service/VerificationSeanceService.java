package study_community_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import study_community_service.api.ApiException;
import study_community_service.client.RoomReservationClient;
import study_community_service.dto.EtudiantDto;
import study_community_service.dto.SalleDto;
import study_community_service.dto.VerificationSeanceResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Demonstration de la communication synchrone (atelier 3) : trois appels OpenFeign.
 *  1. MS1 : l'etudiant existe-t-il ?               GET /api/users/{id}
 *  2. MS2 : la salle existe-t-elle et est-elle active ? GET /api/study-spaces/{id}
 *  3. MS2 : la salle est-elle deja reservee ?       GET /api/reservations
 * Les erreurs Feign (404 / 503 / 502) sont traduites dans ApiErrors.
 */
@Service
public class VerificationSeanceService {

    private final Annuaire annuaire;
    private final RoomReservationClient roomClient;

    public VerificationSeanceService(Annuaire annuaire, RoomReservationClient roomClient) {
        this.annuaire = annuaire;
        this.roomClient = roomClient;
    }

    public VerificationSeanceResponse verifier(String etudiantId, Long salleId,
                                               LocalDateTime debut, LocalDateTime fin) {
        if (!debut.isBefore(fin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de debut doit preceder la date de fin.");
        }

        // 1. Appel synchrone vers User Management (MS1)
        EtudiantDto etudiant = annuaire.profil(etudiantId);

        // 2. Appel synchrone vers Room Reservation (MS2) : la salle
        SalleDto salle = roomClient.salle(salleId);
        if (salle == null || salle.id() == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Reponse incomplete de Room Reservation.");
        }

        // 3. Appel synchrone vers Room Reservation (MS2) : les reservations confirmees qui chevauchent le creneau
        boolean active = "ACTIVE".equals(salle.status());
        boolean occupee = roomClient.reservations().stream()
                .filter(r -> salleId.equals(r.studySpaceId()) && "CONFIRMED".equals(r.status()))
                .filter(r -> LocalDate.parse(r.reservationDate()).equals(debut.toLocalDate()))
                .anyMatch(r -> LocalTime.parse(r.startTime()).isBefore(fin.toLocalTime())
                        && LocalTime.parse(r.endTime()).isAfter(debut.toLocalTime()));

        boolean disponible = active && !occupee;
        String message = !active ? "La salle " + salle.name() + " n'est pas reservable (" + salle.status() + ")"
                : occupee ? "La salle " + salle.name() + " est deja reservee sur ce creneau"
                : "La salle " + salle.name() + " est disponible pour cette seance";

        return new VerificationSeanceResponse(etudiant.id(), etudiant.nom(), salle.id(), disponible, message);
    }
}
