package com.example.floodmonitor.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Allgemeine Angaben fuer die OpenAPI-Dokumentation.
 *
 * springdoc erzeugt die Doku automatisch aus den Controllern und ihren Annotationen:
 *   Swagger UI (HTML):  http://localhost:8080/swagger-ui.html
 *   OpenAPI (JSON):     http://localhost:8080/v3/api-docs
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "FloodMonitor REST API",
                version = "v1",
                description = """
                        REST-Schnittstelle eines Hochwasser-Fruehwarnsystems. Liefert Messstationen,
                        aktuelle und historische Messwerte, Statistiken und Warnungen.

                        **Formate:** Alle Endpunkte liefern JSON (Standard) oder XML.
                        Das Format waehlt der Client ueber den Accept-Header
                        (`application/json` oder `application/xml`). Andere Formate -> 406 Not Acceptable.

                        **Fehler:** Alle Fehler kommen im selben Format (timestamp, status, error, message, path),
                        ebenfalls als JSON oder XML.

                        **Authentifizierung:** Keine. Die API ist rein lesend (nur GET) und
                        im Rahmen dieser Uebung oeffentlich zugaenglich. Schreibende Endpunkte
                        muessten mit einer Anmeldung geschuetzt werden (401/403)."""
        ),
        servers = @Server(url = "http://localhost:8080", description = "Lokaler Server")
)
public class OpenApiConfig {
}
