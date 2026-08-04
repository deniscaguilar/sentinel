package com.sentinel.analyticsapi.infrastructure.web.controller;

import com.sentinel.analyticsapi.domain.exception.HistoricalQueryNotFoundException;
import com.sentinel.analyticsapi.domain.exception.UpstreamServiceUnavailableException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduz exceções para respostas RFC 7807 (application/problem+json). */
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleBadRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(HistoricalQueryNotFoundException.class)
    ProblemDetail handleNotFound(HistoricalQueryNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(UpstreamServiceUnavailableException.class)
    ProblemDetail handleUpstreamUnavailable(UpstreamServiceUnavailableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
}
