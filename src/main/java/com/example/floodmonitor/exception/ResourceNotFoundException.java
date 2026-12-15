package com.example.floodmonitor.exception;

/**
 * Wird geworfen, wenn eine angefragte Ressource nicht existiert
 * (z.B. unbekannte Stations-ID). Wird zu 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
