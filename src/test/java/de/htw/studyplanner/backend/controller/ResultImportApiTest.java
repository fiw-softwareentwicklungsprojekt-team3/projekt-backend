package de.htw.studyplanner.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import de.htw.studyplanner.backend.TestcontainersConfiguration;
import de.htw.studyplanner.backend.model.Leistung;
import de.htw.studyplanner.backend.model.Nutzende;
import de.htw.studyplanner.backend.model.Rolle;
import de.htw.studyplanner.backend.model.Semester;
import de.htw.studyplanner.backend.model.SemesterArt;
import de.htw.studyplanner.backend.model.Status;
import de.htw.studyplanner.backend.model.Studierende;
import de.htw.studyplanner.backend.repository.LeistungRepository;
import de.htw.studyplanner.backend.repository.NutzendeRepository;
import de.htw.studyplanner.backend.repository.SemesterRepository;
import de.htw.studyplanner.backend.repository.StudierendeRepository;
import de.htw.studyplanner.backend.security.JwtService;

/**
 * Integrationstests für {@code POST /api/results/import} (US-85).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ResultImportApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private NutzendeRepository nutzendeRepository;
    @Autowired private StudierendeRepository studierendeRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private LeistungRepository leistungRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PlatformTransactionManager transactionManager;

    private record TestKonto(Studierende studierende, String token) {
    }

    private TestKonto neueStudierende() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Nutzende n = nutzendeRepository.save(new Nutzende(
                    "import-" + UUID.randomUUID() + "@student.htw-berlin.de",
                    "hash-egal",
                    Rolle.STUDIERENDE));
            Semester ws2025 = semesterRepository.findByJahrAndArt(2025, SemesterArt.WS)
                    .orElseGet(() -> semesterRepository.save(new Semester(2025, SemesterArt.WS)));
            Studierende s = studierendeRepository.save(new Studierende(n, ws2025));
            return new TestKonto(s, "Bearer " + jwtService.generateToken(n));
        });
    }

    private String neueProfessorin() {
        Nutzende prof = new TransactionTemplate(transactionManager).execute(status ->
                nutzendeRepository.save(new Nutzende(
                        "prof-import-" + UUID.randomUUID() + "@htw-berlin.de",
                        "hash-egal",
                        Rolle.PROFESSOR_IN)));
        return "Bearer " + jwtService.generateToken(prof);
    }

    private ResultActions postImport(String token, String json) throws Exception {
        var req = post("/api/results/import")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (token != null) {
            req.header("Authorization", token);
        }
        return mockMvc.perform(req);
    }

    private void putLeistung(String token, String modul, String json) throws Exception {
        mockMvc.perform(put("/api/results/" + modul)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    @Test
    void dryRunSpeichertNichtsUndErkenntCreateUpdateUnchangedUndUnknown() throws Exception {
        TestKonto konto = neueStudierende();
        putLeistung(konto.token(), "B11", """
                { "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.3, "attempt": 1 }""");
        putLeistung(konto.token(), "B12", """
                { "status": "NICHT_BESTANDEN", "semester": "WS 2025", "grade": 5.0, "attempt": 1 }""");

        postImport(konto.token(), """
                {
                  "dryRun": true,
                  "items": [
                    { "moduleCode": "B11", "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.3, "attempt": 1 },
                    { "moduleCode": "B12", "status": "BESTANDEN", "semester": "SS 2026", "grade": 2.0, "attempt": 2 },
                    { "moduleCode": "B13", "status": "BESTANDEN", "semester": "WS 2025", "grade": 1.7 },
                    { "moduleCode": "UNBEKANNT", "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.0 }
                  ]
                }""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.items[0].action").value("UNCHANGED"))
                .andExpect(jsonPath("$.items[0].current.moduleCode").value("B11"))
                .andExpect(jsonPath("$.items[1].action").value("UPDATE"))
                .andExpect(jsonPath("$.items[1].current.status").value("NICHT_BESTANDEN"))
                .andExpect(jsonPath("$.items[2].action").value("CREATE"))
                .andExpect(jsonPath("$.items[2].current").doesNotExist())
                .andExpect(jsonPath("$.items[3].action").value("ERROR"))
                .andExpect(jsonPath("$.items[3].errors[0].field").value("moduleCode"));

        // dryRun hat B13 nicht angelegt und B12 nicht geändert
        List<Leistung> inDb = leistungRepository.findByStudierende(konto.studierende());
        assertThat(inDb).hasSize(2);
        assertThat(inDb).anySatisfy(l -> {
            assertThat(l.getModul().getCode()).isEqualTo("B12");
            assertThat(l.getStatus()).isEqualTo(Status.NICHT_BESTANDEN);
        });
    }

    @Test
    void fehlerhafterEintragBeiDryRunFalseSpeichertNichts() throws Exception {
        TestKonto konto = neueStudierende();
        putLeistung(konto.token(), "B11", """
                { "status": "BELEGT", "semester": "WS 2025" }""");

        postImport(konto.token(), """
                {
                  "dryRun": false,
                  "items": [
                    { "moduleCode": "B11", "status": "BESTANDEN", "semester": "WS 2025", "grade": 1.7, "attempt": 1 },
                    { "moduleCode": "B13", "status": "BESTANDEN", "semester": "WS 2025", "grade": 5.0 }
                  ]
                }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.items[0].action").value("UPDATE"))
                .andExpect(jsonPath("$.items[1].action").value("ERROR"))
                .andExpect(jsonPath("$.items[1].errors[0].field").value("grade"));

        // Rollback/keine Speicherung: B11 ist weiterhin BELEGT, B13 existiert nicht
        List<Leistung> inDb = leistungRepository.findByStudierende(konto.studierende());
        assertThat(inDb).hasSize(1);
        assertThat(inDb.get(0).getModul().getCode()).isEqualTo("B11");
        assertThat(inDb.get(0).getStatus()).isEqualTo(Status.BELEGT);
    }

    @Test
    void gueltigerImportSpeichertCreateUndUpdateUndSetztAttemptDirekt() throws Exception {
        TestKonto konto = neueStudierende();
        putLeistung(konto.token(), "B11", """
                { "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.3, "attempt": 1 }""");

        postImport(konto.token(), """
                {
                  "dryRun": false,
                  "items": [
                    { "moduleCode": "B11", "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.3, "attempt": 1 },
                    { "moduleCode": "B12", "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.0, "attempt": 2 },
                    { "moduleCode": "B13", "status": "BESTANDEN", "semester": "WS 2025", "grade": 1.3 }
                  ]
                }""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true))
                .andExpect(jsonPath("$.items[0].action").value("UNCHANGED"))
                .andExpect(jsonPath("$.items[1].action").value("CREATE"))
                .andExpect(jsonPath("$.items[2].action").value("CREATE"));

        List<Leistung> inDb = leistungRepository.findByStudierende(konto.studierende());
        assertThat(inDb).hasSize(3);
        assertThat(inDb).anySatisfy(l -> {
            assertThat(l.getModul().getCode()).isEqualTo("B12");
            assertThat(l.getAnzahlVersuche()).isEqualTo(2);
            assertThat(l.getNote()).isEqualByComparingTo(new BigDecimal("2.0"));
        });
        assertThat(inDb).anySatisfy(l -> {
            assertThat(l.getModul().getCode()).isEqualTo("B13");
            assertThat(l.getAnzahlVersuche()).isEqualTo(1);
        });
    }

    @Test
    void doppelterModulcodeLiefert400MitIndex() throws Exception {
        TestKonto konto = neueStudierende();

        postImport(konto.token(), """
                {
                  "dryRun": true,
                  "items": [
                    { "moduleCode": "B11", "status": "BELEGT", "semester": "WS 2025" },
                    { "moduleCode": "B11", "status": "BESTANDEN", "semester": "WS 2025", "grade": 2.0 }
                  ]
                }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[1].moduleCode"));
    }

    @Test
    void ueber100EintraegeLiefert400() throws Exception {
        TestKonto konto = neueStudierende();
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < 101; i++) {
            if (i > 0) {
                items.append(',');
            }
            items.append("""
                    { "moduleCode": "B%d", "status": "BELEGT", "semester": "WS 2025" }""".formatted(i));
        }

        postImport(konto.token(), """
                { "dryRun": true, "items": [%s] }""".formatted(items))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items"));
    }

    @Test
    void importBetrifftNurEigeneLeistungen() throws Exception {
        TestKonto personA = neueStudierende();
        TestKonto personB = neueStudierende();

        postImport(personA.token(), """
                {
                  "dryRun": false,
                  "items": [
                    { "moduleCode": "B11", "status": "BESTANDEN", "semester": "WS 2025", "grade": 1.7 }
                  ]
                }""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));

        assertThat(leistungRepository.findByStudierende(personA.studierende())).hasSize(1);
        assertThat(leistungRepository.findByStudierende(personB.studierende())).isEmpty();
    }

    @Test
    void zugriffNurFuerStudierende() throws Exception {
        String profToken = neueProfessorin();
        String body = """
                {
                  "dryRun": true,
                  "items": [
                    { "moduleCode": "B11", "status": "BELEGT", "semester": "WS 2025" }
                  ]
                }""";

        postImport(null, body).andExpect(status().isUnauthorized());
        postImport(profToken, body).andExpect(status().isForbidden());
    }
}
