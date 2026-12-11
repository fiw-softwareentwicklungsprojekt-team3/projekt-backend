# projekt-backend

[Zur Architektur-Dokumentation](docs/architektur.md)

![Backend CI](https://github.com/fiw-softwareentwicklungsprojekt-team3/projekt-backend/actions/workflows/backend.yml/badge.svg)

# Studyplanner Backend

Dieses Projekt nutzt Java 21 und Spring Boot 3.3.4.

## Ganze App mit Docker starten (empfohlen)

### Voraussetzungen
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (inkl. `docker compose`)
- Git

### 1. Beide Repositories nebeneinander klonen
```bash
git clone https://github.com/fiw-softwareentwicklungsprojekt-team3/projekt-backend.git
git clone https://github.com/fiw-softwareentwicklungsprojekt-team3/projekt-frontend.git
```

### 2. Umgebungsvariablen anlegen
```bash
cd projekt-backend
cp .env.example .env
```
*(Optional in `.env` `DB_PASSWORD` und `JWT_SECRET` anpassen – `JWT_SECRET` muss mindestens 32 Zeichen lang sein.)*

### 3. Datenbank, Backend und Frontend starten
```bash
docker compose up -d --build
```

Danach sind erreichbar:
- **App (Frontend):** [http://localhost:4200](http://localhost:4200)
- **Swagger-UI (Backend API):** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Beim Start laufen automatisch:
- **Flyway-Migrationen**
- Profil `generator`: legt synthetische Studierende für das Professor:innen-Dashboard an
- Profil `einladungscode`: erzeugt einen Einladungscode für die Professor:innen-Registrierung

> Die Profile lassen sich über `SPRING_PROFILES_ACTIVE` steuern (Standard: `generator,einladungscode`).

### 4. Einladungscode für Professor:innen auslesen
```bash
docker compose logs backend
```
Im Log erscheint ein Block `--- Neue Einladungscodes (nur jetzt sichtbar, nicht ins Repo!) ---` mit dem Code und Ablaufdatum.

### 5. App stoppen
```bash
docker compose down
# Mit Löschen der Datenbank-Daten (kompletter Neustart):
docker compose down -v
```

## Anwendung lokal starten (ohne Docker für Backend)

Starte zuerst nur die Datenbank, damit Compose nicht zusätzlich Backend und Frontend startet:
```bash
docker compose up -d db
./mvnw spring-boot:run
```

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
docker compose up -d db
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


