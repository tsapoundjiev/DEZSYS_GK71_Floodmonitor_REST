package com.example.floodmonitor.controller;

import com.example.floodmonitor.exception.ErrorResponse;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationList;
import com.example.floodmonitor.service.StationService;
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
 * Endpunkte fuer die Messstationen.
 *
 * produces = JSON und XML: Spring waehlt anhand des Accept-Headers das Format
 * (Content Negotiation). JSON steht zuerst und ist damit der Standard, wenn der Client
 * keinen Accept-Header schickt. Bei jedem anderen Format (z.B. text/plain) -> 406.
 *
 * Der Controller enthaelt keine Logik - er reicht nur an den Service weiter.
 * Die @Operation/@Parameter/@ApiResponse-Annotationen sind nur fuer die OpenAPI-Doku.
 */
@RestController
@RequestMapping(value = "/api/v1", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Stationen", description = "Messstationen und ihre aktuelle Warnstufe")
@ApiResponse(responseCode = "406", description = "Format nicht unterstuetzt (nur application/json oder application/xml)",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "500", description = "Interner Fehler",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    // GET /api/v1/stations?river=Donau&isActive=true&warningLevel=CRITICAL  (alle Filter optional)
    @GetMapping("/stations")
    @Operation(summary = "Alle Messstationen abrufen",
            description = "Liefert alle Stationen. Die Filter sind optional und koennen kombiniert werden.")
    @ApiResponse(responseCode = "200", description = "Liste der Stationen")
    @ApiResponse(responseCode = "400", description = "Ungueltige Warnstufe oder ungueltiger Wert fuer isActive",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public StationList getStations(
            @Parameter(description = "Nur Stationen an diesem Fluss (Gross-/Kleinschreibung egal)", example = "Donau")
            @RequestParam(name = "river", required = false) String river,
            @Parameter(description = "Nur aktive (true) oder nur deaktivierte (false) Stationen")
            @RequestParam(name = "isActive", required = false) Boolean isActive,
            @Parameter(description = "Nur Stationen mit dieser aktuellen Warnstufe",
                    schema = @Schema(allowableValues = {"NORMAL", "WARNING", "CRITICAL", "UNKNOWN"}))
            @RequestParam(name = "warningLevel", required = false) String warningLevel) {
        return new StationList(stationService.getStations(river, isActive, warningLevel));
    }

    // GET /api/v1/stations/ST-001
    @GetMapping("/stations/{stationId}")
    @Operation(summary = "Einzelne Station abrufen")
    @ApiResponse(responseCode = "200", description = "Die Station")
    @ApiResponse(responseCode = "404", description = "Station nicht gefunden",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Station getStation(
            @Parameter(description = "ID der Station", example = "ST-001")
            @PathVariable("stationId") String stationId) {
        return stationService.getStation(stationId);
    }
}
