package com.example.floodmonitor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/**
 * Huelle um die historischen Messwerte einer Station (Erklaerung siehe StationList).
 *   XML:  <measurements><stationId>ST-001</stationId><count>2</count><measurement>...</measurement>...</measurements>
 *   JSON: {"stationId": "ST-001", "count": 2, "measurements": [ {...}, {...} ]}
 */
@JacksonXmlRootElement(localName = "measurements")
public class MeasurementList {
    private String stationId;
    private int count;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "measurement")
    private List<Measurement> measurements;

    public MeasurementList() {}

    public MeasurementList(String stationId, List<Measurement> measurements) {
        this.stationId = stationId;
        this.measurements = measurements;
        this.count = measurements.size();
    }

    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public List<Measurement> getMeasurements() { return measurements; }
    public void setMeasurements(List<Measurement> measurements) { this.measurements = measurements; }
}
