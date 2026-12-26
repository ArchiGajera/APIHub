package com.apihub.common;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ErrorHandler {
    record ErrorBody(Instant timestamp, int status, String error, String message, String path, String correlationId) {}

    private ResponseEntity<ErrorBody> body(HttpStatus s, String message, HttpServletRequest r) {
        return ResponseEntity.status(s).body(new ErrorBody(Instant.now(), s.value(), s.name(), message,
            r.getRequestURI(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorBody> api(ApiException e, HttpServletRequest r) { return body(e.status, e.getMessage(), r); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> invalid(MethodArgumentNotValidException e, HttpServletRequest r) {
        return body(HttpStatus.BAD_REQUEST, "Check the fields you entered.", r);
    }
}
