package com.abn.recipes.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConflict(OptimisticLockingFailureException ex, HttpServletRequest request) {
        String detail = "Recipe was modified concurrently";
        if (ex instanceof ObjectOptimisticLockingFailureException optimistic && optimistic.getIdentifier() != null) {
            detail = detail + " with id: " + optimistic.getIdentifier();
        }
        log.warn("{} {} -> {} ({})", request.getMethod(), request.getRequestURI(),
                HttpStatus.CONFLICT.value(), detail, ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail);
    }

    @ExceptionHandler(RecipeNotFoundException.class)
    public ProblemDetail handleNotFound(RecipeNotFoundException ex, HttpServletRequest request) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Recipe not found";
        logClientError(request, HttpStatus.NOT_FOUND, message);
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, message);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ProblemDetail handleNotFound(NoSuchElementException ex, HttpServletRequest request) {
        logClientError(request, HttpStatus.NOT_FOUND, ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Not found");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
        // Can be raised anywhere below the controller, including inside the framework, so the message
        // is not guaranteed to be safe to show to a client.
        log.warn("{} {} -> {} ({})", request.getMethod(), request.getRequestURI(),
                HttpStatus.BAD_REQUEST.value(), ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Bad request");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest request) {
        logClientError(request, HttpStatus.BAD_REQUEST, ex.getMostSpecificCause().getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        logClientError(request, HttpStatus.BAD_REQUEST,
                "invalid value '" + ex.getValue() + "' for '" + ex.getName() + "'");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid value for '" + ex.getName() + "'");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + " " + fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        message = message.isEmpty() ? "Validation failed" : message;
        logClientError(request, HttpStatus.BAD_REQUEST, message);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        message = message.isEmpty() ? "Validation failed" : message;
        logClientError(request, HttpStatus.BAD_REQUEST, message);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) throws Exception {
        // Spring's own MVC exceptions already carry a status and response headers. Rethrowing hands
        // them back to the default resolvers rather than masking them as 500.
        if (ex instanceof ErrorResponse) {
            throw ex;
        }

        String errorId = UUID.randomUUID().toString();
        log.error("errorId={} {} {} -> {}", errorId, request.getMethod(), request.getRequestURI(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(), ex);

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error. Quote reference " + errorId + " when reporting it.");
        problemDetail.setProperty("errorId", errorId);
        return problemDetail;
    }

    private void logClientError(HttpServletRequest request, HttpStatus status, String detail) {
        log.warn("{} {} -> {} ({})", request.getMethod(), request.getRequestURI(), status.value(), detail);
    }
}
