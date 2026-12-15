package com.example.floodmonitor.service;

import com.example.floodmonitor.exception.ResourceNotFoundException;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Statistics;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Geschaeftslogik fuer Messwerte: aktuellster Wert, Historie mit Filtern, Statistik.
 */
@Service
public class MeasurementService {

    private final MeasurementRepository measurementRepository;
    private final StationService stationService;

    public MeasurementService(MeasurementRepository measurementRepository, StationService stationService) {
        this.measurementRepository = measurementRepository;
        this.stationService = stationService;
    }

    /** Neuester Messwert. 404 wenn die Station unbekannt ist oder noch nie gemessen hat. */
    public Measurement getLatest(String stationId) {
        stationService.getStation(stationId); // wirft 404 bei unbekannter Station
        return measurementRepository.findLatestByStationId(stationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fuer Station " + stationId + " gibt es noch keine Messwerte"));
    }

    /**
     * Historische Messwerte, NEUESTE ZUERST.
     * from/to sind inklusive. limit begrenzt die Anzahl (Standard 100, max. 1000).
     * Alle Parameter sind optional und kommen als Text, damit wir sie selbst pruefen koennen.
     */
    public List<Measurement> getMeasurements(String stationId, String from, String to,
                                             Integer limit, String warningLevel) {
        stationService.getStation(stationId);
        Instant fromTime = RequestParameters.parseInstant("from", from);
        Instant toTime = RequestParameters.parseInstant("to", to);
        RequestParameters.checkRange(fromTime, toTime);
        int max = RequestParameters.checkLimit(limit);
        WarningLevel level = RequestParameters.parseWarningLevel(warningLevel);

        return inRange(stationId, fromTime, toTime)
                .filter(m -> level == null || m.getWarningLevel() == level)
                .sorted(Comparator.comparing(Measurement::getTimestamp).reversed())
                .limit(max)
                .toList();
    }

    /**
     * Statistik ueber alle Messwerte im Zeitraum (ohne from/to: ueber alle gespeicherten Werte).
     *  - warningCount zaehlt WARNING und CRITICAL (= alle Warnungen)
     *  - criticalWarningCount zaehlt nur CRITICAL
     *  - totalRainfall ist die Summe der einzelnen Niederschlagswerte
     */
    public Statistics getStatistics(String stationId, String from, String to) {
        stationService.getStation(stationId);
        Instant fromTime = RequestParameters.parseInstant("from", from);
        Instant toTime = RequestParameters.parseInstant("to", to);
        RequestParameters.checkRange(fromTime, toTime);

        List<Measurement> values = inRange(stationId, fromTime, toTime).toList();

        Statistics stats = new Statistics();
        stats.setStationId(stationId);
        stats.setFrom(fromTime);
        stats.setTo(toTime);
        stats.setMeasurementCount(values.size());
        if (values.isEmpty()) {
            return stats; // min/max/avg bleiben null, Zaehler bleiben 0
        }
        stats.setMinWaterLevel(values.stream().mapToDouble(Measurement::getWaterLevel).min().getAsDouble());
        stats.setMaxWaterLevel(values.stream().mapToDouble(Measurement::getWaterLevel).max().getAsDouble());
        stats.setAvgWaterLevel(round1(values.stream().mapToDouble(Measurement::getWaterLevel).average().getAsDouble()));
        stats.setAvgFlowRate(round1(values.stream().mapToDouble(Measurement::getFlowRate).average().getAsDouble()));
        stats.setTotalRainfall(round1(values.stream().mapToDouble(Measurement::getRainfall).sum()));
        stats.setWarningCount((int) values.stream()
                .filter(m -> m.getWarningLevel() == WarningLevel.WARNING || m.getWarningLevel() == WarningLevel.CRITICAL)
                .count());
        stats.setCriticalWarningCount((int) values.stream()
                .filter(m -> m.getWarningLevel() == WarningLevel.CRITICAL)
                .count());
        return stats;
    }

    private Stream<Measurement> inRange(String stationId, Instant from, Instant to) {
        return measurementRepository.findByStationId(stationId).stream()
                .filter(m -> from == null || !m.getTimestamp().isBefore(from))
                .filter(m -> to == null || !m.getTimestamp().isAfter(to));
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
