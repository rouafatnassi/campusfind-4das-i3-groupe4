package study_community_service.service;

import feign.FeignException;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import study_community_service.client.UserManagementClient;
import study_community_service.client.RoomReservationClient;
import study_community_service.dto.EtudiantDto;
import study_community_service.dto.DisponibiliteSalleDto;
import study_community_service.dto.VerificationSeanceResponse;

@Service
public class VerificationSeanceService {

    private final UserManagementClient userClient;
    private final RoomReservationClient roomClient;

    public VerificationSeanceService(
            UserManagementClient userClient,
            RoomReservationClient roomClient
    ) {
        this.userClient = userClient;
        this.roomClient = roomClient;
    }

    public VerificationSeanceResponse verifier(
            Long etudiantId,
            Long salleId,
            LocalDateTime debut,
            LocalDateTime fin
    ) {

        if (!debut.isBefore(fin)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de début doit précéder la date de fin"
            );
        }

        try {

            // 1. Appel synchrone vers User Management
            EtudiantDto etudiant =
                    userClient.getEtudiantById(etudiantId);

            // 2. Appel synchrone vers Room Reservation
            DisponibiliteSalleDto salle =
                    roomClient.verifierDisponibilite(
                            salleId,
                            debut.toString(),
                            fin.toString()
                    );

            if (etudiant == null || etudiant.id() == null
                    || salle == null || salle.disponible() == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Réponse incomplète du service distant"
                );
            }

            String message = salle.disponible()
                    ? "La salle est disponible pour cette séance"
                    : "La salle n'est pas disponible";

            return new VerificationSeanceResponse(
                    etudiant.id(),
                    etudiant.nom(),
                    salle.salleId(),
                    salle.disponible(),
                    message
            );

        } catch (FeignException.NotFound e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Étudiant ou salle introuvable",
                    e
            );

        } catch (FeignException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Erreur de communication avec un microservice",
                    e
            );
        }
    }
}