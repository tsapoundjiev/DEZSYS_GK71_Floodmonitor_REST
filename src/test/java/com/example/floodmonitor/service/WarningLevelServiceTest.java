package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit-Tests der Warnstufen-Regeln (ohne Spring, laeuft in Millisekunden).
 * Teststation: Warnwert 450 cm, kritischer Wert 600 cm.
 */
class WarningLevelServiceTest {

    private final WarningLevelService service = new WarningLevelService(60);
    private final Station station = new Station("T-1", "Test", "Donau", new Location(48.0, 16.0),
            250, 450, 600, true, StationStatus.ONLINE);
    private final Instant now = Instant.parse("2026-05-01T10:00:00Z");

    private Measurement measurement(double waterLevel, Instant time) {
        return new Measurement("T-1", time, waterLevel, 0, 0, 12, 90, StationStatus.ONLINE, null);
    }

    @Test
    void belowWarningLevelIsNormal() {
        assertEquals(WarningLevel.NORMAL, service.calculate(station, 0));
        assertEquals(WarningLevel.NORMAL, service.calculate(station, 449.9));
    }

    @Test
    void fromWarningLevelIsWarning() {
        assertEquals(WarningLevel.WARNING, service.calculate(station, 450));
        assertEquals(WarningLevel.WARNING, service.calculate(station, 599.9));
    }

    @Test
    void fromCriticalLevelIsCritical() {
        assertEquals(WarningLevel.CRITICAL, service.calculate(station, 600));
        assertEquals(WarningLevel.CRITICAL, service.calculate(station, 900));
    }

    @Test
    void invalidWaterLevelIsUnknown() {
        assertEquals(WarningLevel.UNKNOWN, service.calculate(station, -1));
        assertEquals(WarningLevel.UNKNOWN, service.calculate(station, Double.NaN));
    }

    @Test
    void noMeasurementIsUnknown() {
        assertEquals(WarningLevel.UNKNOWN, service.calculateCurrent(station, null, now));
    }

    @Test
    void outdatedMeasurementIsUnknown() {
        // 61 Sekunden alt, erlaubt sind 60
        Measurement old = measurement(650, now.minusSeconds(61));
        assertEquals(WarningLevel.UNKNOWN, service.calculateCurrent(station, old, now));
    }

    @Test
    void currentMeasurementUsesThresholds() {
        Measurement fresh = measurement(650, now.minusSeconds(10));
        assertEquals(WarningLevel.CRITICAL, service.calculateCurrent(station, fresh, now));
    }
}
