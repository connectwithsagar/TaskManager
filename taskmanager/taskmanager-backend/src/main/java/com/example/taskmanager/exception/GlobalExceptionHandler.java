package com.example.taskmanager.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.slf4j.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    public record ErrorBody(String message) {}
    private ResponseEntity<ErrorBody> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorBody(message));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorBody> auth(AuthenticationException ex) { return error(HttpStatus.UNAUTHORIZED, "Invalid credentials."); }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorBody> denied(AccessDeniedException ex) { return error(HttpStatus.FORBIDDEN, "Access denied."); }
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorBody> missing(ResourceNotFoundException ex) { return error(HttpStatus.NOT_FOUND, "Resource not found."); }
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorBody> invalid(Exception ex) { return error(HttpStatus.BAD_REQUEST, "Check the supplied fields."); }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorBody> invalidArgument(IllegalArgumentException ex) { return error(HttpStatus.BAD_REQUEST, "Invalid request."); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorBody> conflict(DataIntegrityViolationException ex) { return error(HttpStatus.CONFLICT, "Account or data already exists."); }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> general(Exception ex) {
        log.warn("Unhandled request failure: {}", ex.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to complete the request.");
    }
}
