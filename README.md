# DEZSYS GK7.1 – FloodMonitor REST

REST-Schnittstelle für ein Hochwasser-Frühwarnsystem mit Spring Boot. Mehrere Messstationen an österreichischen Flüssen erzeugen regelmäßig simulierte Messwerte. Die API liefert Stationen, aktuelle und historische Messwerte, Statistiken und Warnungen, wahlweise als **JSON oder XML**. Ein Webclient mit jQuery zeigt die Daten an.

## Inhalt

1. [Starten](#1-starten)
2. [Konfiguration](#2-konfiguration)
3. [Architektur](#3-architektur)
4. [Datenmodell](#4-datenmodell)
5. [Simulationsregeln](#5-simulationsregeln)
6. [Warnstufen-Regeln](#6-warnstufen-regeln)
7. [REST-Schnittstelle](#7-rest-schnittstelle)
8. [Beispiele: JSON und XML](#8-beispiele-json-und-xml)
9. [Webclient](#9-webclient)
10. [Tests](#10-tests)
11. [API-Dokumentation (OpenAPI)](#11-api-dokumentation-openapi)
12. [Fragestellungen](#12-fragestellungen)
13. [Reflexion](#13-reflexion)

---

## 1. Starten

**Voraussetzung:** Java 17 oder neuer. Gradle muss nicht installiert sein, der Gradle Wrapper ist dabei.

```bash
# Linux / macOS
./gradlew bootRun

# Windows
gradlew.bat bootRun
```

Alternativ in IntelliJ: `FloodMonitorApplication` öffnen und starten.

Danach erreichbar unter:

| Was | URL |
|---|---|
| Webclient | http://localhost:8080/ |
| REST-API | http://localhost:8080/api/v1/stations |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |

Tests ausführen:

```bash
./gradlew test        # Windows: gradlew.bat test
```

---

## 2. Konfiguration

Datei: `src/main/resources/application.properties`. Sie enthält **keine Zugangsdaten**, es gibt keine Datenbank und keine Passwörter.

```properties
server.port=8080

# Intervall zwischen zwei Messungen in Millisekunden
simulation.interval=10000
# false = keine automatischen Messungen (z.B. fuer Tests)
simulation.enabled=true

# Ist der neueste Messwert aelter als so viele Sekunden, ist die Warnstufe UNKNOWN
warning.max-age-seconds=60
```

| Eigenschaft | Standard | Bedeutung |
|---|---|---|
| `simulation.interval` | `10000` | Abstand zwischen zwei Messungen in ms |
| `simulation.enabled` | `true` | Simulator an/aus. In den Tests ist er aus. |
| `simulation.seed` | (leer) | Optional: feste Zahl macht die Zufallswerte reproduzierbar |
| `warning.max-age-seconds` | `60` | Ab diesem Alter gilt der letzte Messwert als veraltet (UNKNOWN) |

---

## 3. Architektur

Die Anwendung ist in Schichten aufgeteilt. Jede Schicht spricht nur mit der darunterliegenden.

```
  Browser (Webclient)        curl / Postman / andere Systeme
          │  HTTP GET + Accept: application/json | application/xml
          ▼
┌─────────────────────────────────────────────────────────────┐
│ Controller   StationController, MeasurementController,      │  nimmt HTTP-Anfragen an,
│              AlertController                                │  keine Geschäftslogik
├─────────────────────────────────────────────────────────────┤
│ Service      StationService, MeasurementService,            │  Filter, Validierung,
│              AlertService, WarningLevelService,             │  Statistik, Warnstufe,
│              SimulationService, RequestParameters           │  Simulation
├─────────────────────────────────────────────────────────────┤
│ Repository   StationRepository, MeasurementRepository       │  Daten im Arbeitsspeicher
└─────────────────────────────────────────────────────────────┘
          ▲
          │  wirft Exceptions
┌─────────────────────────────────────────────────────────────┐
│ Exception    GlobalExceptionHandler (@RestControllerAdvice) │  einheitliche Fehler
│              ErrorResponse, ResourceNotFound-,              │  als JSON oder XML
│              InvalidParameterException                      │
└─────────────────────────────────────────────────────────────┘
```

| Paket | Inhalt |
|---|---|
| `model` | Datenklassen und Enums (`Station`, `Location`, `Measurement`, `Statistics`, `Alert`, `WarningLevel`, `StationStatus`) und Listen-Hüllen für XML (`StationList`, `MeasurementList`, `AlertList`) |
| `repository` | Zugriff auf Stationen und Messungen. Die Daten liegen im Speicher, nach einem Neustart sind sie weg. |
| `service` | Geschäftslogik: Filter, Prüfung der Parameter, Statistik, Warnstufenberechnung, Simulation |
| `controller` | REST-Endpunkte unter `/api/v1` |
| `exception` | Zentrale Fehlerbehandlung |
| `config` | OpenAPI-Beschreibung |
| `resources/static` | Webclient (`index.html`, `css/style.css`, `js/app.js`) |

**Ablauf einer Anfrage**, Beispiel `GET /api/v1/stations/ST-001/measurements?limit=5` mit `Accept: application/xml`:

1. Spring findet über `@GetMapping` die Methode `MeasurementController.getMeasurements` und prüft, ob `application/xml` in `produces` vorkommt.
2. Der Controller ruft `MeasurementService.getMeasurements(...)` auf.
3. Der Service prüft die Parameter (Station vorhanden? Datum gültig? limit zwischen 1 und 1000?) und holt die Messwerte aus dem `MeasurementRepository`. Danach filtert, sortiert und kürzt er die Liste.
4. Der Controller gibt eine `MeasurementList` zurück. Jackson XML wandelt sie in XML um.
5. Geht etwas schief, wirft der Service eine Exception. Der `GlobalExceptionHandler` macht daraus eine `ErrorResponse` mit passendem Statuscode, ebenfalls im angefragten Format.

---

## 4. Datenmodell

```
Station 1 ─── 1 Location
   │
   └── 1 ─── * Measurement          (über stationId)

WarningLevel:  NORMAL | WARNING | CRITICAL | UNKNOWN
StationStatus: ONLINE | MAINTENANCE | OFFLINE
```

**Station**

| Feld | Typ | Beschreibung |
|---|---|---|
| `id` | String | z. B. `ST-001` |
| `name` | String | Ort der Station |
| `river` | String | Fluss |
| `location` | Location | `latitude`, `longitude` (Grad) |
| `normalWaterLevel` | double | normaler Wasserstand (cm) |
| `warningWaterLevel` | double | ab hier WARNING (cm) |
| `criticalWaterLevel` | double | ab hier CRITICAL (cm) |
| `isActive` | boolean | deaktivierte Stationen messen nicht |
| `status` | StationStatus | technischer Zustand |
| `warningLevel` | WarningLevel | aktuelle Warnstufe, **vom Server berechnet** |

**Measurement**

| Feld | Typ | Einheit |
|---|---|---|
| `stationId` | String | |
| `timestamp` | `java.time.Instant` | ISO-8601, UTC (z. B. `2026-05-01T10:15:00Z`) |
| `waterLevel` | double | cm |
| `flowRate` | double | m³/s |
| `rainfall` | double | mm/h |
| `temperature` | double | °C |
| `batteryLevel` | int | % (0–100) |
| `status` | StationStatus | |
| `warningLevel` | WarningLevel | vom Server berechnet |

**Vorhandene Stationen**

| ID | Name | Fluss | normal | Warnwert | kritisch | aktiv |
|---|---|---|---|---|---|---|
| ST-001 | Wien | Donau | 250 | 450 | 600 | ja |
| ST-002 | Linz | Donau | 300 | 500 | 650 | ja |
| ST-003 | Salzburg | Salzach | 150 | 450 | 600 | ja |
| ST-004 | Graz | Mur | 120 | 300 | 400 | ja |
| ST-005 | Innsbruck | Inn | 200 | 450 | 550 | **nein** |

ST-005 ist absichtlich deaktiviert. Daran sieht man, dass deaktivierte Stationen keine Messwerte bekommen und ihre Warnstufe deshalb `UNKNOWN` ist.

---

## 5. Simulationsregeln

Der `SimulationService` läuft alle `simulation.interval` ms (`@Scheduled`). Für jede **aktive** Station, die nicht **OFFLINE** ist, erzeugt er einen neuen Messwert. Jeder neue Wert baut auf dem **vorherigen Messwert** derselben Station auf, deshalb ändern sich die Werte nicht völlig zufällig.

| Größe | Regel (pro Schritt) |
|---|---|
| **Erste Messung** | Wasserstand = Normalwasserstand der Station, Akku 100 %, Temperatur 12 °C, kein Regen |
| **Niederschlag** | Regnet es, regnet es mit 97 % weiter, die Stärke ändert sich um −25 % bis +25 % (max. 40 mm/h). Regnet es nicht, beginnt mit 2 % ein neuer Schauer (1–10 mm/h). Unter 0,5 mm/h zählt als kein Regen. |
| **Wasserstand** | neu = alt **+ 2 % der Differenz zum Normalwasserstand** (Fluss beruhigt sich) **+ 1 cm pro mm/h Niederschlag** (Regen lässt den Pegel steigen) **± max. 1 cm Zufall**. Nie negativ. |
| **Durchfluss** | Q = 0,5 · Wasserstand^1,5, eine vereinfachte Pegel-Abfluss-Kurve. Höherer Wasserstand ergibt deutlich mehr Durchfluss. |
| **Temperatur** | ± max. 0,3 °C, zieht leicht zurück Richtung 12 °C, bei Regen 0,1 °C kühler. Begrenzt auf −25 bis 40 °C. |
| **Akku** | sinkt mit 20 % Wahrscheinlichkeit um 1 %, immer zwischen 0 und 100 |
| **Status** | Akku ≤ 10 % → **MAINTENANCE** (misst weiter). In MAINTENANCE wird der Akku mit 20 % Wahrscheinlichkeit pro Schritt getauscht (→ 100 %, ONLINE). Akku = 0 % → **OFFLINE**, danach keine Messungen mehr. |
| **Deaktiviert** | Stationen mit `isActive = false` bekommen keine Messungen. |

Mit diesen Werten sind die meisten Messungen NORMAL. Bei längerem Starkregen steigen die Pegel über den Warnwert und manchmal über den kritischen Wert und sinken danach langsam wieder.

---

## 6. Warnstufen-Regeln

Die Warnstufe wird **immer am Server berechnet** (`WarningLevelService`), ein Client kann sie nicht vorgeben. Die Grenzwerte kommen aus der jeweiligen Station.

| Bedingung | Warnstufe |
|---|---|
| Wasserstand < `warningWaterLevel` | NORMAL |
| Wasserstand ≥ `warningWaterLevel` | WARNING |
| Wasserstand ≥ `criticalWaterLevel` | CRITICAL |
| kein Messwert, ungültiger Wert (negativ) oder letzter Messwert älter als 60 s | UNKNOWN |

- Jede **Messung** bekommt beim Erzeugen ihre Warnstufe.
- Die **aktuelle Warnstufe einer Station** (`Station.warningLevel`, Filter, Alerts) wird bei jeder Anfrage aus dem neuesten Messwert neu berechnet. Fällt eine Station aus, steht sie deshalb nach einer Minute auf UNKNOWN und zeigt nicht dauerhaft einen alten Wert an.
- Niederschlag und Anstiegsgeschwindigkeit fließen **nicht** in die Warnstufe ein, der Regen wirkt nur indirekt über den steigenden Wasserstand.

---

## 7. REST-Schnittstelle

Basis-URL: `/api/v1`. Alle Endpunkte liefern **JSON** (Standard) oder **XML**, je nach `Accept`-Header.

| Methode | Endpunkt | Beschreibung | Parameter (alle optional) |
|---|---|---|---|
| GET | `/stations` | Alle Messstationen | `river`, `isActive`, `warningLevel` |
| GET | `/stations/{stationId}` | Einzelne Station | |
| GET | `/stations/{stationId}/measurements/latest` | Aktuellster Messwert | |
| GET | `/stations/{stationId}/measurements` | Historische Messwerte, neueste zuerst | `from`, `to`, `limit`, `warningLevel` |
| GET | `/stations/{stationId}/statistics` | Statistik | `from`, `to` |
| GET | `/alerts` | Aktuelle Warnungen (ohne Filter: WARNING + CRITICAL) | `warningLevel`, `river` |

**Parameter**

| Parameter | Format | Regeln |
|---|---|---|
| `from`, `to` | ISO-8601, z. B. `2026-05-01T08:00:00Z` | inklusive. `from` darf nicht nach `to` liegen. |
| `limit` | Ganzzahl | 1–1000, Standard 100 |
| `warningLevel` | `NORMAL`, `WARNING`, `CRITICAL`, `UNKNOWN` | Groß-/Kleinschreibung egal |
| `river` | Text | Groß-/Kleinschreibung egal |
| `isActive` | `true` / `false` | |

**Statistik:** niedrigster, höchster und durchschnittlicher Wasserstand, durchschnittliche Durchflussmenge, Summe des Niederschlags, Anzahl der Messungen, Anzahl der Warnungen (WARNING + CRITICAL) und Anzahl der kritischen Warnungen.

**Statuscodes**

| Code | Wann |
|---|---|
| 200 OK | Anfrage erfolgreich |
| 400 Bad Request | ungültiges Datum, `from` nach `to`, ungültige Warnstufe, `limit` < 1 oder > 1000, falscher Typ (z. B. `limit=abc`) |
| 404 Not Found | unbekannte Station, Station ohne Messwerte (`/latest`), unbekannter Pfad |
| 405 Method Not Allowed | z. B. `DELETE` auf einen GET-Endpunkt |
| 406 Not Acceptable | `Accept` ist weder JSON noch XML |
| 415 Unsupported Media Type | falscher `Content-Type` beim Senden eines Bodys |
| 500 Internal Server Error | unerwarteter Fehler. Details stehen nur im Server-Log, nie ein Stacktrace in der Antwort. |

201, 204, 401, 403 und 409 kommen nicht vor, weil die API nur lesend ist. Es gibt kein Anlegen, kein Löschen und keine Anmeldung.

**Fehlerformat** (für alle Fehler gleich, als JSON oder XML):

```json
{
  "timestamp": "2026-05-01T10:20:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Station ST-999 wurde nicht gefunden",
  "path": "/api/v1/stations/ST-999"
}
```

Ausnahme 406: Diese Fehlermeldung kommt immer als JSON, weil das gewünschte Format ja gerade nicht geliefert werden kann.

**Authentifizierung:** keine. Die API ist rein lesend und im Rahmen der Übung öffentlich. Schreibende Endpunkte müssten geschützt werden, z. B. mit Spring Security und API-Key oder Login (dann 401/403).

---

## 8. Beispiele: JSON und XML

**Aktuellster Messwert als JSON**

```bash
curl -H "Accept: application/json" http://localhost:8080/api/v1/stations/ST-001/measurements/latest
```

```json
{
  "stationId": "ST-001",
  "timestamp": "2026-05-01T10:15:00Z",
  "waterLevel": 318.4,
  "flowRate": 2840.7,
  "rainfall": 12.7,
  "temperature": 14.3,
  "batteryLevel": 87,
  "status": "ONLINE",
  "warningLevel": "NORMAL"
}
```

**Derselbe Messwert als XML**

```bash
curl -H "Accept: application/xml" http://localhost:8080/api/v1/stations/ST-001/measurements/latest
```

```xml
<measurement>
  <stationId>ST-001</stationId>
  <timestamp>2026-05-01T10:15:00Z</timestamp>
  <waterLevel>318.4</waterLevel>
  <flowRate>2840.7</flowRate>
  <rainfall>12.7</rainfall>
  <temperature>14.3</temperature>
  <batteryLevel>87</batteryLevel>
  <status>ONLINE</status>
  <warningLevel>NORMAL</warningLevel>
</measurement>
```

**Liste (Messverlauf) als JSON und XML**

```bash
curl "http://localhost:8080/api/v1/stations/ST-001/measurements?from=2026-05-01T08:00:00Z&to=2026-05-01T12:00:00Z&limit=2"
```

```json
{
  "stationId": "ST-001",
  "count": 2,
  "measurements": [
    { "stationId": "ST-001", "timestamp": "2026-05-01T11:59:50Z", "waterLevel": 320.1, "...": "..." },
    { "stationId": "ST-001", "timestamp": "2026-05-01T11:59:40Z", "waterLevel": 319.8, "...": "..." }
  ]
}
```

```xml
<measurements>
  <stationId>ST-001</stationId>
  <count>2</count>
  <measurement>...</measurement>
  <measurement>...</measurement>
</measurements>
```

Listen werden in eine eigene Klasse verpackt (`StationList`, `MeasurementList`, `AlertList`). Ohne diese Hülle würde Jackson XML daraus `<List><item>…</item></List>` machen.

**Weitere Anfragen**

```bash
curl "http://localhost:8080/api/v1/stations?river=Donau"
curl "http://localhost:8080/api/v1/stations?isActive=true&warningLevel=CRITICAL"
curl "http://localhost:8080/api/v1/alerts?warningLevel=WARNING&river=Donau"
curl "http://localhost:8080/api/v1/stations/ST-002/statistics"
```

**Fehlerfälle**

```bash
curl -i http://localhost:8080/api/v1/stations/ST-999                                    # 404
curl -i "http://localhost:8080/api/v1/stations/ST-001/measurements?limit=5000"          # 400
curl -i "http://localhost:8080/api/v1/stations/ST-001/measurements?from=gestern"        # 400
curl -i -H "Accept: text/plain" http://localhost:8080/api/v1/stations                   # 406
```

---

## 9. Webclient

Erreichbar unter http://localhost:8080/ (`src/main/resources/static`). Gebaut mit HTML, CSS und jQuery.

- Lädt die Stationen in ein Auswahlfeld.
- Zeigt den **aktuellen Messwert** der gewählten Station an.
- Zeigt den **Messverlauf als Tabelle**: Station, Zeitpunkt, Wasserstand, Durchflussmenge, Niederschlag, Akkustand, Stationsstatus, Warnstufe.
- Hat **Filter** nach Zeitraum (Von/Bis) und Warnstufe.
- Kann zwischen **JSON und XML** umschalten. Der Client sendet dann den passenden `Accept`-Header. XML-Antworten wertet er selbst aus und zeigt dieselben Informationen an wie bei JSON.
- **Aktualisiert sich automatisch** alle 10 Sekunden.
- Zeigt einen **Ladezustand** und **verständliche Fehlermeldungen** an, nämlich die `message` aus der Fehlerantwort des Servers.
- Warnstufen-Farben: NORMAL grün, WARNING orange, CRITICAL rot, UNKNOWN grau.

**Screenshots**

![Webclient mit JSON](docs/screenshots/webclient-json.png)

![Webclient mit XML](docs/screenshots/webclient-xml.png)

---

## 10. Tests

```bash
./gradlew test
```

Die Simulation ist in den Tests ausgeschaltet (`simulation.enabled=false`). Jeder Test legt seine Messwerte selbst an, deshalb können die Tests **nicht zufällig fehlschlagen**. Die Simulations-Tests verwenden einen festen Zufalls-Seed.

| Testklasse | Was wird geprüft |
|---|---|
| `FloodMonitorApiTest` | REST-API über MockMvc: alle Stationen als JSON und XML, JSON ohne Accept-Header, existierende und unbekannte Station (404 + Fehlerformat, auch in XML), Filter river/isActive, aktuellster Messwert (JSON und XML), Station ohne Messwerte, Filterung nach Zeitraum und Warnstufe, ungültiger Zeitraum, ungültiges Datum, ungültige Warnstufe, maximales Limit (1000 ok, 1001/0/-5/abc → 400), nicht unterstütztes Format (406), Warnstufen NORMAL/WARNING/CRITICAL/UNKNOWN einer Station, Alerts, Statistik |
| `WarningLevelServiceTest` | Grenzwerte der Warnstufen (449,9 → NORMAL, 450 → WARNING, 600 → CRITICAL), ungültige, fehlende und veraltete Messwerte → UNKNOWN |
| `SimulationServiceTest` | Wasserstand nie negativ, Akku 0–100, keine großen Sprünge, höherer Pegel ergibt mehr Durchfluss, MAINTENANCE bei wenig Akku, OFFLINE bei leerem Akku, keine Messungen für deaktivierte oder ausgefallene Stationen |

---

## 11. API-Dokumentation (OpenAPI)

Die API wird mit **springdoc-openapi** dokumentiert. Die Doku entsteht automatisch aus den Controllern und den Annotationen `@Operation`, `@Parameter`, `@ApiResponse` und `@Tag`.

- **Swagger UI:** http://localhost:8080/swagger-ui.html, eine interaktive Doku, in der man jeden Endpunkt direkt ausprobieren kann.
- **OpenAPI-Dokument:** http://localhost:8080/v3/api-docs

Die Doku enthält Endpunkte, Methoden, Parameter (mit erlaubten Werten und Beispielen), Antwort-Bodies, beide Formate (JSON und XML), alle Statuscodes inklusive Fehlerantworten (`ErrorResponse`) und einen Hinweis zur Authentifizierung.

---

## 12. Fragestellungen

Die Antworten auf die Fragen aus Punkt 12 stehen mit Quellen in **[docs/FRAGEN.md](docs/FRAGEN.md)**.

---

## 13. Reflexion

Probleme, die bei der Umsetzung aufgetreten sind, und wie sie gelöst wurden:

- **Starter-Projekt passte nicht zur Aufgabe:** Im vorgegebenen `Station`-Modell standen die Messwerte direkt in der Station, in Metern. Ich habe das Datenmodell neu aufgebaut, mit getrennter `Measurement`-Klasse, den Enums `WarningLevel` und `StationStatus`, Zentimetern und `Instant` für den Zeitpunkt.
- **`isActive` hieß im JSON plötzlich `active`:** Jackson macht aus einem Getter `isActive()` das Feld `active`. Lösung: Der Getter heißt `getIsActive()`.
- **Listen in XML sahen falsch aus:** Eine `List<Station>` wird in Jackson XML zu `<List><item>…`. Lösung: eigene Hüllklassen mit `@JacksonXmlRootElement` und `@JacksonXmlElementWrapper(useWrapping = false)`.
- **406-Fehlermeldung:** Wenn der Client ein Format verlangt, das es nicht gibt, kann man auch die Fehlermeldung nicht in diesem Format schicken. Lösung: Bei 406 wird der `Content-Type` fix auf JSON gesetzt.
- **Browser zeigen XML an:** Browser schicken einen Accept-Header, der XML vor `*/*` bevorzugt. Darum zeigt der Browser bei direktem Aufruf XML, curl ohne Header bekommt JSON. Das ist kein Fehler, sondern Content Negotiation.
- **Unrealistische Simulation:** In der ersten Version sank die Temperatur mit der Zeit auf −25 °C, und der Pegel sprang bei Starkregen um über 40 cm pro Messung. Lösung: Die Temperatur zieht jetzt zurück zum Startwert, und ich habe Regeneffekt und Rückkehr zum Normalwasserstand neu abgestimmt.
- **Zufällige Tests:** Tests dürfen nicht vom Zufall abhängen. Deshalb lässt sich die Simulation abschalten (`simulation.enabled=false`) und mit einem festen Seed starten.
- **Zeilenenden unter Windows:** Git zeigte ganze Dateien als geändert an, weil Windows CRLF statt LF schreibt. Lösung: `git config core.autocrlf true`.
