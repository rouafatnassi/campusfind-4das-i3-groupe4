package com.example.expressionservice.commentaire;

import jakarta.validation.constraints.NotBlank;

public record UpdateCommentRequest(@NotBlank String contenu) {
}
