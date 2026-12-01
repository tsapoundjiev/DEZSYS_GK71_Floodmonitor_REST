package com.example.floodmonitor.service;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SimulationService {

    // Vorerst einfach eine feste Liste. Kommt spaeter ins Repository.
    private final List<Station> stations = new ArrayList<>();

    public SimulationService() {
        // Wasserstaende in cm: normal, Warnwert, kritischer Wert
        stations.add(new Station("ST-001", "Wien", "Donau", new Location(48.2167, 16.3833),
                250, 450, 600, true, StationStatus.ONLINE));
        stations.add(new Station("ST-002", "Linz", "Donau", new Location(48.3069, 14.2858),
                300, 500, 650, true, StationStatus.ONLINE));
        stations.add(new Station("ST-003", "Salzburg", "Salzach", new Location(47.8095, 13.0550),
                150, 450, 600, true, StationStatus.ONLINE));
        stations.add(new Station("ST-004", "Graz", "Mur", new Location(47.0707, 15.4395),
                120, 300, 400, true, StationStatus.ONLINE));
        stations.add(new Station("ST-005", "Innsbruck", "Inn", new Location(47.2692, 11.4041),
                200, 450, 550, true, StationStatus.ONLINE));
    }

    public List<Station> getAllStations() {
        return stations;
    }

    public Optional<Station> getStationById(String id) {
        return stations.stream()
            .filter(s -> s.getId().equals(id))
            .findFirst();
    }
}
