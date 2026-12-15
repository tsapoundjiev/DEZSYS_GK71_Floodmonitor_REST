package com.example.floodmonitor.controller;

import com.example.floodmonitor.model.AlertList;
import com.example.floodmonitor.service.AlertService;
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
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    // GET /api/v1/alerts?warningLevel=CRITICAL&river=Donau  (beide Filter optional)
    @GetMapping("/alerts")
    public AlertList getAlerts(@RequestParam(name = "warningLevel", required = false) String warningLevel,
                               @RequestParam(name = "river", required = false) String river) {
        return new AlertList(alertService.getAlerts(warningLevel, river));
    }
}
