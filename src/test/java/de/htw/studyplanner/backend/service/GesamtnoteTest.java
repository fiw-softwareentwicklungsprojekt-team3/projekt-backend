package de.htw.studyplanner.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Tests für die Gesamtnote nach StuPO § 15 Abs. 1: X = 0,75·X1 + 0,15·X2 + 0,10·X3,
 * nach der zweiten Nachkommastelle abgeschnitten und auf eine Nachkommastelle gerundet.
 */
class GesamtnoteTest {

    private static BigDecimal d(String wert) {
        return new BigDecimal(wert);
    }

    @Test
    void gewichtetMitDreiTeilnoten() {
        // 0,75·2,02 + 0,15·1,3 + 0,10·1,0 = 1,515 + 0,195 + 0,1 = 1,81 → 1,8
        assertThat(ProgressService.gesamtnote(d("2.02"), d("1.3"), d("1.0"))).isEqualByComparingTo("1.8");
    }

    @Test
    void rundetAbHalbAuf() {
        // 0,75·2,00 + 0,15·1,0 + 0,10·2,0 = 1,5 + 0,15 + 0,2 = 1,85 → 1,9
        assertThat(ProgressService.gesamtnote(d("2.00"), d("1.0"), d("2.0"))).isEqualByComparingTo("1.9");
    }

    @Test
    void schneidetVorDemRundenNachZweiStellenAb() {
        // 0,75·2,33 + 0,15·1,7 + 0,10·2,0 = 1,7475 + 0,255 + 0,2 = 2,2025 → 2,20 → 2,2
        assertThat(ProgressService.gesamtnote(d("2.33"), d("1.7"), d("2.0"))).isEqualByComparingTo("2.2");
    }

    @Test
    void ohneEineTeilnoteGibtEsKeineGesamtnote() {
        assertThat(ProgressService.gesamtnote(null, d("1.3"), d("1.0"))).isNull();
        assertThat(ProgressService.gesamtnote(d("2.02"), null, d("1.0"))).isNull();
        assertThat(ProgressService.gesamtnote(d("2.02"), d("1.3"), null)).isNull();
    }
}
