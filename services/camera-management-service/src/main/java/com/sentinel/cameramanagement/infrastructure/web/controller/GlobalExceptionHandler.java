package com.sentinel.cameramanagement.infrastructure.web.controller;

import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.exception.GatewayNotFoundException;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduz exceções de domínio para respostas RFC 7807 (application/problem+json). */
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler({
            SiteNotFoundException.class,
            CameraNotFoundException.class,
            GatewayNotFoundException.class
    })
    ProblemDetail handleNotFound(RuntimeException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Requisição inválida");
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
