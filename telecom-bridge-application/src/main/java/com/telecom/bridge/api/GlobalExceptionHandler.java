package com.telecom.bridge.api;

import com.telecom.bridge.domain.usecase.DiameterTimeoutException;
import com.telecom.bridge.domain.usecase.DiameterUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DiameterTimeoutException.class)
    public Mono<ProblemDetail> handleTimeout(DiameterTimeoutException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, ex.getMessage());
        problem.setTitle("Gateway Timeout");
        return Mono.just(problem);
    }

    @ExceptionHandler(DiameterUnavailableException.class)
    public Mono<ProblemDetail> handleUnavailable(DiameterUnavailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problem.setTitle("Service Unavailable");
        return Mono.just(problem);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ProblemDetail> handleValidation(WebExchangeBindException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request payload");
        problem.setTitle("Bad Request");
        return Mono.just(problem);
    }
}
