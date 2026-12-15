package com.example.floodmonitor.repository;

import com.example.floodmonitor.model.Location;
import com.example.floodmonitor.model.Station;
import com.example.floodmonitor.model.StationStatus;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Speichert alle Messstationen im Arbeitsspeicher (keine Datenbank).
 *
 * Das Repository ist NUR fuer den Datenzugriff zustaendig: speichern, laden, suchen.
 * Es enthaelt keine Geschaeftslogik - die gehoert in die Service-Klassen.
 */
@Repository
public class StationRepository {

    // LinkedHashMap: schneller Zugriff per ID und die Einfuegereihenfolge bleibt erhalten
    private final Map<String, Station> stations = new LinkedHashMap<>();

    public StationRepository() {
        // Wasserstaende in cm: normal, Warnwert, kritischer Wert
        save(new Station("ST-001", "Wien", "Donau", new Location(48.2167, 16.3833),
                250, 450, 600, true, StationStatus.ONLINE));
        save(new Station("ST-002", "Linz", "Donau", new Location(48.3069, 14.2858),
                300, 500, 650, true, StationStatus.ONLINE));
        save(new Station("ST-003", "Salzburg", "Salzach", new Location(47.8095, 13.0550),
                150, 450, 600, true, StationStatus.ONLINE));
        save(new Station("ST-004", "Graz", "Mur", new Location(47.0707, 15.4395),
                120, 300, 400, true, StationStatus.ONLINE));
        // Absichtlich deaktiviert: zeigt, dass inaktive Stationen keine Messungen bekommen
        // und ihre Warnstufe deshalb UNKNOWN ist. Praktisch auch fuer den Filter ?isActive=false.
        save(new Station("ST-005", "Innsbruck", "Inn", new Location(47.2692, 11.4041),
                200, 450, 550, false, StationStatus.OFFLINE));
    }

    public synchronized List<Station> findAll() {
        return new ArrayList<>(stations.values());
    }

    public synchronized Optional<Station> findById(String id) {
        return Optional.ofNullable(stations.get(id));
    }

    public synchronized boolean existsById(String id) {
        return stations.containsKey(id);
    }

    public synchronized Station save(Station station) {
        stations.put(station.getId(), station);
        return station;
    }
}
