package com.example.expressionservice.reaction;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateReactionRequest(
        @NotNull @Positive Integer utilisateurId,
        @NotNull ReactionType type
) {
}
