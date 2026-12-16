package com.greenboard.investman.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.greenboard.investman.config.RequestIdFilter;
import com.greenboard.investman.vo.common.ErrorResponseVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * Turns every error into {@link ErrorResponseVO} with a message a user can act on.
 * Internal detail (class names, parser text, SQL) is logged, never returned.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    static final String UNEXPECTED = "Something went wrong. Please try again.";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseVO> handleInvalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(", ")), request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseVO> handleInvalidParameter(ConstraintViolationException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getConstraintViolations().stream()
                .map(v -> leaf(v.getPropertyPath().toString()) + ": " + v.getMessage())
                .sorted()
                .collect(Collectors.joining(", ")), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseVO> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        String field = ex.getCause() instanceof JsonMappingException jme && !jme.getPath().isEmpty()
                ? jme.getPath().stream().map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                        .collect(Collectors.joining(".")).replace(".[", "[")
                : null;
        return build(HttpStatus.BAD_REQUEST,
                field != null ? "Request has an invalid value for " + field : "Request body is not valid JSON", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseVO> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Request has an invalid value for " + ex.getName(), request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseVO> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    /** Bad input found by a service; its message is written by our code. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseVO> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseVO> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "No endpoint " + request.getMethod() + " " + request.getRequestURI(), request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseVO> handleStatus(ResponseStatusException ex, HttpServletRequest request) {
        ResponseEntity<ErrorResponseVO> response = build(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), request);
        return ResponseEntity.status(response.getStatusCode()).headers(ex.getHeaders()).body(response.getBody());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseVO> handleUnexpected(Exception ex, HttpServletRequest request) {
        // Spring MVC's own errors (wrong method, missing parameter, unsupported media type) carry a safe status and detail.
        if (ex instanceof ErrorResponse spring && spring.getStatusCode().is4xxClientError()) {
            return build(HttpStatus.valueOf(spring.getStatusCode().value()), spring.getBody().getDetail(), request);
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED, request);
    }

    private static ResponseEntity<ErrorResponseVO> build(HttpStatus status, String message, HttpServletRequest request) {
        if (status.is4xxClientError()) {
            log.warn("{} on {} {}: {}", status.value(), request.getMethod(), request.getRequestURI(), message);
        }
        return ResponseEntity.status(status).body(ErrorResponseVO.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .requestId(MDC.get(RequestIdFilter.MDC_KEY))
                .build());
    }

    private static String leaf(String path) {
        return path.substring(path.lastIndexOf('.') + 1);
    }
}
