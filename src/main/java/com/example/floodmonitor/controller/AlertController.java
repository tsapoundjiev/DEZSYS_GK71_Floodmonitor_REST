package com.example.floodmonitor.controller;

import com.example.floodmonitor.exception.ErrorResponse;
import com.example.floodmonitor.model.AlertList;
import com.example.floodmonitor.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpunkt fuer die aktuellen Hochwasserwarnungen.
 */
@RestController
@RequestMapping(value = "/api/v1", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Warnungen", description = "Aktuelle Hochwasserwarnungen")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    // GET /api/v1/alerts?warningLevel=CRITICAL&river=Donau  (beide Filter optional)
    @GetMapping("/alerts")
    @Operation(summary = "Aktuelle Warnungen abrufen",
            description = "Ohne Filter: alle Stationen mit aktueller Warnstufe WARNING oder CRITICAL. "
                    + "Mit warningLevel: genau diese Stufe (UNKNOWN zeigt z.B. ausgefallene Stationen).")
    @ApiResponse(responseCode = "200", description = "Liste der Warnungen")
    @ApiResponse(responseCode = "400", description = "Ungueltige Warnstufe",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "406", description = "Format nicht unterstuetzt (nur application/json oder application/xml)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "500", description = "Interner Fehler",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public AlertList getAlerts(
            @Parameter(description = "Nur Warnungen dieser Stufe",
                    schema = @Schema(allowableValues = {"NORMAL", "WARNING", "CRITICAL", "UNKNOWN"}))
            @RequestParam(name = "warningLevel", required = false) String warningLevel,
            @Parameter(description = "Nur Stationen an diesem Fluss", example = "Donau")
            @RequestParam(name = "river", required = false) String river) {
        return new AlertList(alertService.getAlerts(warningLevel, river));
    }
}
