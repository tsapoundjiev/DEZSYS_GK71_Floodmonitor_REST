package com.example.floodmonitor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.time.Instant;

/**
 * Statistische Auswertung der Messwerte einer Station in einem Zeitraum.
 *
 * min/max/avg sind Double (nicht double), damit sie null sein koennen,
 * wenn es im Zeitraum keine Messungen gibt - 0 waere dort falsch.
 */
@JacksonXmlRootElement(localName = "statistics")
public class Statistics {
    private String stationId;
    private Instant from;                 // null = ohne Untergrenze
    private Instant to;                   // null = ohne Obergrenze
    private Double minWaterLevel;         // cm
    private Double maxWaterLevel;         // cm
    private Double avgWaterLevel;         // cm
    private Double avgFlowRate;           // m³/s
    private double totalRainfall;         // Summe der Niederschlagswerte (mm/h)
    private int measurementCount;
    private int warningCount;             // Messungen mit WARNING oder CRITICAL
    private int criticalWarningCount;     // Messungen mit CRITICAL

    public Statistics() {}

    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public Instant getFrom() { return from; }
    public void setFrom(Instant from) { this.from = from; }
    public Instant getTo() { return to; }
    public void setTo(Instant to) { this.to = to; }
    public Double getMinWaterLevel() { return minWaterLevel; }
    public void setMinWaterLevel(Double minWaterLevel) { this.minWaterLevel = minWaterLevel; }
    public Double getMaxWaterLevel() { return maxWaterLevel; }
    public void setMaxWaterLevel(Double maxWaterLevel) { this.maxWaterLevel = maxWaterLevel; }
    public Double getAvgWaterLevel() { return avgWaterLevel; }
    public void setAvgWaterLevel(Double avgWaterLevel) { this.avgWaterLevel = avgWaterLevel; }
    public Double getAvgFlowRate() { return avgFlowRate; }
    public void setAvgFlowRate(Double avgFlowRate) { this.avgFlowRate = avgFlowRate; }
    public double getTotalRainfall() { return totalRainfall; }
    public void setTotalRainfall(double totalRainfall) { this.totalRainfall = totalRainfall; }
    public int getMeasurementCount() { return measurementCount; }
    public void setMeasurementCount(int measurementCount) { this.measurementCount = measurementCount; }
    public int getWarningCount() { return warningCount; }
    public void setWarningCount(int warningCount) { this.warningCount = warningCount; }
    public int getCriticalWarningCount() { return criticalWarningCount; }
    public void setCriticalWarningCount(int criticalWarningCount) { this.criticalWarningCount = criticalWarningCount; }
}
