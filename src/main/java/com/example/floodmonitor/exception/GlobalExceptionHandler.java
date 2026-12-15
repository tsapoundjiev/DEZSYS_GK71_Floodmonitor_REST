package com.example.floodmonitor.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Zentrale Fehlerbehandlung fuer ALLE Controller.
 *
 * Statt dass jeder Controller selbst try/catch macht, wirft der Code einfach eine Exception.
 * Spring sucht hier die passende @ExceptionHandler-Methode und baut daraus eine ErrorResponse.
 * Die ErrorResponse wird - wie jede andere Antwort - je nach Accept-Header als JSON oder XML geliefert.
 * Stacktraces werden nie an den Client geschickt, nur ins Server-Log geschrieben.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 - unbekannte Station oder keine Messwerte vorhanden
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // 404 - URL gibt es gar nicht (z.B. /api/v1/xyz)
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "Pfad " + request.getRequestURI() + " existiert nicht", request);
    }

    // 400 - unsere eigenen Pruefungen (Datum, Zeitraum, Warnstufe, limit)
    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameter(InvalidParameterException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // 400 - Spring konnte einen Parameter nicht umwandeln, z.B. limit=abc oder isActive=vielleicht
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String expected = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "anderer Typ";
        String message = "Parameter '" + ex.getName() + "' hat einen ungueltigen Wert '" + ex.getValue()
                + "' (erwartet: " + expected + ")";
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    // 400 - Pflichtparameter fehlt
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Parameter '" + ex.getParameterName() + "' fehlt", request);
    }

    // 405 - z.B. DELETE auf einen Endpunkt, der nur GET kann
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "HTTP-Methode " + ex.getMethod() + " wird hier nicht unterstuetzt", request);
    }

    // 406 - Client verlangt ein Format, das wir nicht liefern (z.B. Accept: text/plain).
    // Sonderfall: Die Fehlermeldung selbst kann man ja nicht im gewuenschten Format schicken.
    // Deshalb wird der Content-Type hier fix auf JSON gesetzt - dann ignoriert Spring den Accept-Header.
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleNotAcceptable(HttpMediaTypeNotAcceptableException ex, HttpServletRequest request) {
        ErrorResponse body = errorBody(HttpStatus.NOT_ACCEPTABLE,
                "Format nicht unterstuetzt. Erlaubt sind application/json und application/xml", request);
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    // 415 - Client schickt einen Body in einem Format, das wir nicht lesen koennen
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Medientyp " + ex.getContentType() + " wird nicht unterstuetzt", request);
    }

    // 500 - alles Unerwartete. Details nur ins Log, der Client bekommt eine neutrale Meldung.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unerwarteter Fehler bei {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Ein interner Fehler ist aufgetreten", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(errorBody(status, message, request));
    }

    private ErrorResponse errorBody(HttpStatus status, String message, HttpServletRequest request) {
        return new ErrorResponse(Instant.now().truncatedTo(ChronoUnit.SECONDS), status.value(),
                status.getReasonPhrase(), message, request.getRequestURI());
    }
}
