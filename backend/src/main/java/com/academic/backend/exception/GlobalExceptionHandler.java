package com.academic.backend.exception;

import com.academic.backend.dto.ApiErrorResponse;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        ApiErrorResponse response = new ApiErrorResponse(
                400,
                "Please correct the highlighted fields.",
                fieldErrors
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException exception
    ) {
        String message = exception.getReason() != null
                ? exception.getReason()
                : "The request could not be completed.";

        ApiErrorResponse response = new ApiErrorResponse(
                exception.getStatusCode().value(),
                message,
                Map.of()
        );

        return ResponseEntity
                .status(exception.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUploadTooLarge(
            MaxUploadSizeExceededException exception
    ) {
        ApiErrorResponse response = new ApiErrorResponse(
                413,
                "The upload is too large. Select a photograph under 2 MB.",
                Map.of()
        );

        return ResponseEntity.status(413).body(response);
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException exception
    ) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraint = violation.getConstraintName();

                if (constraint != null) {
                    // MySQL may qualify the constraint with a table name.
                    constraint = constraint.replace("`", "")
                            .replace("'", "");

                    constraint = constraint.substring(
                            constraint.lastIndexOf('.') + 1
                    );

                    String field;
                    String message;

                    switch (constraint) {
                        case "uq_employees_employee_id" -> {
                            field = "employeeId";
                            message = "This employee ID is already assigned.";
                        }
                        case "uq_employees_email" -> {
                            field = "email";
                            message = "This email is already assigned.";
                        }
                        default -> {
                            throw exception;
                        }
                    }

                    return ResponseEntity.status(409).body(
                            new ApiErrorResponse(
                                    409,
                                    message,
                                    Map.of(field, message)
                            )
                    );
                }
            }

            cause = cause.getCause();
        }

        throw exception;
    }
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleOptimisticLock(OptimisticLockingFailureException exception) {
        return ResponseEntity.status(409).body(
                new ApiErrorResponse(
                        409,
                        "This faculty record was changed by another admin. " + "Reload it before saving again.",
                        Map.of()
                )
        );
    }
}