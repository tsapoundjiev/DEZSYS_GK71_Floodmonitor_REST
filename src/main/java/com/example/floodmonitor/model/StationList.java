package com.example.floodmonitor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/**
 * Huelle um eine Liste von Stationen.
 *
 * Warum nicht einfach List<Station> zurueckgeben? Weil Jackson daraus in XML
 * <List><item>...</item></List> macht. Mit dieser Klasse wird es sauber:
 *   XML:  <stations><count>4</count><station>...</station><station>...</station></stations>
 *   JSON: {"count": 4, "stations": [ {...}, {...} ]}
 * Die @JacksonXml...-Annotationen wirken nur auf XML, JSON ignoriert sie.
 */
@JacksonXmlRootElement(localName = "stations")
public class StationList {
    private int count;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "station")
    private List<Station> stations;

    public StationList() {}

    public StationList(List<Station> stations) {
        this.stations = stations;
        this.count = stations.size();
    }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public List<Station> getStations() { return stations; }
    public void setStations(List<Station> stations) { this.stations = stations; }
}
