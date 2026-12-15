package com.example.floodmonitor.controller;

import com.example.floodmonitor.exception.ErrorResponse;
import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.MeasurementList;
import com.example.floodmonitor.model.Statistics;
import com.example.floodmonitor.service.MeasurementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Messwerte", description = "Aktuelle und historische Messwerte, Statistik")
@ApiResponse(responseCode = "404", description = "Station nicht gefunden",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "406", description = "Format nicht unterstuetzt (nur application/json oder application/xml)",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "500", description = "Interner Fehler",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class MeasurementController {

    private final MeasurementService measurementService;

    public MeasurementController(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    // GET /api/v1/stations/ST-001/measurements/latest
    @GetMapping("/measurements/latest")
    @Operation(summary = "Aktuellsten Messwert abrufen",
            description = "404, wenn die Station unbekannt ist oder noch keine Messwerte hat.")
    @ApiResponse(responseCode = "200", description = "Der neueste Messwert")
    public Measurement getLatest(
            @Parameter(description = "ID der Station", example = "ST-001")
            @PathVariable("stationId") String stationId) {
        return measurementService.getLatest(stationId);
    }

    // GET /api/v1/stations/ST-001/measurements?from=2026-05-01T08:00:00Z&to=2026-05-01T12:00:00Z&limit=100&warningLevel=WARNING
    // from/to/warningLevel als String, damit der Service sie pruefen und eine klare Fehlermeldung geben kann.
    // limit als Integer: "abc" fuehrt automatisch zu einem 400 (siehe GlobalExceptionHandler).
    @GetMapping("/measurements")
    @Operation(summary = "Historische Messwerte abrufen",
            description = "Neueste zuerst. Alle Filter sind optional, from und to sind inklusive.")
    @ApiResponse(responseCode = "200", description = "Liste der Messwerte")
    @ApiResponse(responseCode = "400",
            description = "Ungueltiges Datumsformat, from nach to, ungueltige Warnstufe oder limit ausserhalb 1-1000",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public MeasurementList getMeasurements(
            @Parameter(description = "ID der Station", example = "ST-001")
            @PathVariable("stationId") String stationId,
            @Parameter(description = "Beginn des Zeitraums (ISO-8601)", example = "2026-05-01T08:00:00Z")
            @RequestParam(name = "from", required = false) String from,
            @Parameter(description = "Ende des Zeitraums (ISO-8601)", example = "2026-05-01T12:00:00Z")
            @RequestParam(name = "to", required = false) String to,
            @Parameter(description = "Maximale Anzahl Messwerte",
                    schema = @Schema(minimum = "1", maximum = "1000", defaultValue = "100"))
            @RequestParam(name = "limit", required = false) Integer limit,
            @Parameter(description = "Nur Messwerte mit dieser Warnstufe",
                    schema = @Schema(allowableValues = {"NORMAL", "WARNING", "CRITICAL", "UNKNOWN"}))
            @RequestParam(name = "warningLevel", required = false) String warningLevel) {
        return new MeasurementList(stationId,
                measurementService.getMeasurements(stationId, from, to, limit, warningLevel));
    }

    // GET /api/v1/stations/ST-001/statistics?from=...&to=...
    @GetMapping("/statistics")
    @Operation(summary = "Statistik der Messwerte abrufen",
            description = "Minimum, Maximum und Durchschnitt des Wasserstands, durchschnittlicher Durchfluss, "
                    + "Summe des Niederschlags, Anzahl Messungen, Warnungen (WARNING + CRITICAL) und kritische Warnungen.")
    @ApiResponse(responseCode = "200", description = "Die Statistik")
    @ApiResponse(responseCode = "400", description = "Ungueltiges Datumsformat oder from nach to",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Statistics getStatistics(
            @Parameter(description = "ID der Station", example = "ST-001")
            @PathVariable("stationId") String stationId,
            @Parameter(description = "Beginn des Zeitraums (ISO-8601)", example = "2026-05-01T08:00:00Z")
            @RequestParam(name = "from", required = false) String from,
            @Parameter(description = "Ende des Zeitraums (ISO-8601)", example = "2026-05-01T12:00:00Z")
            @RequestParam(name = "to", required = false) String to) {
        return measurementService.getStatistics(stationId, from, to);
    }
}
