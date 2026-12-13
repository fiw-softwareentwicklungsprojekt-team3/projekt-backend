package de.htw.studyplanner.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Antwort von {@code GET /api/progress} (US-58): Studienfortschritt der angemeldeten Person.
 *
 * @param earnedLp               Summe der LP aller bestandenen Leistungen
 * @param plannedLp              LP der geplanten Module, die noch nicht bestanden sind
 * @param totalLp                LP des ganzen Studiums (180)
 * @param progressPercent        {@code earnedLp} in Prozent von {@code totalLp}, eine Nachkommastelle
 * @param averageGrade           LP-gewichteter Notenschnitt, auf eine Nachkommastelle abgeschnitten;
 *                               {@code null}, wenn es noch keine Note gibt
 * @param finalGradeAverage      Größe X1 der Gesamtnote (StuPO § 15): LP-gewichteter Schnitt der 23 Module
 *                               aus der Tabelle in § 15 ({@code zaehlt_in_x1}, ohne B11–B16, B43, B65, B66),
 *                               nach der zweiten Nachkommastelle abgeschnitten; {@code null} ohne solche Noten
 * @param finalGrade             Gesamtnote X = 0,75·X1 + 0,15·X2 (Bachelorarbeit) + 0,10·X3 (Kolloquium),
 *                               abgeschnitten nach der zweiten und gerundet auf eine Nachkommastelle
 *                               (StuPO § 15); {@code null}, solange B66 oder B65 keine bestandene Note hat
 * @param bachelorThesisEligible {@code true}, wenn die Bachelorarbeit (B66) regulär angemeldet werden darf:
 *                               Sem. 1–3 bestanden und mindestens 151 LP (StuPO § 12)
 * @param bachelorThesisNeedsApproval {@code true} bei Sem. 1–3 bestanden und 141–150 LP: Anmeldung nur mit
 *                               Zulassung durch den Prüfungsausschuss (RStPO § 25 Abs. 1)
 * @param openModules            noch nicht bestandene Pflichtmodule, sortiert nach Fachsemester und Code
 */
@Schema(description = "Studienfortschritt der angemeldeten Person")
public record ProgressResponse(
        @Schema(example = "65") int earnedLp,
        @Schema(description = "LP der geplanten, noch nicht bestandenen Module", example = "20")
        int plannedLp,
        @Schema(example = "180") int totalLp,
        @Schema(example = "36.1") double progressPercent,
        @Schema(description = "LP-gewichtet, abgeschnitten (RStPO); null ohne Noten",
                nullable = true, example = "2.3") BigDecimal averageGrade,
        @Schema(description = "Größe X1 der Gesamtnote (StuPO § 15): LP-gewichteter Schnitt ohne "
                + "1. Semester (B11–B16), B43, B65 und B66, nach zwei Nachkommastellen abgeschnitten; null ohne Noten",
                nullable = true, example = "2.02") BigDecimal finalGradeAverage,
        @Schema(description = "Gesamtnote X = 0,75·X1 + 0,15·X2 (Bachelorarbeit) + 0,10·X3 (Kolloquium), "
                + "abgeschnitten nach zwei und gerundet auf eine Nachkommastelle (StuPO § 15); "
                + "null, solange Bachelorarbeit oder Kolloquium keine bestandene Note haben",
                nullable = true, example = "1.8") BigDecimal finalGrade,
        @Schema(description = "Bachelorarbeit (B66) regulär möglich: Sem. 1–3 bestanden und mindestens 151 LP")
        boolean bachelorThesisEligible,
        @Schema(description = "Bachelorarbeit nur mit Zulassung durch den Prüfungsausschuss: "
                + "Sem. 1–3 bestanden und 141–150 LP")
        boolean bachelorThesisNeedsApproval,
        List<OpenModuleDto> openModules) {
}
