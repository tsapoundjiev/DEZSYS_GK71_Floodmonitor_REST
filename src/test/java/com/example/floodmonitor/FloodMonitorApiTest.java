package com.example.floodmonitor;

import com.example.floodmonitor.model.Measurement;
import com.example.floodmonitor.model.StationStatus;
import com.example.floodmonitor.model.WarningLevel;
import com.example.floodmonitor.repository.MeasurementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

/**
 * Tests der REST-Schnittstelle ueber MockMvc (echte Spring-Anwendung, aber ohne echten Server).
 *
 * simulation.enabled=false: der Simulator erzeugt KEINE Zufallswerte.
 * Jeder Test legt seine Messwerte selbst an -> die Tests koennen nicht zufaellig fehlschlagen.
 *
 * Stationen aus dem StationRepository (Grenzwerte in cm):
 *   ST-001 Wien (Donau): Warnwert 450, kritisch 600
 *   ST-005 Innsbruck (Inn): deaktiviert
 */
@SpringBootTest(properties = "simulation.enabled=false")
@AutoConfigureMockMvc
class FloodMonitorApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MeasurementRepository measurementRepository;

    @BeforeEach
    void clearMeasurements() {
        measurementRepository.deleteAll();
    }

    /** Legt einen Messwert fuer eine Station an. */
    private void addMeasurement(String stationId, Instant time, double waterLevel, WarningLevel level) {
        measurementRepository.save(new Measurement(stationId, time, waterLevel, 0.5 * Math.pow(waterLevel, 1.5),
                0.0, 12.0, 90, StationStatus.ONLINE, level));
    }

    // ---------- Stationen ----------

    @Test
    void getAllStationsAsJson() throws Exception {
        mockMvc.perform(get("/api/v1/stations").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.count").value(5))
                .andExpect(jsonPath("$.stations[0].id").value("ST-001"))
                .andExpect(jsonPath("$.stations[0].river").value("Donau"));
    }

    @Test
    void getAllStationsAsXml() throws Exception {
        mockMvc.perform(get("/api/v1/stations").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(xpath("/stations/count").string("5"))
                .andExpect(xpath("/stations/station[1]/id").string("ST-001"))
                .andExpect(xpath("/stations/station[1]/location/latitude").exists());
    }

    @Test
    void jsonIsDefaultWithoutAcceptHeader() throws Exception {
        mockMvc.perform(get("/api/v1/stations"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void getExistingStation() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("ST-001"))
                .andExpect(jsonPath("$.name").value("Wien"))
                .andExpect(jsonPath("$.warningWaterLevel").value(450.0))
                .andExpect(jsonPath("$.isActive").value(true));
    }

    @Test
    void getUnknownStationReturns404WithErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-999").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value(containsString("ST-999")))
                .andExpect(jsonPath("$.path").value("/api/v1/stations/ST-999"));
    }

    @Test
    void errorResponseIsAlsoAvailableAsXml() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-999").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotFound())
                .andExpect(xpath("/error/status").string("404"));
    }

    @Test
    void filterStationsByRiverAndActive() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("river", "donau"))
                .andExpect(jsonPath("$.count").value(2));
        mockMvc.perform(get("/api/v1/stations").param("isActive", "false"))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.stations[0].id").value("ST-005"));
    }

    // ---------- Messwerte ----------

    @Test
    void getLatestMeasurement() throws Exception {
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:00Z"), 300.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:10Z"), 301.5, WarningLevel.NORMAL);

        mockMvc.perform(get("/api/v1/stations/ST-001/measurements/latest").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value("ST-001"))
                .andExpect(jsonPath("$.timestamp").value("2026-05-01T08:00:10Z"))
                .andExpect(jsonPath("$.waterLevel").value(301.5));
    }

    @Test
    void latestMeasurementAsXmlHasMeasurementRoot() throws Exception {
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:00Z"), 300.0, WarningLevel.NORMAL);

        mockMvc.perform(get("/api/v1/stations/ST-001/measurements/latest").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(xpath("/measurement/waterLevel").string("300.0"))
                .andExpect(xpath("/measurement/warningLevel").string("NORMAL"));
    }

    @Test
    void latestMeasurementWithoutDataReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-005/measurements/latest"))
                .andExpect(status().isNotFound());
    }

    @Test
    void filterMeasurementsByTimeRange() throws Exception {
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:00Z"), 300.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T09:00:00Z"), 310.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T10:00:00Z"), 320.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T11:00:00Z"), 330.0, WarningLevel.NORMAL);

        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("from", "2026-05-01T08:30:00Z")
                        .param("to", "2026-05-01T10:30:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2))
                // neueste zuerst
                .andExpect(jsonPath("$.measurements[0].timestamp").value("2026-05-01T10:00:00Z"))
                .andExpect(jsonPath("$.measurements[1].timestamp").value("2026-05-01T09:00:00Z"));
    }

    @Test
    void filterMeasurementsByWarningLevel() throws Exception {
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:00Z"), 300.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T09:00:00Z"), 500.0, WarningLevel.WARNING);

        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("warningLevel", "WARNING"))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.measurements[0].waterLevel").value(500.0));
    }

    @Test
    void invalidTimeRangeReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements")
                        .param("from", "2026-05-01T12:00:00Z")
                        .param("to", "2026-05-01T08:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("from")));
    }

    @Test
    void invalidDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("from", "gestern"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidWarningLevelReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("warningLevel", "ORANGE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void maximumLimitIsAccepted() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "1000"))
                .andExpect(status().isOk());
    }

    @Test
    void limitAboveMaximumOrBelowOneReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "1001"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "-5"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void limitRestrictsNumberOfMeasurements() throws Exception {
        Instant start = Instant.parse("2026-05-01T08:00:00Z");
        for (int i = 0; i < 10; i++) {
            addMeasurement("ST-001", start.plusSeconds(10L * i), 300.0, WarningLevel.NORMAL);
        }
        mockMvc.perform(get("/api/v1/stations/ST-001/measurements").param("limit", "3"))
                .andExpect(jsonPath("$.count").value(3));
    }

    // ---------- Format ----------

    @Test
    void unsupportedFormatReturns406() throws Exception {
        mockMvc.perform(get("/api/v1/stations").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());
    }

    // ---------- Warnstufen ueber die API ----------
    // Die aktuelle Warnstufe einer Station wird vom Server aus dem neuesten Messwert berechnet.

    @Test
    void stationWarningLevelNormal() throws Exception {
        addMeasurement("ST-001", Instant.now().truncatedTo(ChronoUnit.SECONDS), 449.9, WarningLevel.NORMAL);
        mockMvc.perform(get("/api/v1/stations/ST-001"))
                .andExpect(jsonPath("$.warningLevel").value("NORMAL"));
    }

    @Test
    void stationWarningLevelWarning() throws Exception {
        addMeasurement("ST-001", Instant.now().truncatedTo(ChronoUnit.SECONDS), 450.0, WarningLevel.WARNING);
        mockMvc.perform(get("/api/v1/stations/ST-001"))
                .andExpect(jsonPath("$.warningLevel").value("WARNING"));
    }

    @Test
    void stationWarningLevelCriticalAndAlert() throws Exception {
        addMeasurement("ST-001", Instant.now().truncatedTo(ChronoUnit.SECONDS), 650.0, WarningLevel.CRITICAL);

        mockMvc.perform(get("/api/v1/stations/ST-001"))
                .andExpect(jsonPath("$.warningLevel").value("CRITICAL"));
        mockMvc.perform(get("/api/v1/stations").param("warningLevel", "CRITICAL"))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.stations[0].id").value("ST-001"));
        mockMvc.perform(get("/api/v1/alerts"))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.alerts[0].stationId").value("ST-001"))
                .andExpect(jsonPath("$.alerts[0].warningLevel").value("CRITICAL"));
    }

    @Test
    void stationWithoutMeasurementIsUnknown() throws Exception {
        mockMvc.perform(get("/api/v1/stations/ST-005"))
                .andExpect(jsonPath("$.warningLevel").value("UNKNOWN"));
    }

    // ---------- Statistik ----------

    @Test
    void statisticsAreCalculated() throws Exception {
        addMeasurement("ST-001", Instant.parse("2026-05-01T08:00:00Z"), 300.0, WarningLevel.NORMAL);
        addMeasurement("ST-001", Instant.parse("2026-05-01T09:00:00Z"), 500.0, WarningLevel.WARNING);
        addMeasurement("ST-001", Instant.parse("2026-05-01T10:00:00Z"), 700.0, WarningLevel.CRITICAL);

        mockMvc.perform(get("/api/v1/stations/ST-001/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measurementCount").value(3))
                .andExpect(jsonPath("$.minWaterLevel").value(300.0))
                .andExpect(jsonPath("$.maxWaterLevel").value(700.0))
                .andExpect(jsonPath("$.avgWaterLevel").value(500.0))
                .andExpect(jsonPath("$.warningCount").value(2))
                .andExpect(jsonPath("$.criticalWarningCount").value(1));
    }
}
