package de.htw.studyplanner.backend.service;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.htw.studyplanner.backend.model.Leistung;
import de.htw.studyplanner.backend.model.Modul;
import de.htw.studyplanner.backend.model.Nutzende;
import de.htw.studyplanner.backend.model.PlanEintrag;
import de.htw.studyplanner.backend.model.Rolle;
import de.htw.studyplanner.backend.model.Semester;
import de.htw.studyplanner.backend.model.SemesterArt;
import de.htw.studyplanner.backend.model.Status;
import de.htw.studyplanner.backend.model.Studierende;
import de.htw.studyplanner.backend.model.Wahlangebot;
import de.htw.studyplanner.backend.repository.LeistungRepository;
import de.htw.studyplanner.backend.repository.ModulRepository;
import de.htw.studyplanner.backend.repository.NutzendeRepository;
import de.htw.studyplanner.backend.repository.PlanEintragRepository;
import de.htw.studyplanner.backend.repository.StudierendeRepository;
import de.htw.studyplanner.backend.repository.WahlangebotRepository;

/**
 * Legt die drei festen Demo-Konten für Präsentationen und Tests an (US-78):
 * <ul>
 *   <li>Studierende mitten im Studium (Leistungen, Nicht-bestanden, Plan mit Überlast und Verstoß)</li>
 *   <li>Erstsemester ohne Leistungen</li>
 *   <li>Professor:in (direkt ohne Einladungscode)</li>
 * </ul>
 *
 * <p>Alle Demo-Konten erhalten {@code is_synthetic = false}, damit der {@link StudierendenGenerator}
 * sie nicht löscht. Das Anlegen ist idempotent: bereits vorhandene Konten werden übersprungen.
 */
@Service
public class DemoDatenService {

    /** E-Mail der Demo-Studierenden mitten im Studium. */
    public static final String STUDIERENDE_EMAIL = "demo.studierende@student.htw-berlin.de";
    /** Demo-Passwort der Demo-Studierenden (kein echtes Passwort). */
    public static final String STUDIERENDE_PASSWORT = "DemoStudierende2026!";

    /** E-Mail des Demo-Erstsemesters ohne Leistungen. */
    public static final String ERSTI_EMAIL = "demo.ersti@student.htw-berlin.de";
    /** Demo-Passwort des Demo-Erstsemesters (kein echtes Passwort). */
    public static final String ERSTI_PASSWORT = "DemoErsti2026!";

    /** E-Mail der Demo-Professorin. */
    public static final String PROF_EMAIL = "demo.prof@htw-berlin.de";
    /** Demo-Passwort der Demo-Professorin (kein echtes Passwort). */
    public static final String PROF_PASSWORT = "DemoProf2026!";

    private final NutzendeRepository nutzendeRepository;
    private final StudierendeRepository studierendeRepository;
    private final ModulRepository modulRepository;
    private final WahlangebotRepository wahlangebotRepository;
    private final LeistungRepository leistungRepository;
    private final PlanEintragRepository planEintragRepository;
    private final SemesterService semesterService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Erstellt den Service zum Anlegen der Demo-Konten.
     */
    public DemoDatenService(
            NutzendeRepository nutzendeRepository,
            StudierendeRepository studierendeRepository,
            ModulRepository modulRepository,
            WahlangebotRepository wahlangebotRepository,
            LeistungRepository leistungRepository,
            PlanEintragRepository planEintragRepository,
            SemesterService semesterService,
            PasswordEncoder passwordEncoder) {
        this.nutzendeRepository = nutzendeRepository;
        this.studierendeRepository = studierendeRepository;
        this.modulRepository = modulRepository;
        this.wahlangebotRepository = wahlangebotRepository;
        this.leistungRepository = leistungRepository;
        this.planEintragRepository = planEintragRepository;
        this.semesterService = semesterService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Legt die drei Demo-Konten inklusive Beispieldaten an, sofern sie noch nicht existieren.
     *
     * @return Anzahl der neu angelegten Konten (0 bis 3)
     */
    @Transactional
    public int legeDemoDatenAn() {
        int neuAngelegt = 0;

        if (legeProfessorinAn()) {
            neuAngelegt++;
        }
        if (legeErstsemesterAn()) {
            neuAngelegt++;
        }
        if (legeStudierendeMittenImStudiumAn()) {
            neuAngelegt++;
        }

        return neuAngelegt;
    }

    private boolean legeProfessorinAn() {
        if (nutzendeRepository.findByEmail(PROF_EMAIL).isPresent()) {
            return false;
        }
        Nutzende prof = new Nutzende(
                PROF_EMAIL,
                passwordEncoder.encode(PROF_PASSWORT),
                Rolle.PROFESSOR_IN,
                false);
        nutzendeRepository.save(prof);
        return true;
    }

    private boolean legeErstsemesterAn() {
        if (nutzendeRepository.findByEmail(ERSTI_EMAIL).isPresent()) {
            return false;
        }
        Semester ws2026 = semesterService.findenOderNeuAnlegen(2026, SemesterArt.WS);
        Nutzende nutzende = nutzendeRepository.save(new Nutzende(
                ERSTI_EMAIL,
                passwordEncoder.encode(ERSTI_PASSWORT),
                Rolle.STUDIERENDE,
                false));
        studierendeRepository.save(new Studierende(nutzende, ws2026));
        return true;
    }

    private boolean legeStudierendeMittenImStudiumAn() {
        if (nutzendeRepository.findByEmail(STUDIERENDE_EMAIL).isPresent()) {
            return false;
        }

        Semester ws2024 = semesterService.findenOderNeuAnlegen(2024, SemesterArt.WS);
        Semester ss2025 = semesterService.findenOderNeuAnlegen(2025, SemesterArt.SS);
        Semester ws2025 = semesterService.findenOderNeuAnlegen(2025, SemesterArt.WS);
        Semester ss2026 = semesterService.findenOderNeuAnlegen(2026, SemesterArt.SS);
        Semester ws2026 = semesterService.findenOderNeuAnlegen(2026, SemesterArt.WS);
        Semester ss2027 = semesterService.findenOderNeuAnlegen(2027, SemesterArt.SS);
        Semester ws2027 = semesterService.findenOderNeuAnlegen(2027, SemesterArt.WS);

        Nutzende nutzende = nutzendeRepository.save(new Nutzende(
                STUDIERENDE_EMAIL,
                passwordEncoder.encode(STUDIERENDE_PASSWORT),
                Rolle.STUDIERENDE,
                false));
        Studierende studierende = studierendeRepository.save(new Studierende(nutzende, ws2024));

        // 1. Fachsemester (WS 2024): komplett bestanden (30 LP)
        speichereBestanden(studierende, "B11", ws2024, "2.0", null);
        speichereBestanden(studierende, "B12", ws2024, "2.3", null);
        speichereBestanden(studierende, "B13", ws2024, "1.7", null);
        speichereBestanden(studierende, "B14", ws2024, "2.7", null);
        speichereBestanden(studierende, "B15", ws2024, "2.3", null);
        speichereBestanden(studierende, "B16", ws2024, "2.0", "EN_B2.1");

        // 2. Fachsemester (SS 2025): 5 bestanden, B22 im 2. Versuch nicht bestanden
        speichereBestanden(studierende, "B21", ss2025, "2.3", null);
        speichereNichtBestanden(studierende, "B22", ss2025, 2);
        speichereBestanden(studierende, "B23", ss2025, "1.7", null);
        speichereBestanden(studierende, "B24", ss2025, "2.0", null);
        speichereBestanden(studierende, "B25", ss2025, "2.3", null);
        speichereBestanden(studierende, "B26", ss2025, "1.7", "EN_B2.2");

        // 3. Fachsemester (WS 2025): 4 bestanden; B34 noch nicht abgeschlossen (dadurch B56 & B66 gesperrt)
        speichereBestanden(studierende, "B31", ws2025, "2.0", null);
        speichereBestanden(studierende, "B32", ws2025, "1.7", null);
        speichereBestanden(studierende, "B33", ws2025, "2.3", null);
        speichereBestanden(studierende, "B35", ws2025, "2.0", null);

        // 4. Fachsemester (SS 2026): 2 Module bestanden
        speichereBestanden(studierende, "B41", ss2026, "1.7", "WP1");
        speichereBestanden(studierende, "B42", ss2026, "2.0", null);

        // Laufendes Semester (WS 2026): B34 aktuell belegt
        speichereBelegt(studierende, "B34", ws2026);

        // Studienplan bis zum Abschluss:
        // WS 2026: 42 LP (> 30 LP -> Überlast-Warnung US-60) + B56 im selben Semester wie B34 (Verstoß US-40)
        planeModul(studierende, "B22", ws2026, null);
        planeModul(studierende, "B34", ws2026, null);
        planeModul(studierende, "B51", ws2026, null);
        planeModul(studierende, "B52", ws2026, null);
        planeModul(studierende, "B53", ws2026, null);
        planeModul(studierende, "B55", ws2026, null);
        planeModul(studierende, "B56", ws2026, null);

        // SS 2027: 30 LP
        planeModul(studierende, "B43", ss2027, null);
        planeModul(studierende, "B61", ss2027, null);
        planeModul(studierende, "B62", ss2027, null);

        // WS 2027: 17 LP; B63, B64, B65 bleiben bewusst offen und ungeplant (US-64 "fehlt")
        planeModul(studierende, "B54", ws2027, "WP7");
        planeModul(studierende, "B66", ws2027, null);

        return true;
    }

    private void speichereBestanden(
            Studierende studierende,
            String modulCode,
            Semester semester,
            String note,
            String wahlangebotCode) {
        Leistung leistung = new Leistung(studierende, ladeModul(modulCode), Status.BESTANDEN);
        leistung.setSemester(semester);
        leistung.setNote(new BigDecimal(note));
        leistung.setAnzahlVersuche(1);
        if (wahlangebotCode != null) {
            leistung.setWahlangebot(ladeWahlangebot(wahlangebotCode));
        }
        leistungRepository.save(leistung);
    }

    private void speichereNichtBestanden(
            Studierende studierende,
            String modulCode,
            Semester semester,
            int versuche) {
        Leistung leistung = new Leistung(studierende, ladeModul(modulCode), Status.NICHT_BESTANDEN);
        leistung.setSemester(semester);
        leistung.setNote(new BigDecimal("5.0"));
        leistung.setAnzahlVersuche(versuche);
        leistungRepository.save(leistung);
    }

    private void speichereBelegt(Studierende studierende, String modulCode, Semester semester) {
        Leistung leistung = new Leistung(studierende, ladeModul(modulCode), Status.BELEGT);
        leistung.setSemester(semester);
        leistung.setAnzahlVersuche(1);
        leistungRepository.save(leistung);
    }

    private void planeModul(
            Studierende studierende,
            String modulCode,
            Semester semester,
            String wahlangebotCode) {
        PlanEintrag eintrag = new PlanEintrag(studierende, ladeModul(modulCode), semester);
        if (wahlangebotCode != null) {
            eintrag.setWahlangebot(ladeWahlangebot(wahlangebotCode));
        }
        planEintragRepository.save(eintrag);
    }

    private Modul ladeModul(String code) {
        return modulRepository.findById(code)
                .orElseThrow(() -> new IllegalStateException("Modul nicht gefunden: " + code));
    }

    private Wahlangebot ladeWahlangebot(String code) {
        Optional<Wahlangebot> angebot = wahlangebotRepository.findById(code);
        return angebot.orElseThrow(() -> new IllegalStateException("Wahlangebot nicht gefunden: " + code));
    }
}
