package com.apihub.common;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandler.class);

    record ErrorBody(Instant timestamp, int status, String error, String message, String path, String correlationId) {}

    private ResponseEntity<ErrorBody> body(HttpStatus s, String message, HttpServletRequest r) {
        String id = UUID.randomUUID().toString();
        return ResponseEntity.status(s).body(new ErrorBody(Instant.now(), s.value(), s.name(), message, r.getRequestURI(), id));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorBody> api(ApiException e, HttpServletRequest r) { return body(e.status, e.getMessage(), r); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> invalid(MethodArgumentNotValidException e, HttpServletRequest r) {
        return body(HttpStatus.BAD_REQUEST, "Check the fields you entered.", r);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<ErrorBody> malformed(Exception e, HttpServletRequest r) {
        return body(HttpStatus.BAD_REQUEST, "Check the request parameters and body.", r);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorBody> methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest r) {
        return body(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed.", r);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorBody> notFound(NoResourceFoundException e, HttpServletRequest r) {
        return body(HttpStatus.NOT_FOUND, "Not found.", r);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorBody> denied(AccessDeniedException e, HttpServletRequest r) {
        return body(HttpStatus.FORBIDDEN, "Access denied.", r);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> unexpected(Exception e, HttpServletRequest r) {
        String id = UUID.randomUUID().toString();
        LOG.error("Unhandled request error [correlationId={}, type={}]", id, e.getClass().getSimpleName());
        var s = HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(s).body(new ErrorBody(Instant.now(), s.value(), s.name(),
            "Something went wrong. Try again later.", r.getRequestURI(), id));
    }
}
