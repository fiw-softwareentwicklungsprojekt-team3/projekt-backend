package de.htw.studyplanner.backend.dto;

import java.math.BigDecimal;

import de.htw.studyplanner.backend.model.Status;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Ein einzelner Eintrag im Body von {@code POST /api/results/import} (US-85):
 * entspricht {@link ResultRequest} ergänzt um {@code moduleCode}.
 *
 * @param moduleCode  Modulcode, z. B. B11
 * @param status      BELEGT, BESTANDEN oder NICHT_BESTANDEN
 * @param semester    Semester im Format "WS JJJJ" / "SS JJJJ"; leer bei anerkannten Leistungen
 * @param grade       Note; bei BELEGT und unbenoteten Modulen leer
 * @param attempt     Gesamtzahl der Versuche inkl. aktuellem (1–4)
 * @param offerCode   Wahlangebot bei B16, B26, B41, B54
 * @param courseCode  Veranstaltungsnummer bei B63, B64
 * @param courseTitle Veranstaltungstitel bei B63, B64 (optional)
 */
@Schema(description = "Einzelne zu importierende Leistung")
public record ResultImportItemRequest(

        @Schema(description = "Modulcode", example = "B11")
        String moduleCode,

        @Schema(description = "BELEGT, BESTANDEN oder NICHT_BESTANDEN", example = "BESTANDEN")
        Status status,

        @Schema(description = "Semester der Leistung; leer bei anerkannten Leistungen",
                example = "WS 2025", nullable = true)
        String semester,

        @Schema(description = "Note: 1.0 … 4.0 oder 5.0; leer bei BELEGT und unbenoteten Modulen",
                example = "2.3", nullable = true)
        BigDecimal grade,

        @Schema(description = "Zahl aller Versuche inkl. aktuellem (1–4)", example = "1", nullable = true)
        Integer attempt,

        @Schema(description = "Wahlangebot, Pflicht bei B16, B26, B41, B54", example = "WP1", nullable = true)
        String offerCode,

        @Schema(description = "Veranstaltungsnummer, Pflicht bei B63, B64", example = "AWE-123", nullable = true)
        String courseCode,

        @Schema(description = "Veranstaltungstitel bei B63, B64", example = "Rhetorik", nullable = true)
        String courseTitle
) {
    /**
     * Wandelt diesen Import-Eintrag in ein {@link ResultRequest} für die gemeinsame Prüfung um.
     *
     * @return ein {@link ResultRequest} mit denselben Feldern
     */
    public ResultRequest toResultRequest() {
        return new ResultRequest(status, semester, grade, attempt, offerCode, courseCode, courseTitle);
    }
}
