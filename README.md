# projekt-backend

[Zur Architektur-Dokumentation](docs/architektur.md)

![Backend CI](https://github.com/fiw-softwareentwicklungsprojekt-team3/projekt-backend/actions/workflows/backend.yml/badge.svg)

# Studyplanner Backend

Dieses Projekt nutzt Java 21 und Spring Boot 3.3.4.

## Anwendung lokal starten

Öffne ein Terminal im `backend`-Ordner und führe aus:
`./mvnw spring-boot:run`

## API Dokumentation
Sobald der Server läuft:

| Was | Link |
|---|---|
| Swagger-UI (Endpunkte ansehen und ausprobieren) | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) |
| OpenAPI-Spezifikation als JSON (für das Frontend) | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) |

Das Frontend baut gegen die OpenAPI-Spezifikation. Daraus lassen sich z. B. TypeScript-Typen erzeugen.

Jeder Endpunkt ist in Swagger mit Beschreibung, Beispielwerten und den möglichen Statuscodes dokumentiert.
Die Annotationen stehen direkt an den Controller-Methoden (`@Operation`, `@ApiResponse`), die Beispielwerte an den DTOs (`@Schema`).
401 und 403 kommen noch nicht vor, weil es noch keinen Login gibt.

### JavaDoc
Öffentliche Controller- und Service-Klassen und ihre öffentlichen Methoden haben JavaDoc. Erzeugen mit:

```bash
./mvnw javadoc:javadoc
```

Ergebnis: `target/reports/apidocs/index.html` (bei älteren Plugin-Versionen `target/site/apidocs/index.html`).

Bei neuen Endpunkten gilt laut Definition of Done: JavaDoc und Swagger mit aktualisieren.

## Paketstruktur
| Schicht | Package |
|---|---|
| REST-API | `de.htw.studyplanner.backend.controller` |
| Service | `de.htw.studyplanner.backend.service` |
| Repository | `de.htw.studyplanner.backend.repository` |
| Entities | `de.htw.studyplanner.backend.model` |
| DTOs | `de.htw.studyplanner.backend.dto` |
| Konfiguration | `de.htw.studyplanner.backend.config` |

## Datenbank lokal starten

Voraussetzung: Docker Desktop läuft.

```bash
cp .env.example .env
docker compose up -d
./mvnw spring-boot:run
```

Details, HTW-Server und Regeln für Migrationen: [docs/datenbank.md](docs/datenbank.md)

Einladungscodes für Professor:innen anlegen: [docs/einladungscodes.md](docs/einladungscodes.md)

## Demo-Zugänge zum Ausprobieren (Profil `demo`)

Mit dem Spring-Profil `demo` werden beim Start drei feste Demo-Konten angelegt (idempotent, mit `is_synthetic = false`, sodass der Studierendengenerator sie nicht löscht):

| Rolle | E-Mail | Demo-Passwort | Beschreibung |
|---|---|---|---|
| Studierende (im Studium) | `demo.studierende@student.htw-berlin.de` | `DemoStudierende2026!` | Leistungen inkl. `NICHT_BESTANDEN` (`B22`, 2 Versuche), gesperrte Module (`B56`, `B66`), Plan mit Überlast (`WS 2026` > 30 LP) und Voraussetzungs-Verstoß (`B56`), sowie offene ungeplante Module (`B63`, `B64`, `B65`) |
| Erstsemester | `demo.ersti@student.htw-berlin.de` | `DemoErsti2026!` | Startsemester `WS 2026`, ohne Leistungen und ohne Plan |
| Professor:in | `demo.prof@htw-berlin.de` | `DemoProf2026!` | Direkt angelegt (ohne Einladungscode); sieht die generierten Kohorten (`2021–2025`) |

> **Hinweis:** Das sind reine Demo-Passwörter zum lokalen Ausprobieren, keine echten Zugangsdaten.

**Lokal mit Demo-Daten und Kohorten starten:**
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=generator,demo
```

**Mit Docker Compose:**
In `.env` (oder als Umgebungsvariable) `SPRING_PROFILES_ACTIVE=generator,einladungscode,demo` setzen.

**Demo in den Ausgangszustand zurücksetzen:**
```bash
docker compose down -v && docker compose up
```

## Testabdeckung

Die Testabdeckung wird mit JaCoCo geprüft. Für das Projekt gilt eine
Mindestabdeckung von 70 % Instruction-Coverage.

Lokal kann der Bericht mit folgendem Befehl erzeugt werden:

```bash
./mvnw clean verify
```

Der HTML-Bericht befindet sich anschließend unter:

```text
target/site/jacoco/index.html
```

In GitHub Actions wird der JaCoCo-Bericht als Artifact des CI-Laufs hochgeladen.


