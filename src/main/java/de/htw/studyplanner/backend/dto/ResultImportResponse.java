package de.htw.studyplanner.backend.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Antwort von {@code POST /api/results/import} (US-85) – für {@code dryRun = true} und
 * {@code dryRun = false} gleich aufgebaut.
 *
 * @param saved {@code true}, wenn alle gültigen Änderungen gespeichert wurden; {@code false} bei Vorschau oder Fehler
 * @param items Ergebnis je Eintrag in derselben Reihenfolge wie in der Anfrage
 */
@Schema(description = "Antwort des Sammel-Imports von Leistungen")
public record ResultImportResponse(

        @Schema(description = "true, wenn gespeichert wurde; sonst false", example = "false")
        boolean saved,

        @Schema(description = "Ergebnis je Eintrag aus der Anfrage")
        List<ResultImportItemResponse> items
) {
}
