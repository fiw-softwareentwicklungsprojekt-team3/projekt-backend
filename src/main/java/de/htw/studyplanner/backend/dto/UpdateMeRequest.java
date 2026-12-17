package de.htw.studyplanner.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * Body von {@code PUT /api/me}: Startsemester der angemeldeten Studierenden ändern.
 *
 * <p>Nur Studierende können ihr Startsemester ändern; Professor_innen haben keins.
 * Das Format muss exakt {@code WS JJJJ} entsprechen, da Studierende laut Prüfungsordnung
 * nur im Wintersemester beginnen dürfen.
 *
 * @param startSemester neues Startsemester im Format "WS JJJJ"
 */
@Schema(description = "Anfrage zum Ändern des Profils")
public class UpdateMeRequest {

    @Pattern(regexp = "WS \\d{4}", message = "startSemester muss das Format \"WS JJJJ\" haben")
    @Schema(description = "Neues Startsemester im Format \"WS JJJJ\"; Feld kann ausgelassen werden",
            example = "WS 2025", nullable = true)
    private String startSemester;

    @Min(value = 15, message = "maxLpPerSemester muss mindestens 15 LP betragen")
    @Max(value = 35, message = "maxLpPerSemester darf höchstens 35 LP betragen")
    @Schema(description = "Eigene LP-Grenze zwischen 15 und 35; null setzt auf den Standard zurück",
            example = "20", nullable = true)
    private Integer maxLpPerSemester;

    @JsonIgnore
    private boolean startSemesterSet;

    @JsonIgnore
    private boolean maxLpPerSemesterSet;

    public String getStartSemester() {
        return startSemester;
    }

    public void setStartSemester(String startSemester) {
        this.startSemester = startSemester;
        this.startSemesterSet = true;
    }

    public Integer getMaxLpPerSemester() {
        return maxLpPerSemester;
    }

    public void setMaxLpPerSemester(Integer maxLpPerSemester) {
        this.maxLpPerSemester = maxLpPerSemester;
        this.maxLpPerSemesterSet = true;
    }

    public boolean isStartSemesterSet() {
        return startSemesterSet;
    }

    public boolean isMaxLpPerSemesterSet() {
        return maxLpPerSemesterSet;
    }
}
