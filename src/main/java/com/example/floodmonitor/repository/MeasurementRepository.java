package com.example.floodmonitor.repository;

import com.example.floodmonitor.model.Measurement;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Speichert die Messwerte aller Stationen im Arbeitsspeicher.
 *
 * Pro Station gibt es eine Liste, die zeitlich sortiert ist (aelteste zuerst),
 * weil neue Messungen immer hinten angehaengt werden.
 * Daraus ergeben sich der aktuellste Messwert (letztes Element) und die Historie.
 *
 * Die Methoden sind synchronized, weil der Simulator (eigener Thread) schreibt,
 * waehrend gleichzeitig HTTP-Anfragen lesen.
 */
@Repository
public class MeasurementRepository {

    // Damit der Speicher nicht endlos waechst, werden pro Station nur so viele Werte behalten.
    // Bei 10 s Intervall sind 10.000 Werte gut 27 Stunden Historie.
    static final int MAX_MEASUREMENTS_PER_STATION = 10_000;

    private final Map<String, List<Measurement>> measurementsByStation = new HashMap<>();

    public synchronized Measurement save(Measurement measurement) {
        List<Measurement> list = measurementsByStation
                .computeIfAbsent(measurement.getStationId(), id -> new ArrayList<>());
        list.add(measurement);
        if (list.size() > MAX_MEASUREMENTS_PER_STATION) {
            list.remove(0); // aeltesten Wert verwerfen
        }
        return measurement;
    }

    /** Alle Messwerte einer Station, aelteste zuerst. Gibt eine Kopie zurueck. */
    public synchronized List<Measurement> findByStationId(String stationId) {
        return new ArrayList<>(measurementsByStation.getOrDefault(stationId, List.of()));
    }

    /** Der neueste Messwert einer Station, falls es schon einen gibt. */
    public synchronized Optional<Measurement> findLatestByStationId(String stationId) {
        List<Measurement> list = measurementsByStation.get(stationId);
        if (list == null || list.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(list.get(list.size() - 1));
    }

    /** Loescht alle Messwerte (wird in den Tests gebraucht, damit jeder Test sauber startet). */
    public synchronized void deleteAll() {
        measurementsByStation.clear();
    }
}
