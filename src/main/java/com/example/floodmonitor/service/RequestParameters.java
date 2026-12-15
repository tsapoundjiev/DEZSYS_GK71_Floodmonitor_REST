package com.example.floodmonitor.service;

import com.example.floodmonitor.exception.InvalidParameterException;
import com.example.floodmonitor.model.WarningLevel;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Hilfsmethoden zum Pruefen und Umwandeln von Query-Parametern.
 * Jeder Fehler wird zu einer InvalidParameterException -> 400 Bad Request mit verstaendlicher Meldung.
 */
public final class RequestParameters {

    public static final int DEFAULT_LIMIT = 100;
    public static final int MAX_LIMIT = 1000;

    private RequestParameters() {}

    /** "critical" oder "CRITICAL" -> WarningLevel.CRITICAL, null bleibt null (= kein Filter). */
    public static WarningLevel parseWarningLevel(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return WarningLevel.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidParameterException("Ungueltige Warnstufe '" + value + "'. Erlaubt sind: "
                    + Arrays.toString(WarningLevel.values()));
        }
    }

    /** ISO-8601-Zeitpunkt, z.B. 2026-05-01T08:00:00Z. null bleibt null (= keine Grenze). */
    public static Instant parseInstant(String name, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidParameterException("Ungueltiges Datumsformat fuer '" + name + "': '" + value
                    + "'. Erwartet ISO-8601, z.B. 2026-05-01T08:00:00Z");
        }
    }

    /** from darf nicht nach to liegen. */
    public static void checkRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidParameterException("Ungueltiger Zeitraum: 'from' (" + from
                    + ") liegt nach 'to' (" + to + ")");
        }
    }

    /** limit muss zwischen 1 und MAX_LIMIT liegen. null -> DEFAULT_LIMIT. */
    public static int checkLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new InvalidParameterException("Ungueltiges limit " + limit
                    + ". Erlaubt sind Werte von 1 bis " + MAX_LIMIT);
        }
        return limit;
    }
}
