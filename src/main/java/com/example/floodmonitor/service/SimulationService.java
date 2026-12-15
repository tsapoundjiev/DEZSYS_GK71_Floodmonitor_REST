package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Random;

/**
 * Simuliert die Messstationen: erzeugt fuer jede aktive Station regelmaessig einen neuen Messwert.
 *
 * Jeder neue Wert baut auf dem VORHERIGEN Messwert der Station auf, deshalb springen
 * die Werte nicht zufaellig herum, sondern ergeben einen zusammenhaengenden Verlauf.
 *
 * Simulationsregeln (pro Simulationsschritt):
 *  - Niederschlag: Regnet es, regnet es mit 97 % weiter (Staerke schwankt um -25 % bis +25 %,
 *    max. 40 mm/h). Regnet es nicht, beginnt mit 2 % ein neuer Schauer (1-10 mm/h).
 *    Unter 0,5 mm/h zaehlt als kein Regen.
 *  - Wasserstand: neu = alt
 *                       + 2 % der Differenz zum Normalwasserstand  (Fluss "beruhigt" sich)
 *                       + 1 cm pro mm/h Niederschlag              (Regen laesst den Pegel steigen)
 *                       + Zufallsschwankung von max. +/- 1 cm
 *    Der Wasserstand wird nie negativ. Erste Messung = Normalwasserstand der Station.
 *  - Durchflussmenge: Q = 0,5 * Wasserstand^1,5  (vereinfachte Pegel-Abfluss-Kurve,
 *    hoeherer Wasserstand -> deutlich hoeherer Durchfluss).
 *  - Temperatur: startet bei 12 Grad, schwankt um max. +/- 0,3 Grad, zieht leicht zurueck
 *    Richtung 12 Grad, bei Regen etwas kuehler (-0,1 Grad).
 *  - Akku: sinkt mit 20 % Wahrscheinlichkeit um 1 %, bleibt immer zwischen 0 und 100.
 *  - Status: Akku <= 10 % -> MAINTENANCE (misst weiter). In MAINTENANCE wird der Akku mit
 *    20 % Wahrscheinlichkeit pro Schritt getauscht -> 100 %, ONLINE.
 *    Akku = 0 % -> OFFLINE, ab dann werden keine Messungen mehr erzeugt.
 *  - Deaktivierte Stationen (isActive = false) und OFFLINE-Stationen bekommen keine Messungen.
 *
 * Fuer Tests: simulation.enabled=false schaltet den automatischen Lauf ab,
 * simulation.seed=<zahl> macht die "Zufallswerte" reproduzierbar.
 */
@Service
public class SimulationService {

    static final double RAIN_CONTINUE_CHANCE = 0.97;
    static final double RAIN_START_CHANCE = 0.02;
    static final double MAX_RAINFALL = 40.0;          // mm/h
    static final double RETURN_TO_NORMAL_FACTOR = 0.02;
    static final double RAIN_EFFECT_CM_PER_MM = 1.0;
    static final double MAX_NOISE_CM = 1.0;
    static final double FLOW_FACTOR = 0.5;
    static final double BATTERY_DRAIN_CHANCE = 0.2;
    static final int MAINTENANCE_BATTERY_LEVEL = 10;  // %
    static final double BATTERY_SWAP_CHANCE = 0.20;
    static final double START_TEMPERATURE = 12.0;     // Grad Celsius

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final WarningLevelService warningLevelService;
    private final boolean enabled;
    private final Random random;

    public SimulationService(StationRepository stationRepository,
                             MeasurementRepository measurementRepository,
                             WarningLevelService warningLevelService,
                             @Value("${simulation.enabled:true}") boolean enabled,
                             @Value("${simulation.seed:#{null}}") Long seed) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.warningLevelService = warningLevelService;
        this.enabled = enabled;
        this.random = (seed == null) ? new Random() : new Random(seed);
    }

    /**
     * Wird von Spring automatisch alle simulation.interval Millisekunden aufgerufen.
     * Voraussetzung: @EnableScheduling in FloodMonitorApplication.
     */
    @Scheduled(fixedRateString = "${simulation.interval:10000}")
    public void simulateAllStations() {
        if (!enabled) {
            return;
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        for (Station station : stationRepository.findAll()) {
            simulateStation(station, now);
        }
    }

    /**
     * Erzeugt einen neuen Messwert fuer eine Station und speichert ihn.
     * Gibt Optional.empty() zurueck, wenn die Station deaktiviert oder ausgefallen ist.
     */
    public Optional<Measurement> simulateStation(Station station, Instant timestamp) {
        if (!station.getIsActive() || station.getStatus() == StationStatus.OFFLINE) {
            return Optional.empty();
        }
        Measurement previous = measurementRepository
                .findLatestByStationId(station.getId())
                .orElse(null);

        Measurement next = nextMeasurement(station, previous, timestamp);

        station.setStatus(next.getStatus()); // Station uebernimmt den technischen Zustand
        stationRepository.save(station);
        measurementRepository.save(next);
        return Optional.of(next);
    }

    /**
     * Berechnet den naechsten Messwert aus dem vorherigen (previous darf null sein = erste Messung).
     * Speichert nichts - dadurch laesst sich die Logik einfach testen.
     */
    Measurement nextMeasurement(Station station, Measurement previous, Instant timestamp) {
        double rainfall = nextRainfall(previous);
        double waterLevel = nextWaterLevel(station, previous, rainfall);
        double flowRate = round1(FLOW_FACTOR * Math.pow(waterLevel, 1.5));
        double temperature = nextTemperature(previous, rainfall);
        int batteryLevel = nextBatteryLevel(previous);
        StationStatus status = statusForBattery(batteryLevel);
        WarningLevel warningLevel = warningLevelService.calculate(station, waterLevel);

        return new Measurement(station.getId(), timestamp, waterLevel, flowRate, rainfall,
                temperature, batteryLevel, status, warningLevel);
    }

    private double nextRainfall(Measurement previous) {
        double oldRain = (previous == null) ? 0.0 : previous.getRainfall();
        double rain;
        if (oldRain > 0) {
            if (random.nextDouble() < RAIN_CONTINUE_CHANCE) {
                rain = oldRain * (0.75 + random.nextDouble() * 0.5);
            } else {
                rain = 0.0; // Schauer vorbei
            }
        } else {
            rain = (random.nextDouble() < RAIN_START_CHANCE) ? 1.0 + random.nextDouble() * 9.0 : 0.0;
        }
        rain = Math.min(rain, MAX_RAINFALL);
        if (rain < 0.5) {
            rain = 0.0; // Nieselregen unter 0,5 mm/h zaehlt als "kein Regen"
        }
        return round1(rain);
    }

    private double nextWaterLevel(Station station, Measurement previous, double rainfall) {
        if (previous == null) {
            return round1(station.getNormalWaterLevel());
        }
        double old = previous.getWaterLevel();
        double backToNormal = (station.getNormalWaterLevel() - old) * RETURN_TO_NORMAL_FACTOR;
        double rainEffect = rainfall * RAIN_EFFECT_CM_PER_MM;
        double noise = (random.nextDouble() * 2 - 1) * MAX_NOISE_CM;
        return round1(Math.max(0.0, old + backToNormal + rainEffect + noise));
    }

    private double nextTemperature(Measurement previous, double rainfall) {
        if (previous == null) {
            return START_TEMPERATURE;
        }
        double old = previous.getTemperature();
        // zieht leicht Richtung Starttemperatur, damit die Werte nicht endlos wegdriften
        double t = old + (START_TEMPERATURE - old) * 0.02 + (random.nextDouble() * 2 - 1) * 0.3;
        if (rainfall > 0) {
            t -= 0.1;
        }
        return round1(Math.max(-25.0, Math.min(40.0, t)));
    }

    private int nextBatteryLevel(Measurement previous) {
        if (previous == null) {
            return 100;
        }
        if (previous.getStatus() == StationStatus.MAINTENANCE && random.nextDouble() < BATTERY_SWAP_CHANCE) {
            return 100; // Techniker hat den Akku getauscht
        }
        int battery = previous.getBatteryLevel();
        if (random.nextDouble() < BATTERY_DRAIN_CHANCE) {
            battery--;
        }
        return Math.max(0, Math.min(100, battery));
    }

    private StationStatus statusForBattery(int batteryLevel) {
        if (batteryLevel == 0) {
            return StationStatus.OFFLINE;
        }
        if (batteryLevel <= MAINTENANCE_BATTERY_LEVEL) {
            return StationStatus.MAINTENANCE;
        }
        return StationStatus.ONLINE;
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
