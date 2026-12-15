package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Alert;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Liefert die aktuellen Warnungen.
 *
 * Ohne Filter: alle Stationen, deren AKTUELLE Warnstufe WARNING oder CRITICAL ist.
 * Mit ?warningLevel=...: genau diese Stufe (z.B. UNKNOWN zeigt ausgefallene Stationen).
 * Mit ?river=...: nur Stationen an diesem Fluss.
 */
@Service
public class AlertService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final StationService stationService;

    public AlertService(StationRepository stationRepository,
                        MeasurementRepository measurementRepository,
                        StationService stationService) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.stationService = stationService;
    }

    public List<Alert> getAlerts(String warningLevel, String river) {
        WarningLevel filter = RequestParameters.parseWarningLevel(warningLevel);
        Instant now = Instant.now();
        List<Alert> alerts = new ArrayList<>();

        for (Station station : stationRepository.findAll()) {
            if (river != null && !river.isBlank() && !station.getRiver().equalsIgnoreCase(river.trim())) {
                continue;
            }
            WarningLevel level = stationService.currentWarningLevel(station, now);
            boolean matches = (filter == null)
                    ? (level == WarningLevel.WARNING || level == WarningLevel.CRITICAL)
                    : (level == filter);
            if (matches) {
                Measurement latest = measurementRepository.findLatestByStationId(station.getId()).orElse(null);
                alerts.add(new Alert(station, level, latest));
            }
        }
        return alerts;
    }
}
