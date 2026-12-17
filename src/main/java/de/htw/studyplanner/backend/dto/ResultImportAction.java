package de.htw.studyplanner.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Aktion eines Eintrags bei {@code POST /api/results/import} (US-85).
 */
@Schema(description = "Ergebnis der Prüfung eines Import-Eintrags")
public enum ResultImportAction {
    /** Modul hat noch keine gespeicherte Leistung und würde neu angelegt werden. */
    CREATE,
    /** Modul hat bereits eine Leistung, die sich durch den Import ändern würde. */
    UPDATE,
    /** Gespeicherte Leistung stimmt in allen Feldern bereits mit dem Import überein. */
    UNCHANGED,
    /** Eintrag ist ungültig oder Modulcode unbekannt. */
    ERROR
}
