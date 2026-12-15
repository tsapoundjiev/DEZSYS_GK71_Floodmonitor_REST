package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.WarningLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Berechnet die Hochwasser-Warnstufe. Das passiert immer am Server -
 * ein Client kann die Warnstufe nie selbst vorgeben.
 *
 * Regeln (Grenzwerte kommen aus der jeweiligen Station, alles in cm):
 *   Wasserstand <  warningWaterLevel                    -> NORMAL
 *   Wasserstand >= warningWaterLevel                    -> WARNING
 *   Wasserstand >= criticalWaterLevel                   -> CRITICAL
 *   kein Messwert, ungueltiger Wert oder Wert zu alt    -> UNKNOWN
 *
 * "Zu alt" heisst: aelter als warning.max-age-seconds (Standard 60 s).
 * Faellt eine Station aus, wird ihre Warnstufe also nach einer Minute UNKNOWN,
 * statt fuer immer den letzten (vielleicht falschen) Wert anzuzeigen.
 */
@Service
public class WarningLevelService {

    private final Duration maxAge;

    public WarningLevelService(@Value("${warning.max-age-seconds:60}") long maxAgeSeconds) {
        this.maxAge = Duration.ofSeconds(maxAgeSeconds);
    }

    /**
     * Warnstufe fuer einen konkreten Wasserstand an einer Station.
     * Wird vom Simulator fuer jede neue Messung aufgerufen.
     */
    public WarningLevel calculate(Station station, double waterLevel) {
        if (station == null || Double.isNaN(waterLevel) || waterLevel < 0) {
            return WarningLevel.UNKNOWN;
        }
        // Wichtig: zuerst CRITICAL pruefen, sonst wuerde jeder kritische Wert als WARNING enden
        if (waterLevel >= station.getCriticalWaterLevel()) {
            return WarningLevel.CRITICAL;
        }
        if (waterLevel >= station.getWarningWaterLevel()) {
            return WarningLevel.WARNING;
        }
        return WarningLevel.NORMAL;
    }

    /**
     * Aktuelle Warnstufe einer Station auf Basis ihres neuesten Messwerts.
     * latest darf null sein (Station hat noch nie gemessen) -> UNKNOWN.
     * "now" wird uebergeben statt intern Instant.now() zu verwenden, damit Tests
     * nicht von der echten Uhrzeit abhaengen.
     */
    public WarningLevel calculateCurrent(Station station, Measurement latest, Instant now) {
        if (latest == null || latest.getTimestamp() == null) {
            return WarningLevel.UNKNOWN;
        }
        if (Duration.between(latest.getTimestamp(), now).compareTo(maxAge) > 0) {
            return WarningLevel.UNKNOWN; // Messung ist nicht mehr aktuell
        }
        return calculate(station, latest.getWaterLevel());
    }
}
