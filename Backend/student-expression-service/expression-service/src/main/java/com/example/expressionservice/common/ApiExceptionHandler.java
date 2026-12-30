package com.example.expressionservice.common;

import com.example.expressionservice.commentaire.CommentNotFoundException;
import com.example.expressionservice.publication.PublicationNotFoundException;
import com.example.expressionservice.reaction.ReactionConflictException;
import com.example.expressionservice.reaction.ReactionNotFoundException;
import com.example.expressionservice.signalement.ReportConflictException;
import com.example.expressionservice.signalement.ReportNotFoundException;
import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({
            PublicationNotFoundException.class,
            CommentNotFoundException.class,
            ReactionNotFoundException.class,
            ReportNotFoundException.class
    })
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({ReactionConflictException.class, ReportConflictException.class})
    public ProblemDetail handleConflict(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrityConflict(DataIntegrityViolationException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "La requête viole une contrainte d'intégrité"
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(RestClientException.class)
    public ProblemDetail handleIdentityFailure(RestClientException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Impossible de vérifier votre identité auprès du service utilisateurs"
        );
    }

    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail handleUnknownUser(FeignException.NotFound exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "L'utilisateur référencé n'existe pas"
        );
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleUserManagementFailure(FeignException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Échec de la communication avec le service de gestion des utilisateurs"
        );
    }

}
