package study_community_service.api;

import jakarta.validation.constraints.*;
import study_community_service.domain.*;
import java.time.LocalDateTime;

/** Contrats JSON (DTO de requete / reponse) partages par les controleurs REST. */
public final class Requests {
    private Requests() {}

    // ----- Matiere -----
    public record MatiereCreate(@NotBlank @Size(max = 25) String code,
                                @NotBlank @Size(max = 120) String nom,
                                @NotBlank @Size(max = 50) String niveau) {}

    // ----- GroupeEtude -----
    public record GroupeCreate(@NotNull Long matiereId, @NotBlank @Size(max = 140) String nom,
            @Size(max = 3000) String description, @Min(2) @Max(200) int capaciteMax,
            @NotNull VisibiliteGroupe visibilite) {}
    public record GroupeUpdate(@NotBlank @Size(max = 140) String nom, @Size(max = 3000) String description,
            @Min(2) @Max(200) int capaciteMax, @NotNull VisibiliteGroupe visibilite) {}

    // ----- AdhesionGroupe -----
    public record AdhesionDecision(@NotNull Boolean accepter) {}
    public record RoleChange(@NotNull RoleMembre role) {}

    // ----- MessageGroupe -----
    public record MessageCreate(@NotBlank @Size(max = 4000) String contenu) {}

    // ----- SeanceRevision -----
    public record SeanceCreate(@NotNull Long groupeId, @NotBlank @Size(max = 160) String titre,
            @Size(max = 3000) String description, @NotNull LocalDateTime debut,
            @NotNull LocalDateTime fin, @NotNull ModeSeance mode, Long espaceId,
            @Size(max = 500) String lienVisio, @Min(1) @Max(200) int capaciteMax) {}
    public record SeanceUpdate(@NotBlank @Size(max = 160) String titre, @Size(max = 3000) String description,
            @NotNull LocalDateTime debut, @NotNull LocalDateTime fin,
            @Size(max = 500) String lienVisio, @Min(1) @Max(200) int capaciteMax) {}

    // ----- ParticipationSeance -----
    public record PresenceUpdate(@NotNull StatutParticipation statut) {}

    // ----- Vues renvoyees au front -----
    public record GroupeVue(GroupeEtude groupe, long membresActifs, String monStatut, String monRole) {}
    public record SeanceVue(SeanceRevision seance, long inscrits, String maParticipation) {}
}
