package com.example.expressionservice.reaction;

import jakarta.validation.constraints.NotNull;

public record UpdateReactionRequest(@NotNull ReactionType type) {
}
