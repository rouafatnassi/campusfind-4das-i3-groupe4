package study_community_service.api;

import jakarta.validation.constraints.*;
import study_community_service.domain.*;
import java.time.LocalDateTime;

/** Contrats JSON partagés par les contrôleurs REST. */
public final class Requests {
    private Requests() {}

    public record MatiereCreate(@NotBlank String code, @NotBlank String nom, @NotBlank String niveau) {}
    public record GroupeCreate(@NotNull Long matiereId, @NotBlank @Size(max=140) String nom,
            @Size(max=3000) String description, @Min(2) @Max(200) int capaciteMax,
            @NotNull VisibiliteGroupe visibilite) {}
    public record GroupeUpdate(@NotBlank @Size(max=140) String nom, @Size(max=3000) String description,
            @Min(2) @Max(200) int capaciteMax, @NotNull VisibiliteGroupe visibilite) {}
    public record AdhesionDecision(@NotNull Boolean accepter) {}
    public record RoleChange(@NotNull RoleMembre role) {}
    public record MessageCreate(@NotBlank @Size(max=4000) String contenu) {}
    public record SeanceCreate(@NotNull Long groupeId, @NotBlank @Size(max=160) String titre,
            @Size(max=3000) String description, @NotNull LocalDateTime debut,
            @NotNull LocalDateTime fin, @NotNull ModeSeance mode, Long espaceId,
            @Size(max=500) String lienVisio, @Min(1) @Max(200) int capaciteMax) {}
    public record GroupeVue(GroupeEtude groupe, long membresActifs, String monStatut, String monRole) {}
    public record SeanceVue(SeanceRevision seance, long inscrits, String maParticipation) {}
}
