package com.example.floodmonitor.controller;

import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationList;
import com.example.floodmonitor.service.StationService;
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
 */
@RestController
@RequestMapping(value = "/api/v1", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    // GET /api/v1/stations?river=Donau&isActive=true&warningLevel=CRITICAL  (alle Filter optional)
    @GetMapping("/stations")
    public StationList getStations(@RequestParam(name = "river", required = false) String river,
                                   @RequestParam(name = "isActive", required = false) Boolean isActive,
                                   @RequestParam(name = "warningLevel", required = false) String warningLevel) {
        return new StationList(stationService.getStations(river, isActive, warningLevel));
    }

    // GET /api/v1/stations/ST-001
    @GetMapping("/stations/{stationId}")
    public Station getStation(@PathVariable("stationId") String stationId) {
        return stationService.getStation(stationId);
    }
}
