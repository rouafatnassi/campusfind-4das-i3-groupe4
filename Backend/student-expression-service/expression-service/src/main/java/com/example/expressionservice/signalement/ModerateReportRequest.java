package com.example.expressionservice.signalement;

import jakarta.validation.constraints.NotNull;

public record ModerateReportRequest(
        @NotNull ReportStatus statut,
        boolean masquerContenu
) {
}
