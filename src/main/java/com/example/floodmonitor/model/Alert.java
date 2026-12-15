package com.example.floodmonitor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.time.Instant;

/**
 * Eine aktuelle Warnung fuer eine Station.
 * Enthaelt die Stationsdaten, die man fuer eine Warnmeldung braucht, plus den letzten Messwert.
 * timestamp und waterLevel sind null, wenn die Station noch nie gemessen hat (UNKNOWN).
 */
@JacksonXmlRootElement(localName = "alert")
public class Alert {
    private String stationId;
    private String stationName;
    private String river;
    private WarningLevel warningLevel;
    private Instant timestamp;
    private Double waterLevel;           // cm
    private double warningWaterLevel;    // cm
    private double criticalWaterLevel;   // cm

    public Alert() {}

    public Alert(Station station, WarningLevel warningLevel, Measurement latest) {
        this.stationId = station.getId();
        this.stationName = station.getName();
        this.river = station.getRiver();
        this.warningLevel = warningLevel;
        this.timestamp = latest != null ? latest.getTimestamp() : null;
        this.waterLevel = latest != null ? latest.getWaterLevel() : null;
        this.warningWaterLevel = station.getWarningWaterLevel();
        this.criticalWaterLevel = station.getCriticalWaterLevel();
    }

    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getRiver() { return river; }
    public void setRiver(String river) { this.river = river; }
    public WarningLevel getWarningLevel() { return warningLevel; }
    public void setWarningLevel(WarningLevel warningLevel) { this.warningLevel = warningLevel; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public Double getWaterLevel() { return waterLevel; }
    public void setWaterLevel(Double waterLevel) { this.waterLevel = waterLevel; }
    public double getWarningWaterLevel() { return warningWaterLevel; }
    public void setWarningWaterLevel(double warningWaterLevel) { this.warningWaterLevel = warningWaterLevel; }
    public double getCriticalWaterLevel() { return criticalWaterLevel; }
    public void setCriticalWaterLevel(double criticalWaterLevel) { this.criticalWaterLevel = criticalWaterLevel; }
}
