package com.example.floodmonitor.service;

import com.example.floodmonitor.exception.ResourceNotFoundException;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import com.example.floodmonitor.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Geschaeftslogik rund um die Stationen: Abfragen, Filtern, aktuelle Warnstufe.
 * Der Controller spricht nur mit diesem Service, nie direkt mit dem Repository.
 */
@Service
public class StationService {

    private final StationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final WarningLevelService warningLevelService;

    public StationService(StationRepository stationRepository,
                          MeasurementRepository measurementRepository,
                          WarningLevelService warningLevelService) {
        this.stationRepository = stationRepository;
        this.measurementRepository = measurementRepository;
        this.warningLevelService = warningLevelService;
    }

    /**
     * Alle Stationen, optional gefiltert. Jeder Filter, der null ist, wird ignoriert.
     *
     * @param river        Flussname, Gross-/Kleinschreibung egal (z.B. "donau")
     * @param isActive     nur aktive (true) oder nur deaktivierte (false) Stationen
     * @param warningLevel aktuelle Warnstufe als Text, z.B. "CRITICAL"
     */
    public List<Station> getStations(String river, Boolean isActive, String warningLevel) {
        WarningLevel level = RequestParameters.parseWarningLevel(warningLevel);
        Instant now = Instant.now();

        return stationRepository.findAll().stream()
                .map(station -> {
                    station.setWarningLevel(currentWarningLevel(station, now));
                    return station;
                })
                .filter(station -> river == null || river.isBlank() || station.getRiver().equalsIgnoreCase(river.trim()))
                .filter(station -> isActive == null || station.getIsActive() == isActive)
                .filter(station -> level == null || station.getWarningLevel() == level)
                .toList();
    }

    /** Eine Station per ID, sonst 404. */
    public Station getStation(String stationId) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station " + stationId + " wurde nicht gefunden"));
        station.setWarningLevel(currentWarningLevel(station, Instant.now()));
        return station;
    }

    /** Aktuelle Warnstufe: auf Basis des neuesten Messwerts, UNKNOWN wenn keiner da oder zu alt. */
    public WarningLevel currentWarningLevel(Station station, Instant now) {
        Measurement latest = measurementRepository.findLatestByStationId(station.getId()).orElse(null);
        return warningLevelService.calculateCurrent(station, latest, now);
    }
}
