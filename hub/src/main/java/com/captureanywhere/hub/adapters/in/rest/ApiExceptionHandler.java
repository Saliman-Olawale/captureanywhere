package com.captureanywhere.hub.adapters.in.rest;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Writes every error as the Problem of the API contract. The answer never explains internal details. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ResponseEntity<Object> refusedRequest(RefusedRequestException exception) {
        return problem(exception.status(), HttpHeaders.EMPTY, exception.getMessage(), exception.code());
    }

    /** The database can stop during a request, but also when its transaction starts or ends. */
    @ExceptionHandler({
        DataAccessResourceFailureException.class,
        CannotCreateTransactionException.class,
        TransactionSystemException.class
    })
    ResponseEntity<Object> databaseIsDown(Exception exception) {
        // One line per request, with the cause: the stack trace is always the same.
        logger.error("The database does not answer: " + NestedExceptionUtils.getMostSpecificCause(exception));
        return problem(
                HttpStatus.SERVICE_UNAVAILABLE, HttpHeaders.EMPTY, "The hub is not available", "HUB_UNAVAILABLE");
    }

    /** Spring MVC calls this method for its own errors: unknown address, value of the wrong type... */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            return super.handleExceptionInternal(exception, body, headers, status, request);
        }
        return status.isSameCodeAs(HttpStatus.NOT_FOUND)
                ? problem(status, headers, "Not found", "NOT_FOUND")
                : problem(status, headers, "The request is not valid", "INVALID_REQUEST");
    }

    private static ResponseEntity<Object> problem(
            HttpStatusCode status, HttpHeaders headers, String title, String code) {
        ProblemDetail problem = ProblemDetail.forStatus(status);
        problem.setTitle(title);
        problem.setProperty("code", code);
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
