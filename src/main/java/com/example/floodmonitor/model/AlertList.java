package com.example.floodmonitor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/**
 * Huelle um die aktuellen Warnungen (Erklaerung siehe StationList).
 *   XML:  <alerts><count>1</count><alert>...</alert></alerts>
 *   JSON: {"count": 1, "alerts": [ {...} ]}
 */
@JacksonXmlRootElement(localName = "alerts")
public class AlertList {
    private int count;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "alert")
    private List<Alert> alerts;

    public AlertList() {}

    public AlertList(List<Alert> alerts) {
        this.alerts = alerts;
        this.count = alerts.size();
    }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public List<Alert> getAlerts() { return alerts; }
    public void setAlerts(List<Alert> alerts) { this.alerts = alerts; }
}
