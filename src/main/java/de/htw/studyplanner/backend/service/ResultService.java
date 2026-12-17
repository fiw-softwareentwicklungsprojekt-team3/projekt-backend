package de.htw.studyplanner.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.htw.studyplanner.backend.dto.ApiFieldError;
import de.htw.studyplanner.backend.dto.ResultImportAction;
import de.htw.studyplanner.backend.dto.ResultImportItemRequest;
import de.htw.studyplanner.backend.dto.ResultImportItemResponse;
import de.htw.studyplanner.backend.dto.ResultImportRequest;
import de.htw.studyplanner.backend.dto.ResultImportResponse;
import de.htw.studyplanner.backend.dto.ResultRequest;
import de.htw.studyplanner.backend.dto.ResultResponse;
import de.htw.studyplanner.backend.exception.FieldValidationException;
import de.htw.studyplanner.backend.exception.NotFoundException;
import de.htw.studyplanner.backend.exception.UnauthorizedException;
import de.htw.studyplanner.backend.model.Leistung;
import de.htw.studyplanner.backend.model.Modul;
import de.htw.studyplanner.backend.model.Semester;
import de.htw.studyplanner.backend.model.Status;
import de.htw.studyplanner.backend.model.Studierende;
import de.htw.studyplanner.backend.model.Wahlangebot;
import de.htw.studyplanner.backend.repository.LeistungRepository;
import de.htw.studyplanner.backend.repository.ModulRepository;
import de.htw.studyplanner.backend.repository.StudierendeRepository;
import de.htw.studyplanner.backend.repository.WahlangebotRepository;
import de.htw.studyplanner.backend.security.AktuellePerson;

/**
 * Leistungen der angemeldeten Person lesen, eintragen, ändern, importieren und löschen.
 *
 * <p>Die Person kommt immer aus dem Token ({@link AktuellePerson#id()}). Der
 * {@code moduleCode} im Pfad bzw. im Import-Eintrag bezeichnet nur das Modul, fremde
 * Leistungen sind darüber nicht erreichbar.
 *
 * <p>Pro Person und Modul gibt es genau eine Zeile in {@code leistung} (UNIQUE). Ein
 * neues Ergebnis, z. B. bei einer Wiederholung, ändert diese Zeile.
 *
 * <p>Alle Regeln werden hier geprüft, bevor gespeichert wird. Die Datenbank hat für
 * einige davon zusätzlich CHECKs, die würden aber nur einen 500 statt 400 liefern.
 */
@Service
public class ResultService {

    private static final Logger log = LoggerFactory.getLogger(ResultService.class);

    /** Erlaubte Noten nach RStPO §17 Abs. 1. */
    private static final List<BigDecimal> ERLAUBTE_NOTEN = List.of(
            new BigDecimal("1.0"), new BigDecimal("1.3"), new BigDecimal("1.7"),
            new BigDecimal("2.0"), new BigDecimal("2.3"), new BigDecimal("2.7"),
            new BigDecimal("3.0"), new BigDecimal("3.3"), new BigDecimal("3.7"),
            new BigDecimal("4.0"), new BigDecimal("5.0"));

    private static final BigDecimal BESTANDEN_MAX = new BigDecimal("4.0");
    private static final BigDecimal NICHT_BESTANDEN_NOTE = new BigDecimal("5.0");

    private static final int MIN_VERSUCH = 1;
    private static final int MAX_VERSUCH = 4;
    private static final int MAX_KURS_CODE_LAENGE = 30;
    private static final int MAX_KURS_TITEL_LAENGE = 150;

    /** AWE-Module ohne Angebotsliste: Veranstaltung wird frei eingetragen (E10). */
    private static final Set<String> AWE_MODULE_MIT_KURS = Set.of("B63", "B64");

    private final LeistungRepository leistungRepository;
    private final StudierendeRepository studierendeRepository;
    private final ModulRepository modulRepository;
    private final WahlangebotRepository wahlangebotRepository;
    private final SemesterService semesterService;
    private final OfferService offerService;

    /**
     * Erstellt den Service.
     *
     * @param leistungRepository    Zugriff auf die Tabelle leistung
     * @param studierendeRepository Zugriff auf die Tabelle studierende (Startsemester)
     * @param modulRepository       Zugriff auf den Modulkatalog
     * @param wahlangebotRepository Zugriff auf die Wahlangebote
     * @param semesterService       liest Semester-Strings und legt Semester bei Bedarf an
     * @param offerService          weiß, welche Wahlangebote zu welchem Modul passen
     */
    public ResultService(LeistungRepository leistungRepository,
                         StudierendeRepository studierendeRepository,
                         ModulRepository modulRepository,
                         WahlangebotRepository wahlangebotRepository,
                         SemesterService semesterService,
                         OfferService offerService) {
        this.leistungRepository = leistungRepository;
        this.studierendeRepository = studierendeRepository;
        this.modulRepository = modulRepository;
        this.wahlangebotRepository = wahlangebotRepository;
        this.semesterService = semesterService;
        this.offerService = offerService;
    }

    /**
     * Liefert alle Leistungen der angemeldeten Person, sortiert nach Modulcode.
     *
     * @return die Leistungen, leer wenn es noch keine gibt
     */
    @Transactional(readOnly = true)
    public List<ResultResponse> eigeneLeistungen() {
        Studierende studierende = aktuelleStudierende();
        return leistungRepository.findByStudierende(studierende).stream()
                .sorted(Comparator.comparing(l -> l.getModul().getCode()))
                .map(this::zuAntwort)
                .toList();
    }

    /**
     * Legt die Leistung für ein Modul an oder ändert die bestehende.
     *
     * @param moduleCode Modulcode aus dem Pfad
     * @param request    das neue Ergebnis
     * @return die gespeicherte Leistung
     * @throws NotFoundException        wenn es das Modul nicht gibt
     * @throws FieldValidationException wenn eine Regel verletzt ist (400)
     */
    @Transactional
    public ResultResponse speichern(String moduleCode, ResultRequest request) {
        Studierende studierende = aktuelleStudierende();
        Modul modul = modulOderFehler(moduleCode);
        Optional<Leistung> bestehend = leistungRepository.findByStudierendeAndModul(studierende, modul);

        GepruefteLeistung geprueft = pruefe(studierende, modul, request, bestehend.orElse(null));
        Leistung gespeichert = schreibeLeistung(studierende, modul, bestehend.orElse(null), geprueft);

        return zuAntwort(gespeichert);
    }

    /**
     * Prüft viele Leistungen auf einmal und speichert sie bei {@code dryRun = false}
     * atomar in einer Transaktion (US-85).
     *
     * @param request Liste der Einträge und {@code dryRun}-Flag
     * @return Ergebnis je Eintrag; {@code saved = true} nur, wenn gespeichert wurde
     * @throws FieldValidationException wenn derselbe Modulcode mehrfach vorkommt (400)
     */
    @Transactional
    public ResultImportResponse importieren(ResultImportRequest request) {
        Studierende studierende = aktuelleStudierende();
        log.info("Leistungs-Import (dryRun={}) für nutzendeId={}: {} Einträge",
                request.dryRun(), studierende.getNutzendeId(), request.items().size());

        List<ResultImportItemRequest> items = request.items();
        pruefeDoppelteModule(items);

        Map<String, Leistung> bestehendNachModul = new HashMap<>();
        for (Leistung l : leistungRepository.findByStudierende(studierende)) {
            bestehendNachModul.put(l.getModul().getCode(), l);
        }

        List<GepruefterImportEintrag> gepruefte = new ArrayList<>(items.size());
        boolean hatFehler = false;

        for (int i = 0; i < items.size(); i++) {
            GepruefterImportEintrag eintrag = pruefeImportEintrag(i, items.get(i), studierende, bestehendNachModul);
            if (eintrag.antwort().action() == ResultImportAction.ERROR) {
                hatFehler = true;
            }
            gepruefte.add(eintrag);
        }

        if (request.dryRun() || hatFehler) {
            return new ResultImportResponse(
                    false,
                    gepruefte.stream().map(GepruefterImportEintrag::antwort).toList());
        }

        for (GepruefterImportEintrag eintrag : gepruefte) {
            ResultImportAction action = eintrag.antwort().action();
            if (action == ResultImportAction.CREATE || action == ResultImportAction.UPDATE) {
                schreibeLeistung(studierende, eintrag.modul(), eintrag.bestehend(), eintrag.geprueft());
            }
        }

        return new ResultImportResponse(
                true,
                gepruefte.stream().map(GepruefterImportEintrag::antwort).toList());
    }

    /**
     * Löscht die Leistung für ein Modul. Gibt es keine, passiert nichts.
     *
     * @param moduleCode Modulcode aus dem Pfad
     * @throws NotFoundException wenn es das Modul nicht gibt
     */
    @Transactional
    public void loeschen(String moduleCode) {
        Studierende studierende = aktuelleStudierende();
        Modul modul = modulOderFehler(moduleCode);
        leistungRepository.findByStudierendeAndModul(studierende, modul)
                .ifPresent(leistungRepository::delete);
    }

    // ---------------------------------------------------------------- Regeln

    /**
     * Prüft alle fachlichen Regeln für eine Leistung gemeinsam für {@code PUT} und
     * {@code POST /import} (US-85).
     *
     * @param studierende die angemeldete Person
     * @param modul       das geprüfte Modul
     * @param request     die Eingabedaten
     * @param bestehend   vorhandene Leistung oder {@code null}
     * @return die geprüften, normierten Werte
     * @throws FieldValidationException bei einer Regelverletzung
     */
    private GepruefteLeistung pruefe(
            Studierende studierende,
            Modul modul,
            ResultRequest request,
            Leistung bestehend) {
        if (request.status() == null) {
            throw new FieldValidationException("status", "status darf nicht leer sein");
        }
        if (request.courseCode() != null && request.courseCode().length() > MAX_KURS_CODE_LAENGE) {
            throw new FieldValidationException("courseCode",
                    "courseCode darf höchstens " + MAX_KURS_CODE_LAENGE + " Zeichen haben");
        }
        if (request.courseTitle() != null && request.courseTitle().length() > MAX_KURS_TITEL_LAENGE) {
            throw new FieldValidationException("courseTitle",
                    "courseTitle darf höchstens " + MAX_KURS_TITEL_LAENGE + " Zeichen haben");
        }

        BigDecimal note = pruefeNote(modul, request.status(), request.grade());
        int versuche = pruefeVersuch(request.status(), request.attempt(), bestehend);
        Semester semester = pruefeSemester(studierende, request.semester());
        Wahlangebot wahlangebot = pruefeWahlangebot(modul, request.offerCode());
        String kursCode = pruefeKurs(modul, request.courseCode(), request.courseTitle());
        String kursTitel = leer(request.courseTitle()) ? null : request.courseTitle().trim();

        return new GepruefteLeistung(
                request.status(), note, versuche, semester, wahlangebot, kursCode, kursTitel);
    }

    private void pruefeDoppelteModule(List<ResultImportItemRequest> items) {
        Map<String, Integer> ersterIndex = new HashMap<>();
        for (int i = 0; i < items.size(); i++) {
            String rawCode = items.get(i).moduleCode();
            if (leer(rawCode)) {
                continue;
            }
            String code = rawCode.trim();
            Integer vorher = ersterIndex.putIfAbsent(code, i);
            if (vorher != null) {
                throw new FieldValidationException(
                        "items[" + i + "].moduleCode",
                        "Modulcode " + code + " kommt mehrfach vor (Index " + vorher + " und " + i + ").");
            }
        }
    }

    private GepruefterImportEintrag pruefeImportEintrag(
            int index,
            ResultImportItemRequest item,
            Studierende studierende,
            Map<String, Leistung> bestehendNachModul) {
        String code = item.moduleCode() == null ? "" : item.moduleCode().trim();
        if (code.isEmpty()) {
            return fehlerEintrag(index, code, null, "moduleCode", "moduleCode darf nicht leer sein.");
        }

        Optional<Modul> modulOpt = modulRepository.findById(code);
        if (modulOpt.isEmpty()) {
            return fehlerEintrag(index, code, null, "moduleCode", "Das Modul " + code + " gibt es nicht.");
        }

        Modul modul = modulOpt.get();
        Leistung bestehend = bestehendNachModul.get(code);
        ResultResponse current = bestehend == null ? null : zuAntwort(bestehend);

        try {
            GepruefteLeistung geprueft = pruefe(studierende, modul, item.toResultRequest(), bestehend);
            ResultImportAction action;
            if (bestehend == null) {
                action = ResultImportAction.CREATE;
            } else if (istUnveraendert(bestehend, geprueft)) {
                action = ResultImportAction.UNCHANGED;
            } else {
                action = ResultImportAction.UPDATE;
            }
            return new GepruefterImportEintrag(
                    modul, bestehend, geprueft,
                    new ResultImportItemResponse(index, code, action, current, List.of()));
        } catch (FieldValidationException ex) {
            return fehlerEintrag(index, code, current, ex.getField(), ex.getMessage());
        } catch (InvalidSemesterFormatException ex) {
            return fehlerEintrag(index, code, current, ex.getFeld(), ex.getMessage());
        }
    }

    private GepruefterImportEintrag fehlerEintrag(
            int index, String moduleCode, ResultResponse current, String field, String message) {
        return new GepruefterImportEintrag(
                null, null, null,
                new ResultImportItemResponse(
                        index,
                        moduleCode,
                        ResultImportAction.ERROR,
                        current,
                        List.of(new ApiFieldError(field, message))));
    }

    private boolean istUnveraendert(Leistung bestehend, GepruefteLeistung geprueft) {
        String bestehendSemester = bestehend.getSemester() == null ? null : bestehend.getSemester().label();
        String neuSemester = geprueft.semester() == null ? null : geprueft.semester().label();
        String bestehendAngebot = bestehend.getWahlangebot() == null ? null : bestehend.getWahlangebot().getCode();
        String neuAngebot = geprueft.wahlangebot() == null ? null : geprueft.wahlangebot().getCode();

        return bestehend.getStatus() == geprueft.status()
                && Objects.equals(bestehendSemester, neuSemester)
                && notenGleich(bestehend.getNote(), geprueft.note())
                && bestehend.getAnzahlVersuche() == geprueft.versuche()
                && Objects.equals(bestehendAngebot, neuAngebot)
                && Objects.equals(bestehend.getKursCode(), geprueft.kursCode())
                && Objects.equals(bestehend.getKursTitel(), geprueft.kursTitel());
    }

    private boolean notenGleich(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.compareTo(b) == 0;
    }

    private Leistung schreibeLeistung(
            Studierende studierende,
            Modul modul,
            Leistung bestehend,
            GepruefteLeistung geprueft) {
        Semester semester = geprueft.semester() == null
                ? null
                : semesterService.findenOderNeuAnlegen(
                        geprueft.semester().getJahr(),
                        geprueft.semester().getArt());

        Leistung leistung = bestehend != null
                ? bestehend
                : new Leistung(studierende, modul, geprueft.status());

        leistung.setStatus(geprueft.status());
        leistung.setNote(geprueft.note());
        leistung.setSemester(semester);
        leistung.setWahlangebot(geprueft.wahlangebot());
        leistung.setKursCode(geprueft.kursCode());
        leistung.setKursTitel(geprueft.kursTitel());
        leistung.setAnzahlVersuche(geprueft.versuche());

        return leistungRepository.save(leistung);
    }

    /**
     * Prüft die Note gegen Status und Modul und gibt sie mit einer Nachkommastelle zurück.
     *
     * <p>Vergleiche immer mit {@code compareTo}: Das Frontend schickt 4,0 als {@code 4}
     * und 5,0 als {@code 5}, und {@code new BigDecimal("5").equals(new BigDecimal("5.0"))}
     * ist {@code false}.
     */
    private BigDecimal pruefeNote(Modul modul, Status status, BigDecimal note) {
        if (status == Status.BELEGT) {
            if (note != null) {
                throw new FieldValidationException("grade", "Bei BELEGT gibt es keine Note.");
            }
            return null;
        }
        if (!modul.isBenotet()) {
            if (note != null) {
                throw new FieldValidationException("grade",
                        "Modul " + modul.getCode() + " ist unbenotet und hat keine Note.");
            }
            return null;
        }
        if (note == null) {
            throw new FieldValidationException("grade", "Bei " + status + " ist eine Note Pflicht.");
        }
        if (ERLAUBTE_NOTEN.stream().noneMatch(erlaubt -> erlaubt.compareTo(note) == 0)) {
            throw new FieldValidationException("grade",
                    "Erlaubt sind nur die Noten 1,0 bis 4,0 und 5,0.");
        }
        if (status == Status.BESTANDEN && note.compareTo(BESTANDEN_MAX) > 0) {
            throw new FieldValidationException("grade", "Bei BESTANDEN ist die Note höchstens 4,0.");
        }
        if (status == Status.NICHT_BESTANDEN && note.compareTo(NICHT_BESTANDEN_NOTE) != 0) {
            throw new FieldValidationException("grade", "Bei NICHT_BESTANDEN ist die Note 5,0.");
        }
        // Einheitlich mit einer Nachkommastelle speichern (4 → 4.0).
        return note.setScale(1, RoundingMode.UNNECESSARY);
    }

    /**
     * Prüft {@code attempt} und bestimmt die zu speichernde Versuchszahl (1–4).
     *
     * <p>Bei {@link Status#NICHT_BESTANDEN} ist {@code attempt} Pflicht. Bei
     * {@link Status#BESTANDEN} und {@link Status#BELEGT} ist es optional: fehlt es,
     * gilt bei einer neuen Leistung {@code 1}, bei einer bestehenden der gespeicherte
     * Wert. Angegebene Werte müssen zwischen 1 und 4 liegen und dürfen nicht kleiner
     * sein als der bereits gespeicherte Wert.
     */
    private int pruefeVersuch(Status status, Integer versuch, Leistung bestehend) {
        if (versuch == null) {
            if (status == Status.NICHT_BESTANDEN) {
                throw new FieldValidationException("attempt",
                        "Bei NICHT_BESTANDEN ist anzugeben, im wievielten Versuch.");
            }
            return bestehend != null ? bestehend.getAnzahlVersuche() : MIN_VERSUCH;
        }
        if (versuch < MIN_VERSUCH || versuch > MAX_VERSUCH) {
            throw new FieldValidationException("attempt",
                    "Es gibt höchstens " + MAX_VERSUCH + " Versuche (1–" + MAX_VERSUCH + ").");
        }
        if (bestehend != null && versuch < bestehend.getAnzahlVersuche()) {
            throw new FieldValidationException("attempt",
                    "Die Versuchszahl darf nicht kleiner sein als die bisher gespeicherte ("
                            + bestehend.getAnzahlVersuche() + ").");
        }
        return versuch;
    }

    /**
     * Semester darf leer sein (anerkannte Leistung). Sonst muss es gültig sein und darf
     * nicht vor dem Startsemester liegen (E31).
     */
    private Semester pruefeSemester(Studierende studierende, String text) {
        if (leer(text)) {
            return null;
        }
        Semester gelesen = semesterService.parse(text.trim(), "semester");
        Semester start = studierende.getStartsemester();
        if (semesterService.istFrueher(gelesen, start)) {
            throw new FieldValidationException("semester",
                    "Das Semester darf nicht vor deinem Startsemester (" + start.label() + ") liegen.");
        }
        return gelesen;
    }

    /**
     * B16/B26/B41/B54 brauchen ein passendes Angebot, alle anderen Module keins.
     * Welche Angebote passen, entscheidet der {@link OfferService}, damit der
     * Modulkatalog genau die Angebote anzeigt, die hier akzeptiert werden.
     */
    private Wahlangebot pruefeWahlangebot(Modul modul, String offerCode) {
        if (!offerService.hatFesteAuswahl(modul)) {
            if (!leer(offerCode)) {
                throw new FieldValidationException("offerCode",
                        "Für Modul " + modul.getCode() + " gibt es keine Wahlangebote.");
            }
            return null;
        }
        if (leer(offerCode)) {
            throw new FieldValidationException("offerCode",
                    "Für Modul " + modul.getCode() + " ist ein Wahlangebot Pflicht.");
        }
        Wahlangebot wahlangebot = wahlangebotRepository.findById(offerCode.trim())
                .orElseThrow(() -> new FieldValidationException("offerCode",
                        "Das Wahlangebot " + offerCode + " gibt es nicht."));
        if (!offerService.passtZumModul(modul, wahlangebot)) {
            throw new FieldValidationException("offerCode",
                    "Das Wahlangebot " + wahlangebot.getCode() + " passt nicht zu Modul " + modul.getCode() + ".");
        }
        return wahlangebot;
    }

    /** B63/B64 brauchen eine Veranstaltungsnummer, alle anderen Module keine. */
    private String pruefeKurs(Modul modul, String courseCode, String courseTitle) {
        if (!AWE_MODULE_MIT_KURS.contains(modul.getCode())) {
            if (!leer(courseCode) || !leer(courseTitle)) {
                throw new FieldValidationException(leer(courseCode) ? "courseTitle" : "courseCode",
                        "Für Modul " + modul.getCode() + " wird keine Veranstaltung eingetragen.");
            }
            return null;
        }
        if (leer(courseCode)) {
            throw new FieldValidationException("courseCode",
                    "Für Modul " + modul.getCode() + " ist die Veranstaltungsnummer Pflicht.");
        }
        return courseCode.trim();
    }

    // ---------------------------------------------------------------- Hilfen

    private Studierende aktuelleStudierende() {
        return studierendeRepository.findById(AktuellePerson.id())
                .orElseThrow(() -> new UnauthorizedException(
                        "Dein Konto existiert nicht mehr. Bitte melde dich erneut an."));
    }

    private Modul modulOderFehler(String moduleCode) {
        return modulRepository.findById(moduleCode)
                .orElseThrow(() -> new NotFoundException("Das Modul " + moduleCode + " gibt es nicht."));
    }

    private ResultResponse zuAntwort(Leistung leistung) {
        return new ResultResponse(
                leistung.getModul().getCode(),
                leistung.getStatus(),
                leistung.getSemester() == null ? null : leistung.getSemester().label(),
                leistung.getNote(),
                leistung.getAnzahlVersuche(),
                leistung.getWahlangebot() == null ? null : leistung.getWahlangebot().getCode(),
                leistung.getKursCode(),
                leistung.getKursTitel());
    }

    private static boolean leer(String text) {
        return text == null || text.isBlank();
    }

    private record GepruefteLeistung(
            Status status,
            BigDecimal note,
            int versuche,
            Semester semester,
            Wahlangebot wahlangebot,
            String kursCode,
            String kursTitel) {
    }

    private record GepruefterImportEintrag(
            Modul modul,
            Leistung bestehend,
            GepruefteLeistung geprueft,
            ResultImportItemResponse antwort) {
    }
}
