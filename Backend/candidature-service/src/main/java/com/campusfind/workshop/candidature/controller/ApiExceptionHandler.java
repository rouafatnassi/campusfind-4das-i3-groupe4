package com.campusfind.workshop.candidature.controller;

import com.campusfind.workshop.candidature.service.ApplicationExceptions;
import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApplicationExceptions.NotFound.class)
    public ProblemDetail handleNotFound(ApplicationExceptions.NotFound exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ApplicationExceptions.Conflict.class)
    public ProblemDetail handleConflict(ApplicationExceptions.Conflict exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ApplicationExceptions.InvalidRequest.class)
    public ProblemDetail handleInvalidRequest(ApplicationExceptions.InvalidRequest exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail handleRemoteNotFound(FeignException.NotFound exception) {
        return problem(HttpStatus.NOT_FOUND, "Candidate or job not found");
    }

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail handleDecodeFailure(DecodeException exception) {
        return problem(HttpStatus.BAD_GATEWAY, "A remote service returned an unreadable response");
    }

    @ExceptionHandler({RetryableException.class, FeignException.class})
    public ResponseEntity<ProblemDetail> handleRemoteFailure(FeignException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(problem(HttpStatus.SERVICE_UNAVAILABLE, "A required service is unavailable"));
    }

    private ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
