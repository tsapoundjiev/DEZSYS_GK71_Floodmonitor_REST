package com.example.floodmonitor.exception;

/**
 * Wird geworfen, wenn ein Query-Parameter ungueltig ist
 * (falsches Datumsformat, from nach to, ungueltige Warnstufe, limit ausserhalb des Bereichs ...).
 * Wird zu 400 Bad Request.
 */
public class InvalidParameterException extends RuntimeException {
    public InvalidParameterException(String message) {
        super(message);
    }
}
