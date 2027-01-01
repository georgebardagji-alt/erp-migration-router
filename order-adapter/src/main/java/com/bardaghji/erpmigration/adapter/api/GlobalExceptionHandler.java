package com.bardaghji.erpmigration.adapter.api;

import com.bardaghji.erpmigration.adapter.domain.IntegrationException;
import com.bardaghji.erpmigration.adapter.domain.InvalidRequestContextException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedRuntimeException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

/** Turns exceptions into RFC 9457 Problem Details that always carry the correlation ID. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String PROBLEM_BASE_URI = "https://erp-migration.local/problems/";

    @ExceptionHandler
    public ProblemDetail handleInvalidRequest(InvalidRequestContextException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "invalid-request-context", "Invalid request", ex.getMessage(), request);
    }

    @ExceptionHandler
    public ProblemDetail handleIntegration(IntegrationException ex, HttpServletRequest request) {
        return switch (ex.outcome()) {
            case NOT_FOUND -> problem(HttpStatus.NOT_FOUND, "order-not-found",
                    "Order not found", ex.getMessage(), request);
            case UNMAPPABLE -> problem(HttpStatus.UNPROCESSABLE_CONTENT, "unmappable-order",
                    "Order cannot be mapped to the canonical model", ex.getMessage(), request);
            case ERP_UNAVAILABLE -> {
                // The cause contains the internal ERP URL: log it, never send it
                log.warn("ERP unavailable, correlationId={}", request.getHeader(OrderController.CORRELATION_ID_HEADER), ex);
                yield problem(HttpStatus.SERVICE_UNAVAILABLE, "erp-unavailable",
                        "ERP unavailable", "The ERP system did not answer correctly. Try again later.", request);
            }
            case REJECTED -> problem(HttpStatus.SERVICE_UNAVAILABLE, "shadow-rejected",
                    "Shadow call rejected", "Too many shadow calls in progress.", request);
            case SUCCESS -> throw new IllegalStateException("An exception cannot have the outcome SUCCESS", ex);
        };
    }

    /** The units table could not be read: the order may be fine, so the client can retry. */
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ProblemDetail handleDatabaseFailure(NestedRuntimeException ex, HttpServletRequest request) {
        log.error("Database unavailable, correlationId={}", request.getHeader(OrderController.CORRELATION_ID_HEADER), ex);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "database-unavailable",
                "Service unavailable", "The service is temporarily unavailable. Try again later.", request);
    }

    private ProblemDetail problem(HttpStatus status, String type, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(PROBLEM_BASE_URI + type));
        problem.setTitle(title);
        String correlationId = request.getHeader(OrderController.CORRELATION_ID_HEADER);
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId);
        }
        return problem;
    }
}
