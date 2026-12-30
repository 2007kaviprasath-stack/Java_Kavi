package com.example.bank.web;

import com.example.bank.AccountNotFoundException;
import com.example.bank.InsufficientFundsException;
import com.example.bank.dto.ErrorResponse;

import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Account not found - HTTP 404
    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAccountNotFound(
            AccountNotFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        "ACCOUNT_NOT_FOUND",
                        ex.getMessage(),
                        "accountNumber"
                ));
    }

    // Insufficient funds - HTTP 422
    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientFunds(
            InsufficientFundsException ex) {

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new ErrorResponse(
                        "INSUFFICIENT_FUNDS",
                        ex.getMessage(),
                        "amount"
                ));
    }

    // Invalid request / business rule - HTTP 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex) {

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "BAD_REQUEST",
                        ex.getMessage(),
                        null
                ));
    }

    // Invalid state - HTTP 400
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            IllegalStateException ex) {

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "INVALID_STATE",
                        ex.getMessage(),
                        null
                ));
    }

    // Body validation errors - HTTP 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex) {

        var fieldError = ex.getBindingResult().getFieldError();

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "VALIDATION_ERROR",
                        fieldError != null ? fieldError.getDefaultMessage() : "Validation failed",
                        fieldError != null ? fieldError.getField() : null
                ));
    }

    // Param/constraint validation errors - HTTP 400
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex) {

        var first = ex.getConstraintViolations().stream().findFirst();
        String msg = first.map(v -> v.getMessage()).orElse("Constraint violation");
        String field = first.map(v -> v.getPropertyPath().toString()).orElse(null);

        return ResponseEntity.badRequest()
                .body(new ErrorResponse("VALIDATION_ERROR", msg, field));
    }

    // Missing query parameter - HTTP 400
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(
            MissingServletRequestParameterException ex) {

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "MISSING_PARAM",
                        "Required parameter: " + ex.getParameterName(),
                        ex.getParameterName()
                ));
    }

    // Invalid query/path parameter type - HTTP 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "INVALID_PARAM",
                        "Invalid value for " + ex.getName() + ": " + ex.getValue(),
                        ex.getName()
                ));
    }

    // Optimistic lock conflict (@Version) - HTTP 409
    @ExceptionHandler({
            OptimisticLockException.class,
            ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<ErrorResponse> handleOptimisticLock(Exception ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        "CONCURRENT_MODIFICATION",
                        "Account was modified by another request. Please retry.",
                        null
                ));
    }

    // Database constraint violations - HTTP 409 (duplicate) / HTTP 400 (other)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleConflict(
            DataIntegrityViolationException ex) {

        String root = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : ex.getMessage();

        String code = "CONSTRAINT_VIOLATION";
        HttpStatus status = HttpStatus.CONFLICT;

        if (root != null) {
            String lower = root.toLowerCase();
            if (lower.contains("duplicate entry")) {
                code = "DUPLICATE_ENTRY";
            } else if (lower.contains("foreign key")) {
                code = "FK_VIOLATION";
            } else if (lower.contains("data too long")) {
                code = "FIELD_TOO_LONG";
            } else if (lower.contains("cannot be null")) {
                code = "DATA_INTEGRITY_ERROR";
                status = HttpStatus.BAD_REQUEST;
            }
        }

        String message = "DUPLICATE_ENTRY".equals(code)
                ? "A record with that unique value already exists (check customer email or account number)."
                : "Database rejected the change: " + (root != null ? root : ex.getMessage());

        return ResponseEntity.status(status)
                .body(new ErrorResponse(code, message, null));
    }

    // Malformed JSON - HTTP 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleBadJson(
            HttpMessageNotReadableException ex) {

        return ResponseEntity.badRequest()
                .body(new ErrorResponse(
                        "BAD_REQUEST",
                        "Invalid request body format.",
                        null
                ));
    }

    // Missing static/route resource - HTTP 404
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            NoResourceFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("NOT_FOUND", ex.getMessage(), null));
    }

    // RBAC / Access denied - HTTP 403
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex) {

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(
                        "FORBIDDEN",
                        "You do not have permission to perform this action.",
                        null
                ));
    }

    // Unexpected server error - HTTP 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        "INTERNAL_ERROR",
                        ex.getMessage() != null ? ex.getMessage() : "Unexpected server error.",
                        null
                ));
    }
}
