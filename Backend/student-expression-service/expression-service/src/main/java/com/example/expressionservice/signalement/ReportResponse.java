package com.example.expressionservice.signalement;

import java.time.Instant;

public record ReportResponse(
        Long id,
        Integer auteurId,
        ReportTargetType targetType,
        Long targetId,
        String motif,
        ReportStatus statut,
        Instant dateCreation,
        Instant dateTraitement
) {
    public static ReportResponse from(Signalement report) {
        return new ReportResponse(
                report.getId(),
                report.getAuteurId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getMotif(),
                report.getStatut(),
                report.getDateCreation(),
                report.getDateTraitement()
        );
    }
}
