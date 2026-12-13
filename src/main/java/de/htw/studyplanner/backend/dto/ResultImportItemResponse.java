package de.htw.studyplanner.backend.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Ergebnis eines einzelnen Eintrags in der Antwort von {@code POST /api/results/import} (US-85).
 *
 * @param index      0-basierter Index des Eintrags in der Anfrage
 * @param moduleCode Modulcode des Eintrags
 * @param action     CREATE, UPDATE, UNCHANGED oder ERROR
 * @param current    bisher gespeicherte Leistung (bei UPDATE/UNCHANGED) oder {@code null}
 * @param errors     gefundene Feldfehler (bei ERROR), sonst leer
 */
@Schema(description = "Prüf- oder Importergebnis für einen einzelnen Eintrag")
public record ResultImportItemResponse(

        @Schema(description = "Index in der Eingabeliste", example = "0")
        int index,

        @Schema(description = "Modulcode", example = "B11")
        String moduleCode,

        @Schema(description = "Geplante bzw. durchgeführte Aktion", example = "CREATE")
        ResultImportAction action,

        @Schema(description = "Bisher gespeicherte Leistung, falls vorhanden", nullable = true)
        ResultResponse current,

        @Schema(description = "Liste der Fehler bei diesem Eintrag (leer, wenn gültig)")
        List<ApiFieldError> errors
) {
}
