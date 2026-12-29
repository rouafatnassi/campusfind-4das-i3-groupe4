package com.example.expressionservice.signalement;

import jakarta.validation.constraints.NotNull;

public record UpdateVisibilityRequest(@NotNull ContentVisibility visibilite) {
}
