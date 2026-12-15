package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft die Simulationsregeln. Durch den festen Seed (42) sind die "Zufallswerte"
 * bei jedem Lauf gleich - der Test kann also nicht zufaellig fehlschlagen.
 */
class SimulationServiceTest {

    private StationRepository stationRepository;
    private MeasurementRepository measurementRepository;
    private SimulationService simulation;

    @BeforeEach
    void setUp() {
        stationRepository = new StationRepository();
        measurementRepository = new MeasurementRepository();
        simulation = new SimulationService(stationRepository, measurementRepository,
                new WarningLevelService(60), true, 42L);
    }

    /** Simuliert n Schritte im 10-Sekunden-Abstand fuer alle Stationen. */
    private void runSteps(int n) {
        Instant time = Instant.parse("2026-05-01T08:00:00Z");
        for (int i = 0; i < n; i++) {
            for (Station station : stationRepository.findAll()) {
                simulation.simulateStation(station, time);
            }
            time = time.plusSeconds(10);
        }
    }

    @Test
    void firstMeasurementStartsAtNormalWaterLevel() {
        Station wien = stationRepository.findById("ST-001").orElseThrow();
        Measurement first = simulation.simulateStation(wien, Instant.now()).orElseThrow();
        assertEquals(wien.getNormalWaterLevel(), first.getWaterLevel());
        assertEquals(100, first.getBatteryLevel());
    }

    @Test
    void valuesStayInValidRanges() {
        runSteps(2000);
        for (Station station : stationRepository.findAll()) {
            for (Measurement m : measurementRepository.findByStationId(station.getId())) {
                assertTrue(m.getWaterLevel() >= 0, "Wasserstand darf nicht negativ sein");
                assertTrue(m.getBatteryLevel() >= 0 && m.getBatteryLevel() <= 100, "Akku muss 0-100 % sein");
                assertTrue(m.getRainfall() >= 0, "Niederschlag darf nicht negativ sein");
                assertTrue(m.getFlowRate() >= 0, "Durchfluss darf nicht negativ sein");
            }
        }
    }

    @Test
    void waterLevelDoesNotJumpRandomly() {
        runSteps(2000);
        List<Measurement> values = measurementRepository.findByStationId("ST-001");
        for (int i = 1; i < values.size(); i++) {
            double jump = Math.abs(values.get(i).getWaterLevel() - values.get(i - 1).getWaterLevel());
            // Maximal: Regen 40 mm/h * 1 cm + 1 cm Rauschen + Rueckkehr zum Normalwert
            assertTrue(jump < 60, "Sprung von " + jump + " cm ist zu gross");
        }
    }

    @Test
    void higherWaterLevelMeansHigherFlowRate() {
        Station wien = stationRepository.findById("ST-001").orElseThrow();
        Measurement low = new Measurement("ST-001", Instant.now(), 200, 0, 0, 12, 90, StationStatus.ONLINE, null);
        Measurement high = new Measurement("ST-001", Instant.now(), 500, 0, 0, 12, 90, StationStatus.ONLINE, null);
        double flowLow = simulation.nextMeasurement(wien, low, Instant.now()).getFlowRate();
        double flowHigh = simulation.nextMeasurement(wien, high, Instant.now()).getFlowRate();
        assertTrue(flowHigh > flowLow);
    }

    @Test
    void inactiveStationGetsNoMeasurements() {
        runSteps(10);
        assertTrue(measurementRepository.findByStationId("ST-005").isEmpty());
    }

    @Test
    void lowBatteryMeansMaintenance() {
        Station wien = stationRepository.findById("ST-001").orElseThrow();
        // Akku 5 % (vorher ONLINE, also kein Akkutausch moeglich) -> naechster Wert 4 oder 5 % -> MAINTENANCE
        Measurement previous = new Measurement("ST-001", Instant.now(), 250, 0, 0, 12, 5, StationStatus.ONLINE, null);
        assertEquals(StationStatus.MAINTENANCE, simulation.nextMeasurement(wien, previous, Instant.now()).getStatus());
    }

    @Test
    void emptyBatteryMeansOffline() {
        Station wien = stationRepository.findById("ST-001").orElseThrow();
        Measurement previous = new Measurement("ST-001", Instant.now(), 250, 0, 0, 12, 0, StationStatus.ONLINE, null);
        assertEquals(StationStatus.OFFLINE, simulation.nextMeasurement(wien, previous, Instant.now()).getStatus());
    }

    @Test
    void offlineStationGetsNoMeasurements() {
        Station wien = stationRepository.findById("ST-001").orElseThrow();
        wien.setStatus(StationStatus.OFFLINE);
        assertTrue(simulation.simulateStation(wien, Instant.now()).isEmpty());
        assertTrue(measurementRepository.findByStationId("ST-001").isEmpty());
    }
}
