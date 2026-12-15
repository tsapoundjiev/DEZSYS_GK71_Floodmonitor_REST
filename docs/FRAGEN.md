# Fragestellungen (Punkt 12)

Antworten zu den Fragen der Aufgabe. Hinter jeder Antwort stehen die Quellen, auf die sie sich stützt.

---

## 1. Was sind die Hauptmerkmale von JSON?

JSON (JavaScript Object Notation) ist ein **leichtgewichtiges, textbasiertes Datenaustauschformat**, das unabhängig von einer Programmiersprache ist. Es stammt ursprünglich aus der Objekt-Schreibweise von JavaScript.

- **Wenige Datentypen:** vier einfache Typen (String, Zahl, Boolean, `null`) und zwei strukturierte Typen (Objekt und Array).
- **Objekte** sind ungeordnete Sammlungen von Name-Wert-Paaren in `{ }`, **Arrays** sind geordnete Listen in `[ ]`.
- **Kompakt und gut lesbar:** keine schließenden Tags, deshalb weniger Overhead als XML.
- **Kein eingebautes Schema, keine Kommentare, keine Attribute.** Die Struktur muss man aus der Doku kennen (oder z. B. mit JSON Schema/OpenAPI beschreiben).
- **Direkt in JavaScript verwendbar** (`JSON.parse`), deshalb das Standardformat für Web-APIs.
- Medientyp: `application/json`, Zeichensatz UTF-8.

Im Projekt: Standardformat der API, z. B. `{"stationId": "ST-001", "waterLevel": 318.4, ...}`.

**Quellen:**
- IETF, *RFC 8259 – The JavaScript Object Notation (JSON) Data Interchange Format*: https://www.rfc-editor.org/rfc/rfc8259

---

## 2. Was sind die Hauptmerkmale von XML?

XML (Extensible Markup Language) ist eine **Auszeichnungssprache** des W3C zur Darstellung von hierarchisch strukturierten Daten als Text. Sie ist eine vereinfachte Teilmenge von SGML.

- **Erweiterbar:** Man definiert die Elementnamen (Tags) selbst, z. B. `<waterLevel>`.
- **Baumstruktur:** genau ein Wurzelelement, darunter verschachtelte Elemente.
- **Wohlgeformtheit:** Jedes Element muss geschlossen werden, Tags müssen richtig verschachtelt sein, und Groß-/Kleinschreibung zählt. Ein Dokument, das diese Regeln verletzt, ist kein gültiges XML.
- **Validierung:** Mit DTD oder XML Schema (XSD) kann man die erlaubte Struktur festlegen und prüfen.
- **Attribute, Namensräume und Kommentare** sind möglich.
- Umfangreiches Ökosystem: XPath (Abfragen), XSLT (Umwandeln), SOAP.
- **Ausführlicher als JSON** (öffnende und schließende Tags), dadurch größer, aber sehr selbstbeschreibend.
- Medientyp: `application/xml`.

Im Projekt: `<measurement><stationId>ST-001</stationId><waterLevel>318.4</waterLevel>...</measurement>`.

**Quellen:**
- W3C, *Extensible Markup Language (XML) 1.0 (Fifth Edition)*: https://www.w3.org/TR/xml/

---

## 3. Wie unterscheidet die Applikation, ob JSON oder XML zurückgegeben wird?

Über **Content Negotiation mit dem HTTP-Header `Accept`**. Der Client schreibt in den Header, welches Format er haben möchte. Der Server wählt danach die Darstellung und meldet sie im Antwort-Header `Content-Type` zurück.

So läuft das in diesem Projekt ab:

1. Jeder Controller hat `produces = {"application/json", "application/xml"}`. Damit sagt Spring: Dieser Endpunkt kann diese beiden Formate liefern.
2. Spring liest den `Accept`-Header (standardmäßig prüft Spring MVC nur diesen Header) und vergleicht ihn mit `produces`.
3. Für die Umwandlung sorgen **HttpMessageConverter**: Jackson für JSON (`spring-boot-starter-web`) und **Jackson XML** (`jackson-dataformat-xml` in `build.gradle`) für XML. Das zurückgegebene Java-Objekt ist in beiden Fällen dasselbe.
4. Ohne `Accept`-Header (oder mit `*/*`) wird **JSON** geliefert, weil JSON in `produces` zuerst steht.
5. Verlangt der Client ein anderes Format, z. B. `Accept: text/plain`, antwortet der Server mit **406 Not Acceptable**. Das übernimmt der `GlobalExceptionHandler`.

Im Webclient sendet der JSON/XML-Umschalter jeweils den passenden `Accept`-Header mit.

**Quellen:**
- MDN Web Docs, *Content negotiation*: https://developer.mozilla.org/en-US/docs/Web/HTTP/Content_negotiation
- MDN Web Docs, *Accept-Header* (deutsch): https://developer.mozilla.org/de-DE/docs/Web/HTTP/Headers/Accept
- Spring Framework 6.1 Reference, *Content Types*: https://docs.spring.io/spring-framework/reference/6.1/web/webmvc/mvc-config/content-negotiation.html

---

## 4. Was zeichnet ein REST-Interface aus und warum wird es heute so oft verwendet?

REST (Representational State Transfer) ist ein **Architekturstil**, den Roy Fielding im Jahr 2000 in seiner Dissertation beschrieben hat. Ein REST-Interface hält sich an folgende Einschränkungen (Constraints):

- **Client-Server:** Benutzeroberfläche und Datenhaltung sind getrennt und können sich unabhängig weiterentwickeln.
- **Zustandslos (stateless):** Jede Anfrage enthält alle Informationen, die der Server braucht. Der Server speichert keinen Sitzungszustand des Clients.
- **Cachebar:** Antworten geben an, ob man sie zwischenspeichern darf.
- **Einheitliche Schnittstelle (uniform interface):**
  - Jede **Ressource** hat eine eigene URI, z. B. `/api/v1/stations/ST-001`.
  - Man arbeitet mit **Repräsentationen** der Ressource (JSON, XML).
  - Nachrichten sind selbstbeschreibend: HTTP-Methode, Statuscode und `Content-Type` sagen, was passiert.
  - Links verbinden Ressourcen miteinander (HATEOAS).
- **Schichtenarchitektur:** Zwischen Client und Server können Proxies, Caches oder Load Balancer liegen, ohne dass der Client das merkt.

**Warum REST so verbreitet ist:**
- Es baut direkt auf **HTTP** auf, das jede Plattform und jede Sprache kann. Man braucht kein eigenes Protokoll.
- Es ist **leicht verständlich**: Ressourcen sind URLs, Aktionen sind HTTP-Methoden.
- Durch die Zustandslosigkeit **skaliert** es gut, weil jede Anfrage auf einem beliebigen Server landen kann.
- Es ist **unabhängig vom Format**, z. B. JSON für Web und Mobile oder XML für ältere Systeme.
- Es gibt sehr gute Werkzeuge dafür: Browser, curl, Postman, OpenAPI/Swagger.

**Quellen:**
- R. T. Fielding, *Architectural Styles and the Design of Network-based Software Architectures*, Kapitel 5 (REST), 2000: https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm

---

## 5. Was ist der Unterschied zwischen GET, POST, PUT und PATCH?

| Methode | Zweck | safe | idempotent | Beispiel |
|---|---|---|---|---|
| **GET** | Ressource **lesen** | ja | ja | `GET /api/v1/stations/ST-001` |
| **POST** | Neue Ressource **anlegen** bzw. Daten zur Verarbeitung senden | nein | nein | `POST /api/v1/stations` mit Station im Body |
| **PUT** | Ressource **vollständig ersetzen** (oder unter bekannter URI anlegen) | nein | ja | `PUT /api/v1/stations/ST-001` mit der ganzen Station |
| **PATCH** | Ressource **teilweise ändern** | nein | nicht garantiert | `PATCH /api/v1/stations/ST-001` mit `{"isActive": false}` |

- **safe** heißt: Die Methode verändert den Zustand am Server nicht, sie liest nur. Browser und Crawler dürfen sie deshalb jederzeit aufrufen, z. B. zum Vorladen.
- **idempotent** heißt: Die Methode mehrmals auszuführen hat dieselbe Wirkung wie einmal. Ein zweites `PUT` mit denselben Daten ändert nichts mehr, ein zweites `POST` legt dagegen eine zweite Ressource an.
- **PUT oder PATCH:** PUT schickt die *ganze* Ressource, fehlende Felder gehen verloren. PATCH schickt nur die *Änderungen*.

In diesem Projekt gibt es nur GET-Endpunkte, weil die Daten vom Simulator kommen und nur gelesen werden.

**Quellen:**
- IETF, *RFC 9110 – HTTP Semantics*, Abschnitt 9 (Methods): https://www.rfc-editor.org/rfc/rfc9110#section-9
- IETF, *RFC 5789 – PATCH Method for HTTP*: https://www.rfc-editor.org/rfc/rfc5789
- MDN Web Docs, *HTTP request methods*: https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Methods

---

## 6. Ich will eine neue Request-Methode / einen neuen Pfad anbieten. Welche Stellen im Quellcode muss ich ändern?

In diesem Projekt geht man die Schichten von außen nach innen durch. Beispiel: `POST /api/v1/stations` zum Anlegen einer Station.

1. **Controller** (`controller/StationController.java`): neue Methode mit passender Annotation, z. B. `@PostMapping("/stations")`, oder `@GetMapping` usw. für andere Methoden. Bei POST/PUT/PATCH kommen dazu:
   - `@RequestBody` für die Daten
   - `consumes = {"application/json", "application/xml"}`
   - Rückgabe `201 Created`
   Der Controller ruft nur den Service auf.
2. **Service** (`service/...`): die eigentliche Logik, z. B. Eingaben prüfen, ID vergeben, prüfen, ob es die Station schon gibt.
3. **Repository** (`repository/...`): falls ein neuer Datenzugriff nötig ist, z. B. `save`, `delete`.
4. **Model** (`model/...`): falls neue Daten oder Felder dazukommen.
5. **Fehlerbehandlung** (`exception/GlobalExceptionHandler.java`): neue Fehlerfälle mit passenden Statuscodes, z. B. 409 Conflict, wenn die Station schon existiert, oder 415 bei falschem `Content-Type`.
6. **OpenAPI-Annotationen** an der neuen Methode (`@Operation`, `@ApiResponse`), damit sie in Swagger richtig dokumentiert ist.
7. **Tests** (`src/test/...`): neue Testfälle für den Erfolg und für die Fehlerfälle.
8. Falls der Webclient den Endpunkt nutzen soll: **`static/js/app.js`**. Zum Schluss die **README** aktualisieren.

Spring findet die neue Methode automatisch über die Annotationen. Eine zusätzliche Konfigurationsdatei ist nicht nötig.

**Quellen:**
- Spring Framework Reference, *Mapping Requests*: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html

---

## 7. Kann man OpenAPI und Swagger vergleichen?

**Nur eingeschränkt.** Die beiden sind nicht dasselbe, gehören aber eng zusammen. Deshalb vergleicht man eher ihre *Rollen*:

| | **OpenAPI** | **Swagger** |
|---|---|---|
| Was ist es? | Eine **Spezifikation**, also ein Standard, wie man eine REST-API in JSON oder YAML beschreibt | Eine Sammlung von **Werkzeugen** rund um diese Spezifikation |
| Wer steht dahinter? | OpenAPI Initiative (Linux Foundation) | SmartBear (Firma) |
| Beispiele | `openapi: 3.0.1`-Dokument mit `paths`, `parameters`, `responses`, `components` | Swagger UI (interaktive Doku), Swagger Editor, Swagger Codegen |

**Geschichte:** Ursprünglich hieß die Spezifikation selbst „Swagger“ (bis Version 2.0). 2015 wurde sie an die OpenAPI Initiative übergeben und heißt seit Version 3.0 **OpenAPI Specification**. Der Name „Swagger“ blieb für die Tools. Kurz gesagt: **OpenAPI = Spezifikation, Swagger = Tools, die diese Spezifikation umsetzen.**

Im Projekt: Die Bibliothek *springdoc-openapi* erzeugt aus den Controllern ein **OpenAPI**-Dokument (`/v3/api-docs`). Die **Swagger UI** (`/swagger-ui.html`) zeigt dieses Dokument als interaktive Webseite an.

**Quellen:**
- SmartBear/swagger.io, *What Is the Difference Between Swagger and OpenAPI?*: https://swagger.io/difference-between-swagger-and-openapi
- OpenAPI Initiative: https://www.openapis.org/
- springdoc-openapi: https://springdoc.org/

---

## 8. Wo liegt der Fehler im Code-Snippet?

```java
@GetMapping("/stations/add")
public String createStation(@RequestParam String name, @RequestParam double warning) {
    stationService.save(new Station(name, warning));
    return "Station successfully created!";
}
```

**Hauptfehler: Es wird `GET` verwendet, um Daten anzulegen.** GET muss *safe* sein, darf den Zustand am Server also nicht verändern. Dieser Endpunkt erzeugt aber bei jedem Aufruf eine neue Station. Das führt zu echten Problemen:
- Browser laden Links vorab (Prefetch), Suchmaschinen-Crawler rufen sie auf, und Nutzer laden die Seite neu. Jedes Mal entsteht eine neue, doppelte Station.
- Antworten auf GET dürfen zwischengespeichert werden. Dann erreicht eine Anfrage den Server womöglich gar nicht.
- Die Daten stehen in der URL und landen dadurch im Browserverlauf und in Server-Logs.

**Weitere Fehler:**
- **Verb im Pfad** (`/stations/add`): In REST beschreibt die URL die *Ressource* (`/stations`), die *Aktion* steckt in der HTTP-Methode.
- **Daten als Query-Parameter statt im Request-Body:** Eine neue Station gehört als JSON oder XML in den Body (`@RequestBody`).
- **Falsche Antwort:** Zurück kommt ein einfacher Text mit `200 OK`. Richtig wäre **`201 Created`** mit dem `Location`-Header (URL der neuen Station) und der angelegten Station als JSON oder XML. Der Text-String passt außerdem nicht zur Content Negotiation.
- **Keine Prüfung der Eingaben:** Ein leerer Name oder ein negativer Warnwert müsste `400 Bad Request` liefern, eine bereits vorhandene Station `409 Conflict`.
- **Passt nicht zum Datenmodell:** Eine Station hat ID, Fluss, Position, drei Grenzwerte usw. `new Station(name, warning)` erzeugt eine unvollständige Station ohne ID.
- **Keine Authentifizierung:** Ein schreibender Endpunkt sollte geschützt sein (`401`/`403`).

**Korrigierte Version:**

```java
@PostMapping(value = "/stations",
        consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE},
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public ResponseEntity<Station> createStation(@RequestBody Station station) {
    Station created = stationService.create(station); // prueft Eingaben -> 400 / 409
    URI location = URI.create("/api/v1/stations/" + created.getId());
    return ResponseEntity.created(location).body(created); // 201 Created + Location
}
```

**Quellen:**
- IETF, *RFC 9110 – HTTP Semantics*, Abschnitt 9.2.1 (Safe Methods): https://www.rfc-editor.org/rfc/rfc9110#section-9.2.1
- IETF, *RFC 9110*, Abschnitt 15.3.2 (201 Created): https://www.rfc-editor.org/rfc/rfc9110#section-15.3.2
- MDN Web Docs, *Safe (HTTP Methods)*: https://developer.mozilla.org/en-US/docs/Glossary/Safe/HTTP
