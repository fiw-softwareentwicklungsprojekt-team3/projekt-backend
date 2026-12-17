package de.htw.studyplanner.backend.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body von {@code POST /api/results/import} (US-85).
 *
 * @param dryRun bei {@code true} nur Vorschau ohne Speichern; bei {@code false} atomares Speichern
 * @param items  1 bis 100 zu prüfende bzw. zu importierende Leistungen
 */
@Schema(description = "Anfrage für den Sammel-Import von Leistungen")
public record ResultImportRequest(

        @Schema(description = "true = nur Vorschau ohne Speichern, false = alles oder nichts speichern",
                example = "true")
        boolean dryRun,

        @NotNull(message = "items darf nicht leer sein")
        @Size(min = 1, max = 100, message = "items muss zwischen 1 und 100 Einträge enthalten")
        @Schema(description = "Liste der zu importierenden Leistungen (1–100 Einträge)")
        List<@NotNull(message = "items darf keine leeren Einträge enthalten") ResultImportItemRequest> items
) {
}
