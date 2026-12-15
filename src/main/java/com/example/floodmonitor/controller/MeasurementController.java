package com.example.floodmonitor.controller;

import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.MeasurementList;
import com.example.floodmonitor.model.Statistics;
import com.example.floodmonitor.service.MeasurementService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpunkte fuer die Messwerte einer Station: aktuellster Wert, Historie und Statistik.
 * Die URLs haengen unter /stations/{stationId}, weil Messwerte immer zu einer Station gehoeren.
 */
@RestController
@RequestMapping(value = "/api/v1/stations/{stationId}", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public class MeasurementController {

    private final MeasurementService measurementService;

    public MeasurementController(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    // GET /api/v1/stations/ST-001/measurements/latest
    @GetMapping("/measurements/latest")
    public Measurement getLatest(@PathVariable("stationId") String stationId) {
        return measurementService.getLatest(stationId);
    }

    // GET /api/v1/stations/ST-001/measurements?from=2026-05-01T08:00:00Z&to=2026-05-01T12:00:00Z&limit=100&warningLevel=WARNING
    // from/to/warningLevel als String, damit der Service sie pruefen und eine klare Fehlermeldung geben kann.
    // limit als Integer: "abc" fuehrt automatisch zu einem 400 (siehe GlobalExceptionHandler).
    @GetMapping("/measurements")
    public MeasurementList getMeasurements(@PathVariable("stationId") String stationId,
                                           @RequestParam(name = "from", required = false) String from,
                                           @RequestParam(name = "to", required = false) String to,
                                           @RequestParam(name = "limit", required = false) Integer limit,
                                           @RequestParam(name = "warningLevel", required = false) String warningLevel) {
        return new MeasurementList(stationId,
                measurementService.getMeasurements(stationId, from, to, limit, warningLevel));
    }

    // GET /api/v1/stations/ST-001/statistics?from=...&to=...
    @GetMapping("/statistics")
    public Statistics getStatistics(@PathVariable("stationId") String stationId,
                                    @RequestParam(name = "from", required = false) String from,
                                    @RequestParam(name = "to", required = false) String to) {
        return measurementService.getStatistics(stationId, from, to);
    }
}
