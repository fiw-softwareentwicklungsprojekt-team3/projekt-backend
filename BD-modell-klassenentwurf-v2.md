# ER-Modell und Klassenentwurf (Entwurf v2, 9 Tabellen)

**Status:** Bestätigt. Die Entscheidungen E1 bis E26 in Abschnitt 8 sind im Team beschlossen und in der Migration `V2__stupo_seed.sql` umgesetzt. Es gibt keine offenen Punkte mehr.

Quellen:
- StuPO Informatik und Wirtschaft vom 10. Januar 2024 (AMBl. HTW Berlin Nr. 08/24, in Kraft ab 1. Oktober 2024)
- Rahmenstudien- und -prüfungsordnung RStPO – Ba/Ma (AMBl. HTW Berlin Nr. 23/25)
- Projektfolien (Folie 29 und 30)
- Antwort von Prof. Mihaljevic zu Wahlpflichtmodulen (13.10.2026)

**Was ist neu gegenüber v1?** Kurz zusammengefasst, Details in Abschnitt 8:
- `modul`: neue Spalten `bereich`, `mit_auswahl`, `turnus`, SWS getrennt in `sws_vorlesung` und `sws_uebung`
- `wahlangebot`: neue Spalte `gruppe` (WP oder SPRACHE)
- `plan_eintrag` und `leistung`: neue Spalten `kurs_code` und `kurs_titel` für selbst eingetragene Kurse
- `art` folgt der Realität statt der StuPO (Abschnitt 5)
- E2: Ein geplantes Modul zählt nicht mehr, sobald es als `NICHT_BESTANDEN` eingetragen ist. Fehlende Noten führen zu keinem Fehler
- Zusätzliche Regel für die Bachelorarbeit (Semester 1–3) und genaue Bedeutung von `toleranz_lp`
- Nur noch erlaubte Noten (1,0 / 1,3 / … / 5,0)
- Regeln, wann ein Semester vorbei ist, wer die Semesterzeilen anlegt und wie Semester verglichen werden (nie über die ID)
- `leistung`: neue Spalte `anzahl_versuche` für Wiederholungen
- Rolle `PROFESSOR_IN` kann nicht selbst gewählt werden
- Anerkannte Leistungen und weitere Bedingungen (Abschnitt 3)
- Geltungsbereich: nur Vollzeitstudium

**Nachträge aus der Umsetzung (E23–E26).** Beim Einspielen der echten Daten aus Anlage 2 sind vier Punkte dazugekommen, die in v2 noch gefehlt haben oder anders geplant waren:
- `B43` Fachpraktikum braucht **60 LP** (Anlage 2 und StuPO §11 Abs. 4). Diese Voraussetzung fehlte im Modell (E23)
- `zaehlt_in_x1` ist zusätzlich bei `B43`, `B65` und `B66` `false` (E24)
- SWS ohne Angabe werden als **0** geführt, nicht als NULL (E25)
- Sprachangebote stehen **je Niveau** in einer eigenen Zeile (E26)

**Geltungsbereich:** Das Modell gilt nur für das **Vollzeitstudium**. Das empfohlene Semester eines Moduls wird aus dem Studienplan für Vollzeit (Anlage 2) berechnet. Der Teilzeitplan (Anlage 3) und die Sonderregel für Teilzeit bei der Bachelorarbeit (Semester 1–6 statt 1–3, RStPO §25 Abs. 1) sind nicht abgebildet. Die Projektfolien verlangen kein Teilzeitstudium. Studierende in Teilzeit können die App trotzdem nutzen, bekommen aber Empfehlungen für Vollzeit.

## 1. Abweichungen vom Ticket

Das Ticket nennt andere Entitäten als die 9 Tabellen dieses Modells. Die Zuordnung:

| Ticket | In diesem Modell | Begründung |
|---|---|---|
| AppUser (mit Rolle) | `nutzende` + `studierende` | Rolle steht in `nutzende`, Startsemester nur bei Studierenden in `studierende` |
| Module | `modul` | |
| ModulePrerequisite (NV/EV) | `voraussetzung` | |
| Semester | `semester` | |
| ModuleAttempt | `leistung` | eine Zeile pro Modul und Person. Die Zahl der Versuche steht in `anzahl_versuche`, einzelne Versuche werden nicht gespeichert |
| PlanEntry | `plan_eintrag` | |
| StuPO | nicht enthalten | Das Modell gilt für die StuPO 2024. Mehrere Versionen sind ein Nice-to-have (Folie 30). |
| CourseOffering, CourseGroup, Meeting | nicht enthalten | Die Folien verlangen Planung nach Modulen und Semestern und die Prüfung der Voraussetzungen (Folie 29). Zeitüberschneidungen werden nicht gefordert, und in den vorliegenden Dokumenten gibt es keine Termine oder Räume als Datenquelle. |
| (nicht im Ticket) | `modul_teil`, `wahlangebot` | `modul_teil` für B34/B35/B65, `wahlangebot` für die Auswahl bei B16/B26 und B41/B54 |

Das Modell bleibt bei diesen 9 Tabellen. **Zeitüberschneidungen sind nicht im Umfang des Projekts (E3):** Der Stundenplan prüft nur die Voraussetzungen aus der StuPO. Das deckt sich mit Folie 29, und in den vorliegenden Dokumenten gibt es ohnehin keine Termine oder Räume als Datenquelle. Tabellen für Veranstaltungen, Gruppen und Termine entfallen damit endgültig.

## 2. ER-Diagramm

```mermaid
erDiagram
    SEMESTER ||--o{ STUDIERENDE : "Startsemester"
    NUTZENDE ||--o| STUDIERENDE : "ist"
    MODUL ||--o{ MODUL_TEIL : "besteht aus"
    MODUL ||--o{ VORAUSSETZUNG : "hat"
    MODUL |o--o{ VORAUSSETZUNG : "ist vorausgesetzt in"
    MODUL |o--o{ WAHLANGEBOT : "empfohlene Voraussetzung"
    STUDIERENDE ||--o{ PLAN_EINTRAG : "plant"
    MODUL ||--o{ PLAN_EINTRAG : "geplant"
    WAHLANGEBOT |o--o{ PLAN_EINTRAG : "gewähltes Angebot"
    SEMESTER ||--o{ PLAN_EINTRAG : "geplant in"
    STUDIERENDE ||--o{ LEISTUNG : "erbringt"
    MODUL ||--o{ LEISTUNG : "Leistung für"
    WAHLANGEBOT |o--o{ LEISTUNG : "gewähltes Angebot"
    SEMESTER |o--o{ LEISTUNG : "erbracht in"

    MODUL {
        VARCHAR code PK
        VARCHAR bezeichnung
        SMALLINT fachsemester
        VARCHAR art
        VARCHAR bereich
        BOOLEAN mit_auswahl
        SMALLINT lp
        SMALLINT sws_vorlesung
        SMALLINT sws_uebung
        VARCHAR niveaustufe
        VARCHAR turnus
        BOOLEAN zaehlt_in_x1
        BOOLEAN benotet
    }
    MODUL_TEIL {
        VARCHAR modul_code PK, FK
        VARCHAR teil_code PK
        VARCHAR bezeichnung
        SMALLINT sws
    }
    VORAUSSETZUNG {
        INTEGER voraussetzung_id PK
        VARCHAR modul_code FK
        VARCHAR art
        VARCHAR vorausgesetzt_modul_code FK
        SMALLINT min_lp
        SMALLINT toleranz_lp
    }
    WAHLANGEBOT {
        VARCHAR code PK
        VARCHAR bezeichnung
        VARCHAR gruppe
        VARCHAR niveaustufe
        SMALLINT sws
        VARCHAR empfohlen_modul_code FK
    }
    SEMESTER {
        INTEGER semester_id PK
        SMALLINT jahr
        VARCHAR art
    }
    NUTZENDE {
        INTEGER nutzende_id PK
        VARCHAR email UK
        VARCHAR passwort_hash
        VARCHAR rolle
    }
    STUDIERENDE {
        INTEGER nutzende_id PK, FK
        INTEGER startsemester_id FK
        SMALLINT max_lp_pro_semester
    }
    PLAN_EINTRAG {
        INTEGER plan_eintrag_id PK
        INTEGER nutzende_id FK
        VARCHAR modul_code FK
        VARCHAR wahlangebot_code FK
        VARCHAR kurs_code
        VARCHAR kurs_titel
        INTEGER semester_id FK
    }
    LEISTUNG {
        INTEGER leistung_id PK
        INTEGER nutzende_id FK
        VARCHAR modul_code FK
        VARCHAR wahlangebot_code FK
        VARCHAR kurs_code
        VARCHAR kurs_titel
        INTEGER semester_id FK
        VARCHAR status
        NUMERIC note
        SMALLINT anzahl_versuche
    }
```

## 3. Beschreibung der Tabellen (Attribute, Schlüssel, Datentypen)

Datentypen für PostgreSQL. `PK` = Primärschlüssel, `FK` = Fremdschlüssel, `UK` = eindeutig.

### modul
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| code | VARCHAR(10) | PK | z. B. B11 |
| bezeichnung | VARCHAR(150) | | |
| fachsemester | SMALLINT | | Regelsemester 1–6 |
| art | VARCHAR(2) | | `P` Pflicht, `WP` Wahlpflicht. Folgt der Realität, nicht immer der StuPO (siehe Abschnitt 5, E9) |
| bereich | VARCHAR(4) | | `FACH` oder `AWE`. AWE = B16, B26, B63, B64 (StuPO §9, Anlage 5) |
| mit_auswahl | BOOLEAN | | `true`, wenn Studierende den Inhalt wählen: B16, B26, B41, B54, B63, B64 |
| lp | SMALLINT | | Leistungspunkte |
| sws_vorlesung | SMALLINT | | SWS seminaristischer Lehrvortrag (SL). 0, wenn keine Angabe (E25) |
| sws_uebung | SMALLINT | | SWS Übung (PCÜ, PÜ) und (Projekt-)Seminar (PS). 0, wenn keine Angabe (E25) |
| niveaustufe | VARCHAR(2) | | `1a`, `1b` oder NULL |
| turnus | VARCHAR(5) | | `WS`, `SS` oder `BEIDE` (siehe Abschnitt 5) |
| zaehlt_in_x1 | BOOLEAN | | geht in die Größe X1 der Gesamtnote ein (StuPO §15). `false` bei B11–B16, B43, B65 und B66 (E24) |
| benotet | BOOLEAN | | `false` nur beim Fachpraktikum (StuPO §10 Abs. 1, §11 Abs. 7) |

Beispiele für SWS: B11 „SL/PCÜ 4/2“ → `sws_vorlesung` 4, `sws_uebung` 2. B13 „SL 4“ → 4 und 0. B16 „PÜ 4“ → 0 und 4. B34 „PS“ (Teile 4 + 2) → 0 und 6. B35 (Teile 2 + 2) → 0 und 4. B65 (Teil 1) → 0 und 1. B43 und B66 haben in Anlage 2 keine SWS → beide 0 und 0 (E25).

### modul_teil
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| modul_code | VARCHAR(10) | PK, FK → modul | |
| teil_code | VARCHAR(10) | PK | z. B. B34.1 |
| bezeichnung | VARCHAR(150) | | |
| sws | SMALLINT | | Alle Teile sind PÜ oder PS, deshalb reicht eine Spalte |

### voraussetzung
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| voraussetzung_id | INTEGER | PK | |
| modul_code | VARCHAR(10) | FK → modul | das Modul, das die Voraussetzung hat |
| art | VARCHAR(10) | | `NOTWENDIG` oder `EMPFOHLEN` |
| vorausgesetzt_modul_code | VARCHAR(10) | FK → modul | vorausgesetztes Modul |
| min_lp | SMALLINT | | alternativ: geforderte Leistungspunkte |
| toleranz_lp | SMALLINT | | so viele LP dürfen unter `min_lp` noch fehlen, sonst 0 |

Bedingung: Genau eines von `vorausgesetzt_modul_code` und `min_lp` ist gesetzt.

Bedeutung von `toleranz_lp` am Beispiel Bachelorarbeit (`min_lp` 151, `toleranz_lp` 10):
- unter 141 LP → **Fehler**
- 141 bis 150 LP → **Warnung** („nur mit Zulassung durch den Prüfungsausschuss“)
- ab 151 LP → in Ordnung

### wahlangebot
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| code | VARCHAR(10) | PK | `WP1`–`WP15`, Sprachen je Niveau: `EN_B2.1`, `EN_B2.2`, `FR_B1.2`, `FR_B2.1`, `RU_B1.2`, `RU_B2.1`, `ES_B1.2`, `ES_B2.1`, `DAF_B2.2`, `DAF_C1.1` (E26) |
| bezeichnung | VARCHAR(150) | | |
| gruppe | VARCHAR(10) | | `WP` (für B41/B54) oder `SPRACHE` (für B16/B26) |
| niveaustufe | VARCHAR(2) | | `1a`, `1b` oder NULL. Bei Sprachen trennt die Spalte die beiden Module: `1a` gehört zu B16, `1b` zu B26 (E26) |
| sws | SMALLINT | | 4 bei allen Angeboten (Anlage 4 und Anlage 5) |
| empfohlen_modul_code | VARCHAR(10) | FK → modul | empfohlene Voraussetzung (EV laut Anlage 4), NULL, wenn keine |

Die 15 WP-Angebote sind laut Prof. Mihaljevic Bereiche, keine genauen Kurstitel. Jeder tatsächlich angebotene Kurs lässt sich einem Bereich zuordnen. Für AWE (B63/B64) gibt es keine Liste, weil die StuPO dort „freie Wahl“ vorsieht.

**Sprachen stehen je Niveau in einer eigenen Zeile (E26).** Dieselbe Sprache wird in B16 und B26 auf unterschiedlichen GER-Niveaus unterrichtet, zum Beispiel Englisch B2.1 in B16 und B2.2 in B26 (Anlage 5, Variante 1). Eine Zeile pro Sprache könnte das nicht abbilden. Das GER-Niveau steht nur in `code` und `bezeichnung`, denn `niveaustufe` ist die Niveaustufe der StuPO (`1a`/`1b`) und nicht das Sprachniveau.

Daraus folgt eine Service-Regel: „B26 hat dieselbe Sprache wie B16“ wird über das Präfix vor dem Unterstrich verglichen, nicht über den ganzen Code. `EN_B2.1` in B16 und `EN_B2.2` in B26 ist also korrekt, `EN_B2.1` und `FR_B2.1` nicht.

### semester
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| semester_id | INTEGER | PK | |
| jahr | SMALLINT | | Jahr, in dem das Semester beginnt |
| art | VARCHAR(2) | | `WS` oder `SS` |

Eindeutig über (`jahr`, `art`).

**Welches Semester ist gerade?** Das berechnet der Code mit einer festen Regel, ohne Datumsspalten:
- WS `jahr` läuft vom 1. Oktober `jahr` bis 31. März `jahr + 1`
- SS `jahr` läuft vom 1. April bis 30. September `jahr`

Die genauen Vorlesungszeiten der HTW sind dafür nicht nötig. Wichtig: Ob ein Semester vorbei ist, entscheidet **nicht**, ob eine Voraussetzung erfüllt ist. Dafür zählt nur das Ergebnis (siehe E2 in Abschnitt 5).

**Wer legt die Zeilen an?** Die App legt ein Semester automatisch an, wenn es zum ersten Mal gebraucht wird (z. B. beim Planen von SS 2029). Die Tabelle muss also nicht vorab befüllt werden.

**Reihenfolge von Semestern: nie über `semester_id` vergleichen!** Die IDs werden in der Reihenfolge vergeben, in der die Semester angelegt werden, nicht in zeitlicher Reihenfolge. Plant zum Beispiel jemand zuerst SS 2029 und erst später WS 2027, hat SS 2029 die kleinere ID, liegt aber später. „Früher“ und „später“ werden deshalb immer über `jahr` und `art` bestimmt:
- erst nach `jahr` vergleichen,
- bei gleichem `jahr` kommt `SS` vor `WS` (SS 2027 beginnt im April, WS 2027 im Oktober).

Beispiel: WS 2026 < SS 2027 < WS 2027. Im Code z. B. als Sortierwert `jahr * 2 + (art = WS ? 1 : 0)`.

### nutzende
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| nutzende_id | INTEGER | PK | |
| email | VARCHAR(200) | UK | |
| passwort_hash | VARCHAR(200) | | nie das Passwort selbst |
| rolle | VARCHAR(15) | | `STUDIERENDE` oder `PROFESSOR_IN` |

Bei der Registrierung bekommt jede Person die Rolle `STUDIERENDE`. Die Rolle `PROFESSOR_IN` kann man nicht selbst wählen, sonst könnte jede Person die Statistiken sehen. Sie wird von Hand in der Datenbank gesetzt (E20). Eine automatische Vergabe über bestimmte E-Mail-Adressen bleibt als Nice-to-have denkbar und ändert am Modell nichts.

### studierende
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| nutzende_id | INTEGER | PK, FK → nutzende | |
| startsemester_id | INTEGER | FK → semester | bestimmt die Kohorte |
| max_lp_pro_semester | SMALLINT | | persönliche LP-Grenze 15–35; NULL verwendet den Standard 30 |

### plan_eintrag
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| plan_eintrag_id | INTEGER | PK | |
| nutzende_id | INTEGER | FK → studierende | nicht auf `nutzende`: nur Studierende haben einen Plan |
| modul_code | VARCHAR(10) | FK → modul | |
| wahlangebot_code | VARCHAR(10) | FK → wahlangebot | Auswahl aus der Liste, nur bei `mit_auswahl` |
| kurs_code | VARCHAR(30) | | selbst eingetragene Veranstaltungsnummer, nur bei `mit_auswahl`. Im Plan immer optional, weil man den Kurs beim Planen oft noch nicht kennt |
| kurs_titel | VARCHAR(150) | | selbst eingetragener Kurstitel, optional |
| semester_id | INTEGER | FK → semester | geplantes Semester |

Eindeutig über (`nutzende_id`, `modul_code`).

### leistung
| Spalte | Typ | Schlüssel | Hinweis |
|---|---|---|---|
| leistung_id | INTEGER | PK | |
| nutzende_id | INTEGER | FK → studierende | nicht auf `nutzende`: nur Studierende erbringen Leistungen |
| modul_code | VARCHAR(10) | FK → modul | |
| wahlangebot_code | VARCHAR(10) | FK → wahlangebot | wie bei `plan_eintrag` |
| kurs_code | VARCHAR(30) | | Veranstaltungsnummer, nur bei `mit_auswahl`. Bei AWE (B63/B64) Pflicht |
| kurs_titel | VARCHAR(150) | | selbst eingetragener Kurstitel, optional |
| semester_id | INTEGER | FK → semester | kann NULL sein, z. B. bei anerkannten Leistungen |
| status | VARCHAR(15) | | `BELEGT`, `BESTANDEN`, `NICHT_BESTANDEN` |
| note | NUMERIC(2,1) | | nur 1,0 / 1,3 / 1,7 / 2,0 / 2,3 / 2,7 / 3,0 / 3,3 / 3,7 / 4,0 / 5,0 (RStPO §17 Abs. 1). Bei `BELEGT` leer, bei `BESTANDEN` höchstens 4,0, bei `benotet = false` immer leer |
| anzahl_versuche | SMALLINT | | Gesamtzahl aller bisherigen Versuche einschließlich des aktuellen (1–4), bei allen Status (auch `BELEGT` und `BESTANDEN`) |

Eindeutig über (`nutzende_id`, `modul_code`). Die erlaubten Noten prüft ein CHECK-Constraint in der Datenbank.

**Wiederholung einer Prüfung.** Es gibt weiter nur eine Zeile pro Modul und Person. Jede angelegte Leistung startet mit `anzahl_versuche = 1` (auch `BELEGT` und im 1. Versuch `BESTANDEN`). Bei einer Wiederholung wird diese Zeile aktualisiert: `status`, `note` und `semester_id` bekommen die neuen Werte, und `anzahl_versuche` zählt auf den aktuellen Versuch hoch (bis 4, darf nicht kleiner werden). Das passt zur RStPO §18 Abs. 1: Das Ergebnis der Wiederholung ersetzt die alte Note. Laut RStPO §18 Abs. 3 gibt es höchstens drei Versuche, einen vierten nur nach einer Studienfachberatung. Danach ist das Modul endgültig nicht bestanden. Mit `anzahl_versuche` kann die App deshalb warnen, z. B. „Achtung, das ist dein letzter Versuch“. Wann die einzelnen Versuche waren, wird nicht gespeichert.

**Anerkannte Leistungen.** Leistungen aus einem anderen Studiengang oder aus dem Mobilitätssemester (StuPO §7 Abs. 5) werden wie normale Leistungen mit `BESTANDEN` eingetragen. Ein eigener Status ist nicht nötig. Wird eine unbenotete Leistung für ein benotetes Modul anerkannt, ist die Note 4,0 (RStPO §32 Abs. 3). `semester_id` darf dabei leer bleiben, falls das Semester nicht bekannt ist.

### Weitere Bedingungen

Diese Bedingungen sichern die Daten zusätzlich ab:

| Tabelle | Bedingung | Umsetzung |
|---|---|---|
| voraussetzung | Ein Modul kann sich nicht selbst voraussetzen (`modul_code` ≠ `vorausgesetzt_modul_code`) | CHECK |
| voraussetzung | `toleranz_lp` nur zusammen mit `min_lp`, sonst 0 | CHECK |
| voraussetzung | Keine doppelten Zeilen: eindeutig über (`modul_code`, `art`, `vorausgesetzt_modul_code`, `min_lp`) | UNIQUE |
| studierende | Das Startsemester ist ein Wintersemester (StuPO §8 Abs. 1) | Service |
| plan_eintrag | Das geplante Semester liegt nicht vor dem Startsemester | Service |
| leistung | `note` nur mit erlaubten Werten, bei `BELEGT` und bei `benotet = false` leer; `anzahl_versuche` zwischen 1 und 4 und nicht abnehmend | CHECK bzw. Service |

## 4. Beziehungen und Kardinalitäten

| Beziehung | Kardinalität | Umsetzung |
|---|---|---|
| modul – modul_teil | 1 : n | `modul_teil.modul_code` |
| modul – voraussetzung (hat) | 1 : n | `voraussetzung.modul_code` |
| modul – voraussetzung (wird vorausgesetzt) | 1 : n, optional | `voraussetzung.vorausgesetzt_modul_code` |
| modul – wahlangebot (empfohlene Voraussetzung) | 1 : n, optional | `wahlangebot.empfohlen_modul_code` |
| nutzende – studierende | 1 : 0..1 | `studierende.nutzende_id` |
| semester – studierende | 1 : n | `studierende.startsemester_id` |
| studierende – plan_eintrag | 1 : n | `plan_eintrag.nutzende_id` |
| modul – plan_eintrag | 1 : n | `plan_eintrag.modul_code` |
| wahlangebot – plan_eintrag | 1 : n, optional | `plan_eintrag.wahlangebot_code` |
| semester – plan_eintrag | 1 : n | `plan_eintrag.semester_id` |
| studierende – leistung | 1 : n | `leistung.nutzende_id` |
| modul – leistung | 1 : n | `leistung.modul_code` |
| wahlangebot – leistung | 1 : n, optional | `leistung.wahlangebot_code` |
| semester – leistung | 1 : n, optional | `leistung.semester_id` |

**n:m-Beziehungen und ihre Auflösung:**

| n:m | Zwischentabelle |
|---|---|
| studierende – modul (geplant) | `plan_eintrag` |
| studierende – modul (abgelegt) | `leistung` |
| modul – modul (Voraussetzung) | `voraussetzung` |

## 5. Modellierungsfragen

**UND/ODER bei Voraussetzungen.** Jede Zeile in `voraussetzung` ist eine eigene Bedingung, alle Bedingungen eines Moduls gelten zusammen (UND). Im Studienplan kommt kein ODER vor. Bei `EMPFOHLEN` ist eine Verletzung nur eine Warnung, bei `NOTWENDIG` ein Fehler. Falls später ein ODER nötig wird, kann eine Spalte `alternative_gruppe` ergänzt werden (gleiche Gruppe = ODER).

**Wann gilt eine Voraussetzung als erfüllt (E2)?** NV heißt laut StuPO „notwendig bestanden“ (Erläuterungen zu Anlage 2). Eine notwendige Voraussetzung ist erfüllt, wenn
- das Modul bestanden ist, **oder**
- das Modul in einem früheren Semester geplant ist **und nicht** als `NICHT_BESTANDEN` eingetragen ist.

Entscheidend ist also das Ergebnis, nicht das Datum:

| Stand beim vorausgesetzten Modul | Ergebnis der Prüfung |
|---|---|
| `BESTANDEN` | erfüllt |
| in einem früheren Semester geplant, noch kein Ergebnis (egal ob das Semester in der Zukunft liegt, gerade läuft oder schon vorbei ist) | erfüllt. Liegt das Semester schon zurück, zeigt die App den Hinweis „Ergebnis ausstehend“ |
| `NICHT_BESTANDEN` | **Fehler** |
| weder bestanden noch früher geplant | **Fehler** |

Ist ein Modul `NICHT_BESTANDEN`, zählt es als Voraussetzung nicht erfüllt. Wird es danach in einem späteren Semester erneut geplant (`plan_eintrag.semester > leistung.semester`), zählt diese neue Planung wieder als geplant.

**Warum nicht „nur zukünftige oder laufende Semester zählen“?** Noten kommen oft erst Wochen nach Beginn des nächsten Semesters. Der 2. Prüfungszeitraum reicht bis in die erste Vorlesungswoche des Folgesemesters (RStPO §16 Abs. 5), und Noten müssen erst bis zu drei Wochen danach bekannt gegeben werden (RStPO §17 Abs. 7). Würden vergangene Semester nicht mehr zählen, wäre der Plan in dieser Zeit fälschlich ungültig, obwohl die Note einfach noch fehlt. Die StuPO verbietet auch nicht, das nächste Semester vor den Noten zu planen.

So bleibt Vorausplanen möglich, und eine bekannte durchgefallene Prüfung blockiert trotzdem sofort. Dieselbe Regel gilt für LP-Voraussetzungen: gezählt werden bestandene LP plus LP aus Modulen, die in früheren Semestern geplant und nicht als `NICHT_BESTANDEN` eingetragen sind.

**Anzeige in der App.** Ob eine Voraussetzung erfüllt ist, wird **nicht als Spalte gespeichert**, sondern vom `PlanPruefer` berechnet. Der Wert hängt von anderen Daten ab (neue Note, verschobenes Modul) und würde als Spalte schnell veralten. Das Backend gibt das Ergebnis im API-Response mit (z. B. `voraussetzungErfuellt` und die Liste der `Verstoss`-Objekte). Das Frontend zeigt betroffene Module dann grau mit Warnung an:
- NV nicht erfüllt → rote Fehlermeldung
- EV nicht erfüllt → gelbe Warnung

**Speichern wird nie blockiert (E2).** Ein Modul mit nicht erfüllter notwendiger Voraussetzung lässt sich trotzdem in den Plan eintragen. Das Backend nimmt den `plan_eintrag` an und gibt die Verstöße im Response mit, das Frontend zeigt das Modul grau mit der passenden Meldung an. Es gibt also keinen Zustand, in dem Studierende ihren Plan nicht speichern können.

Der Grund ist derselbe wie bei E2 oben: Wenn die Belegung für das nächste Semester startet, stehen die Noten des laufenden Semesters oft noch aus (RStPO §16 Abs. 5, §17 Abs. 7). Würde das Backend blockieren, könnten Studierende genau in dieser Zeit nicht weiterplanen, obwohl nur die Note fehlt. Ob geflaggt wird, hängt deshalb am Ergebnis und nicht am Datum:

| Stand beim vorausgesetzten Modul | Plan speicherbar | Anzeige |
|---|---|---|
| `BESTANDEN` | ja | kein Hinweis |
| geplant, noch kein Ergebnis | ja | kein Fehler, Hinweis „Ergebnis ausstehend“ |
| `NICHT_BESTANDEN` | ja | grau, rote Fehlermeldung |
| weder bestanden noch geplant | ja | grau, rote Fehlermeldung |

Damit ist die Prüfung reine Information für die Studierenden und keine Sperre.

**Voraussetzungen auf Leistungspunkte.** Drei Module setzen keine einzelnen Module voraus, sondern eine Mindestzahl an LP:
- B43 Fachpraktikum: `min_lp` 60, `toleranz_lp` 0 (Anlage 2 und StuPO §11 Abs. 4). **Neu in E23**, in v2 übersehen.
- B66 Bachelorarbeit: `min_lp` 151, `toleranz_lp` 10 (StuPO §12, RStPO §25 Abs. 1 Satz 3).
- B65 Kolloquium: `NOTWENDIG` B66 und `min_lp` 177 (StuPO §13, RStPO §28).

Zusätzlich müssen für die Bachelorarbeit alle Module der Semester 1–3 bestanden sein (RStPO §25 Abs. 1 Satz 4). Das sind 17 weitere `NOTWENDIG`-Zeilen für B66 (B11–B16, B21–B26, B31–B35), ohne Toleranz. Am Modell ändert sich dadurch nichts.

Die 177 LP bei B65 sind keine lose Schwelle, sondern genau alles außer dem Kolloquium selbst: 180 − 3 = 177. Das deckt sich mit RStPO §28 Abs. 1 Buchstabe b, wonach zum Kolloquium alle erforderlichen Module abgeschlossen sein müssen.

**Modulart: Realität statt StuPO (E9).** In Anlage 2 sind B16, B34, B41, B43, B54, B56, B63 und B64 als WP markiert. In der Praxis wählt man bei B34, B43 und B56 aber kein anderes Modul. Bei den Projektmodulen wählt man nur Projekt oder Team, die Lehrveranstaltung ist dieselbe. Das Fachpraktikum ist laut StuPO §11 Abs. 1 sogar ein „Pflichtpraktikum“. Prof. Mihaljevic hat empfohlen, sich hier an der Realität zu orientieren (Antwort vom 13.10.2026). Deshalb gilt in diesem Modell:
- `P`: B34, B43, B56 und, nach derselben Logik, B16, B26, B63, B64 (fester Platz im Plan, gewählt wird nur der Inhalt)
- `WP`: nur B41 und B54

Die Einordnung von B16, B26, B63 und B64 ist entschieden: Sie sind `P`. Bei allen vieren liegt der Platz im Studienplan fest, gewählt wird nur der Inhalt, und genau dafür gibt es `mit_auswahl` (E10). Diese Abweichung von der StuPO ist gewollt und wird im Wiki dokumentiert.

**Auswahl bei Modulen (E10).** Bei Modulen mit `mit_auswahl = true` geben Studierende an, was sie konkret belegen:

| Module | Liste zur Auswahl | Selbst eintragen |
|---|---|---|
| B41, B54 (Wahlpflicht) | 15 Bereiche aus Anlage 4 (`gruppe = WP`) | Veranstaltungsnummer und Titel, wenn der Kurs nicht in der Liste steht |
| B16, B26 (1. Fremdsprache) | Sprachen aus Anlage 5 (`gruppe = SPRACHE`) | Veranstaltungsnummer und Titel |
| B63, B64 (AWE) | keine Liste („freie Wahl“) | Veranstaltungsnummer (**Pflicht bei der Leistung**, im Plan optional), Titel optional |

Bei AWE ist die Veranstaltungsnummer bei der Leistung Pflicht, damit eindeutig ist, welcher Kurs gemeint ist. Freier Text allein wäre zu ungenau. Im Plan bleibt sie optional, weil man beim Planen oft noch nicht weiß, welchen Kurs man belegt.

Diese Regeln prüft der Service:
- `wahlangebot_code`, `kurs_code` und `kurs_titel` nur bei `mit_auswahl = true`, sonst leer.
- Das Angebot muss zur Gruppe passen: B41/B54 nur `WP`, B16/B26 nur `SPRACHE`.
- B26 hat dieselbe Sprache wie B16.
- Ein WP-Angebot kann pro Person nur einmal gewählt werden (nicht für B41 und B54 dasselbe). Das prüft der Service und nicht die Datenbank, weil bei B16/B26 dieselbe Sprache ausdrücklich erlaubt ist.

**AWE-Bereich (E11).** `bereich = AWE` zeigt Studierenden, dass ein Modul zum allgemeinwissenschaftlichen Bereich gehört (B16, B26, B63, B64; StuPO §9, Anlage 5). Das ist unabhängig von `art`, denn ob ein Modul Pflicht ist und zu welchem Bereich es gehört, sind zwei verschiedene Fragen.

**Benotet und unbenotet.** Die Spalte `modul.benotet` sagt, ob das Modul eine Note hat. Laut StuPO §10 Abs. 1 sind alle Module benotet außer dem Fachpraktikum, das nur „mit/ohne Erfolg“ bewertet wird (§11 Abs. 7). Bei `benotet = false` bleibt `leistung.note` leer.

**Was in die Größe X1 eingeht (E24).** `modul.zaehlt_in_x1` sagt getrennt davon, ob die Note in die Größe X1 der Gesamtnote eingeht. Die Gesamtnote ist X = 0,75·X1 + 0,15·X2 + 0,10·X3, wobei X2 die Bachelorarbeit und X3 das Kolloquium ist (StuPO §15 Abs. 1). `zaehlt_in_x1 = false` gilt deshalb für neun Module:

| Modul(e) | Grund |
|---|---|
| B11–B16 | Module des 1. Fachsemesters (StuPO §14 Abs. 3, RStPO §17 Abs. 6) |
| B43 Fachpraktikum | unbenotet, es gibt keine Note zum Mitteln |
| B66 Bachelorarbeit | geht als eigene Größe X2 ein, würde sonst doppelt zählen |
| B65 Bachelorseminar und Abschlusskolloquium | geht als eigene Größe X3 ein |

Gegenprobe: Die Gewichtungstabelle in StuPO §15 Abs. 2 summiert sich auf 115 LP. Die neun Module oben ergeben zusammen 65 LP, zusammen also die 180 LP des Studiums. Stimmt ein einzelner LP-Wert nicht, geht diese Rechnung nicht auf; `StupoSeedTest` prüft beide Summen.

**Wintersemester, Sommersemester und Turnus (E13).** `semester.art` hält `WS` oder `SS`. Das Studium beginnt nur im Wintersemester (StuPO §8 Abs. 1). Die StuPO nennt keinen Turnus, laut RStPO §4 Abs. 2 steht er in den Modulbeschreibungen. Bis diese vorliegen, wird `modul.turnus` aus dem Fachsemester befüllt: ungerade = `WS`, gerade = `SS`. Der Teilzeitplan in Anlage 3 bestätigt diese Zuordnung. Einzelne Werte können später ohne Codeänderung angepasst werden.

**Widersprüche in der StuPO (E16).** An einigen Stellen widerspricht sich die StuPO. Dann gilt Anlage 2, weil laut §8 Abs. 2 das Studium nach dieser Anlage durchgeführt wird. Ausnahme: die Modulart (E9).
- B26: Anlage 2 sagt P, Anlage 5 sagt WP → P
- B56: Anlage 6 führt das Modul **zweimal** auf, auf S. 324 mit 5 LP („Projects in Business“) und auf S. 325 mit 6 LP („Business Projects“). Anlage 2, die Gewichtungstabelle in §15 und die Semestersumme von 31 LP sagen übereinstimmend 6 → **6 LP**. Die 5 in Anlage 6 ist ein Druckfehler
- B24 heißt „Webtechnologien“: so in Anlage 2, in Anlage 6 und in der Liste der Modulgruppen in §14 Abs. 2. Hier gibt es keinen Widerspruch
- EV von B31 und B53 weichen im Teilzeitplan (Anlage 3) ab → Anlage 2
- B43: Anlage 2 sagt WP, §11 Abs. 1 sagt „Pflichtpraktikum“ → P (siehe E9)

## 6. Durchgespieltes Beispiel: B34 mit NV B11

**Daten:**

| Tabelle | Zeilen |
|---|---|
| modul | B11 Programmierung 1, B34 Softwareentwicklungsprojekt, B21 Programmierung 2, B24 Webtechnologien |
| voraussetzung | (B34, `NOTWENDIG`, vorausgesetzt B11), (B34, `EMPFOHLEN`, B21), (B34, `EMPFOHLEN`, B24) |
| semester | WS 2026, SS 2027, WS 2027 (die IDs sind egal, verglichen wird über `jahr` und `art`) |
| nutzende | 10, Rolle `STUDIERENDE` |
| studierende | nutzende_id 10, Startsemester WS 2026 |
| plan_eintrag | (nutzende_id 10, B11, WS 2026), (nutzende_id 10, B34, WS 2027) |

**Prüfung des Plans der Person mit nutzende_id 10:**

1. Alle `voraussetzung`-Zeilen für B34 laden. Das ergibt eine notwendige (B11) und zwei empfohlene (B21, B24).
2. Notwendig B11: Gibt es eine `leistung` der Person mit nutzende_id 10 für B11 mit `BESTANDEN`, ist die Bedingung erfüllt.
3. Sonst: Liegt der `plan_eintrag` für B11 in einem früheren Semester als WS 2027 (verglichen über `jahr` und `art`) und gibt es keine `leistung` mit `NICHT_BESTANDEN` für B11, ist der Plan ebenfalls zulässig (E2).
4. Trifft beides nicht zu, entsteht ein **Fehler**: „B34 braucht B11 (notwendig)“.
5. Empfohlen B21 und B24: Fehlen beide im Plan und unter den bestandenen Modulen, entstehen zwei **Warnungen**. Der Plan bleibt gültig.

Ergebnis:
- Plan mit B11 im WS 2026 und B34 im WS 2027, B11 noch ohne Ergebnis → gültig.
- WS 2026 ist vorbei, die Note für B11 fehlt noch → gültig, mit Hinweis „Ergebnis ausstehend“.
- B11 ist als `NICHT_BESTANDEN` eingetragen → **Fehler**, obwohl B11 im Plan steht.
- Plan mit B34 und ohne B11 → ungültig.

## 7. Klassenentwurf (Java, Spring Boot / JPA)

```mermaid
classDiagram
    class Modul {
        String code
        String bezeichnung
        Integer fachsemester
        Art art
        Bereich bereich
        Boolean mitAuswahl
        Integer lp
        Integer swsVorlesung
        Integer swsUebung
        String niveaustufe
        Turnus turnus
        Boolean zaehltInX1
        Boolean benotet
    }
    class ModulTeil {
        Modul modul
        String teilCode
        String bezeichnung
        Integer sws
    }
    class Voraussetzung {
        Integer voraussetzungId
        Modul modul
        VoraussetzungsArt art
        Modul vorausgesetztesModul
        Integer minLp
        Integer toleranzLp
    }
    class Wahlangebot {
        String code
        String bezeichnung
        AngebotsGruppe gruppe
        String niveaustufe
        Integer sws
        Modul empfohlenesModul
    }
    class Semester {
        Integer semesterId
        Integer jahr
        SemesterArt art
    }
    class Nutzende {
        Integer nutzendeId
        String email
        String passwortHash
        Rolle rolle
    }
    class Studierende {
        Nutzende nutzende
        Semester startsemester
    }
    class PlanEintrag {
        Integer planEintragId
        Studierende studierende
        Modul modul
        Wahlangebot wahlangebot
        String kursCode
        String kursTitel
        Semester semester
    }
    class Leistung {
        Integer leistungId
        Studierende studierende
        Modul modul
        Wahlangebot wahlangebot
        String kursCode
        String kursTitel
        Semester semester
        Status status
        BigDecimal note
        Integer anzahlVersuche
    }
    class Rolle {
        <<enumeration>>
        STUDIERENDE
        PROFESSOR_IN
    }
    class SemesterArt {
        <<enumeration>>
        WS
        SS
    }
    class Art {
        <<enumeration>>
        P
        WP
    }
    class Bereich {
        <<enumeration>>
        FACH
        AWE
    }
    class Turnus {
        <<enumeration>>
        WS
        SS
        BEIDE
    }
    class AngebotsGruppe {
        <<enumeration>>
        WP
        SPRACHE
    }
    class VoraussetzungsArt {
        <<enumeration>>
        NOTWENDIG
        EMPFOHLEN
    }
    class Status {
        <<enumeration>>
        BELEGT
        BESTANDEN
        NICHT_BESTANDEN
    }
    class PlanPruefer {
        pruefe(Nutzende nutzende) List~Verstoss~
    }
    class Verstoss {
        Schwere schwere
        Modul modul
        String meldung
    }

    Modul "1" --> "*" ModulTeil
    Modul "1" --> "*" Voraussetzung : hat
    Modul "0..1" --> "*" Voraussetzung : ist vorausgesetzt
    Modul "0..1" --> "*" Wahlangebot : empfohlene Voraussetzung
    Nutzende "1" --> "0..1" Studierende
    Semester "1" --> "*" Studierende : Startsemester
    Studierende "1" --> "*" PlanEintrag
    Modul "1" --> "*" PlanEintrag
    Wahlangebot "0..1" --> "*" PlanEintrag
    Semester "1" --> "*" PlanEintrag
    Studierende "1" --> "*" Leistung
    Modul "1" --> "*" Leistung
    Wahlangebot "0..1" --> "*" Leistung
    Semester "0..1" --> "*" Leistung
    PlanPruefer ..> PlanEintrag
    PlanPruefer ..> Leistung
    PlanPruefer ..> Voraussetzung
    PlanPruefer ..> Verstoss
```

`Schwere` hat die Werte `FEHLER` (notwendig, oder LP unter `min_lp − toleranz_lp`) und `WARNUNG` (empfohlen, oder LP im Toleranzbereich). Zusätzlich gibt es `HINWEIS` für ein vorausgesetztes Modul, das in einem vergangenen Semester geplant ist, für das aber noch kein Ergebnis vorliegt („Ergebnis ausstehend“). Der Name `PlanPruefer` ist ein Vorschlag für die Klasse, die Pläne gegen die Voraussetzungen prüft.

## 8. Entscheidungen

Alle Punkte sind im Team entschieden und, soweit sie die Datenbank betreffen, in `V2__stupo_seed.sql` umgesetzt.

| Nr. | Punkt | Entscheidung |
|---|---|---|
| E1 | Spalte `modul.benotet` | ergänzen. Bestätigt durch StuPO §10 Abs. 1: nur das Fachpraktikum ist unbenotet |
| E2 | Wann gilt eine notwendige Voraussetzung als erfüllt, und was passiert dann | bestanden **oder** in einem früheren Semester geplant und nicht `NICHT_BESTANDEN`. Es zählt das Ergebnis, nicht das Datum, weil Noten oft erst nach Semesterbeginn kommen (RStPO §16 Abs. 5, §17 Abs. 7). „Erfüllt ja/nein“ wird berechnet, nicht gespeichert.<br>**Speichern wird nie blockiert:** Der Plan lässt sich auch mit nicht erfüllter NV sichern, das Backend liefert die Verstöße mit und das Frontend zeigt das Modul grau mit Meldung. Sonst könnten Studierende während der Belegung nicht weiterplanen, solange nur die Note fehlt |
| E3 | Zeitslots und Gruppen (`CourseOffering`, `CourseGroup`, `Meeting`) | weglassen. **Zeitüberschneidungen sind nicht im Projektumfang**, geprüft werden nur die Voraussetzungen aus der StuPO (Folie 29). Das Modell bleibt bei 9 Tabellen |
| E4 | `StuPO` als eigene Tabelle | weglassen, Modell gilt für StuPO 2024 |
| E5 | Fehlversuche (`ModuleAttempt` im Ticket) | keine eigene Tabelle, `leistung` hat eine Zeile pro Modul (RStPO §18 Abs. 1: Die Wiederholung ersetzt die alte Note). Zähler `anzahl_versuche` (1–4) speichert einheitlich in Generator und API alle bisherigen Versuche inkl. des aktuellen (auch bei `BELEGT` und `BESTANDEN`), u. a. für Wiederholungsstatistik und Warnungen vor dem letzten Versuch (RStPO §18 Abs. 3) |
| E6 | Sprachvarianten laut StuPO-Anlage 5 (B63 + B64 als ein 4-LP-Modul) | in v1 nicht modelliert. Eine zweite Fremdsprache oder vertiefte Sprache bei B63/B64 wird über `kurs_code` eingetragen |
| E7 | Namen in Tabellen und Klassen | Deutsch wie in der Skizze, das Ticket nennt englische Namen |
| E8 | Gendergerechte Sprache | Texte nutzen Unterstrich-Formen oder neutrale Begriffe wie in den Projektfolien (Professor_in, Studierende, Personen im Team). Technische Bezeichner sind ebenfalls neutral: Tabelle `nutzende`, Rollenwerte `STUDIERENDE` und `PROFESSOR_IN` |
| E9 | Modulart nach Realität statt StuPO | **Entschieden:** B34, B43, B56 sowie B16, B26, B63, B64 = `P`, nur B41 und B54 = `WP` (Empfehlung Prof. Mihaljevic, 13.10.2026). Bei den sieben `P`-Modulen liegt der Platz im Studienplan fest, gewählt wird nur der Inhalt über `mit_auswahl` |
| E10 | Auswahl bei Modulen | neue Spalte `modul.mit_auswahl`. Liste plus eigene Eingabe für B41/B54 und B16/B26, bei AWE nur eigene Eingabe mit Pflicht-Veranstaltungsnummer. Neue Spalten `kurs_code` und `kurs_titel` in `plan_eintrag` und `leistung` |
| E11 | AWE | neue Spalte `modul.bereich` (`FACH`/`AWE`), nicht als dritter Wert in `art` |
| E12 | SWS | getrennt in `sws_vorlesung` und `sws_uebung`. PS-Stunden zählen als Übung |
| E13 | Turnus | neue Spalte `modul.turnus` (`WS`/`SS`/`BEIDE`), vorerst aus dem Fachsemester befüllt |
| E14 | Bachelorarbeit | `toleranz_lp` als Warnbereich (141–150 LP) und 17 zusätzliche NV-Zeilen für Semester 1–3 (RStPO §25). B65: NV B66 und 177 LP |
| E15 | Erlaubte Noten | nur Werte laut RStPO §17 Abs. 1, als CHECK-Constraint |
| E16 | Widersprüche in der StuPO | es gilt Anlage 2, außer bei der Modulart (E9) |
| E17 | Geltungsbereich | nur Vollzeitstudium. Teilzeitplan (Anlage 3) nicht abgebildet |
| E18 | Aktuelles Semester | feste Regel im Code (WS 1.10.–31.3., SS 1.4.–30.9.), keine Datumsspalten. Entscheidet nicht über erfüllte Voraussetzungen (siehe E2) |
| E19 | Semesterzeilen | legt die App automatisch an, wenn sie gebraucht werden |
| E20 | Rolle `PROFESSOR_IN` | **Entschieden:** nicht selbst wählbar, wird von Hand in der Datenbank gesetzt. Eine automatische Vergabe über E-Mail-Adressen ist ein mögliches Nice-to-have, für das Modell ändert sich dadurch nichts |
| E21 | Anerkannte Leistungen | als `BESTANDEN` eintragen, kein eigener Status. Unbenotet anerkannt = 4,0 (RStPO §32 Abs. 3) |
| E22 | Weitere Bedingungen | CHECK, UNIQUE und Service-Regeln laut Abschnitt 3 |
| E23 | Reihenfolge von Semestern | immer über `jahr` und `art` vergleichen, nie über `semester_id` |
| E23 | Fachpraktikum setzt 60 LP voraus | neue NV-Zeile für B43 mit `min_lp` 60 und `toleranz_lp` 0 (Anlage 2, StuPO §11 Abs. 4). In v2 übersehen, deshalb nachgetragen |
| E24 | Umfang von `zaehlt_in_x1` | `false` nicht nur bei B11–B16, sondern auch bei B43 (unbenotet), B66 (Größe X2) und B65 (Größe X3). Probe: die übrigen Module ergeben die 115 LP aus der Tabelle in StuPO §15 |
| E25 | SWS ohne Angabe | als `0` führen, nicht als NULL. Betrifft B43 und B66. Damit bleibt die NOT-NULL-Bedingung aus V1 unverändert und es braucht keine Schema-Migration |
| E26 | Sprachangebote je Niveau | eine Zeile pro Sprache **und** Niveau (10 Zeilen), weil dieselbe Sprache in B16 und B26 auf unterschiedlichen GER-Niveaus läuft. `niveaustufe` trennt die Module (`1a` = B16, `1b` = B26), das GER-Niveau steht in `code` und `bezeichnung`. „Gleiche Sprache in B16 und B26“ prüft der Service über das Präfix vor dem Unterstrich |
| E27 | Zielzeile von `plan_eintrag.nutzende_id` und `leistung.nutzende_id` | beide zeigen auf **`studierende`**, nicht auf `nutzende`. Nur Studierende planen Module und erbringen Leistungen. Da eine Person mit der Rolle `PROFESSOR_IN` keine Zeile in `studierende` hat, kann sie schon durch den Fremdschlüssel keinen Plan und keine Leistung bekommen; das muss der Service nicht zusätzlich prüfen. So in V1 umgesetzt, die Diagramme in diesem Dokument zeigten bis jetzt fälschlich `nutzende` |
| E29 | Rollenfeld in der API | Das Feld heißt überall `role`, nicht `rolle`. Betrifft `RegisterResponse`, `LoginResponse`, `MeResponse` und das Frontend. Bisher nur als „D1" in #60 zitiert |
| E30 | Verstöße im Plan | `GET /api/plan` hängt an jeden Eintrag `prerequisitesMet` (true/false) und `violations` (`severity`, `prerequisiteCode`, `message`). Nichts davon wird gespeichert, es wird bei jeder Anfrage berechnet. Bisher ebenfalls als „D1" zitiert (#73) — die Doppelbelegung ist damit aufgelöst. Seit US-38 ist die Antwort nach Semestern gruppiert: `{ startSemester, totalLp, semesters: [{ semester, lp, entries: [...] }] }`, Semester zeitlich sortiert, Einträge nach Modulcode; `prerequisitesMet` und `violations` hängen an jedem Eintrag in `entries`. Die flache Liste aus US-33 ist damit abgelöst. Lesen steht in `PlanQueryService`, Schreiben in `PlanService` |
| E31 | Planbarer Zeitraum | Planbar ist jedes Semester ab dem Startsemester. Davor → **400** mit `semester` in `errors`. Bisher als „D4" zitiert (#66) |
| E32 | Was das Speichern blockiert | Nicht erfüllte Voraussetzungen blockieren das Speichern nie (E2). Der **Turnus blockiert dagegen schon**: ein Modul darf nur in ein Semester der passenden Art, sonst **400**. Das Jahr ist frei — ein WS-Modul darf in WS 2026, WS 2027 oder WS 2028 liegen, nur nie in einem SS. Seit US-39 blockieren außerdem **Auswahl-Konflikte zwischen Partner-Modulen** (E39). Bisher als „D5" zitiert (#66), das beides zusammengefasst hat; am 05.11.2026 getrennt, am 23.11.2026 um E39 ergänzt |
| E33 | Antwort auf POST/PUT im Plan | `POST` und `PUT` auf `/api/plan/entries` antworten mit dem gespeicherten Eintrag inklusive `id`. Das Frontend lädt danach `GET /api/plan` neu. Bisher als „D7" zitiert (#66, #73) |
| E34 | Keine ADMIN-Rolle | Es gibt nur `STUDIERENDE` und `PROFESSOR_IN`. Eine ADMIN-Rolle wird bewusst nicht eingeführt; die offene Frage aus E1.6 ist damit beantwortet. Stand bisher nur in `docs/architektur.md`, nicht in dieser Tabelle |
| E35 | Startsemester | Das Studium beginnt nur im Wintersemester (StuPO §8 Abs. 1). Die Registrierung akzeptiert deshalb ausschließlich `WS JJJJ` |
| E36 | Fremde Planeinträge | Ein Planeintrag, der nicht existiert oder einer anderen Person gehört, ergibt bei `PUT` und `DELETE` auf `/api/plan/entries/{id}` in beiden Fällen **404** mit derselben Meldung, nicht 403. So lässt sich nicht herausfinden, welche IDs es gibt. Umgesetzt über `findByPlanEintragIdAndStudierende` (US-39) |
| E37 | Modul eines Planeintrags ist fest | `PUT /api/plan/entries/{id}` ändert nur Semester und Auswahl. Ein anderer `moduleCode` als im Eintrag ergibt **400** mit `moduleCode` in `errors`; dafür den Eintrag löschen und das neue Modul einplanen (US-39) |
| E38 | Löschen von Planeinträgen | `DELETE` entfernt nur den einen Eintrag. Abhängige Einträge bleiben stehen (z. B. B26 nach dem Löschen von B16); die Regeln werden erst beim nächsten Ändern wieder geprüft (US-39) |
| E39 | Auswahl-Konflikte zwischen Partner-Modulen | B16 und B26 müssen dieselbe Sprache haben (Präfix vor dem Unterstrich, z. B. `EN_B2.1` und `EN_B2.2`). B41 und B54 dürfen nicht dasselbe WP-Angebot haben. Geprüft wird gegen den eigenen Plan und gegen bestandene Leistungen, beim Einplanen und beim Verschieben gleich (`pruefeAuswahlKonflikte`). Ein Konflikt **blockiert das Speichern**: **400** mit `offerCode` in `errors` (US-39, Inhalt von US-41) |
