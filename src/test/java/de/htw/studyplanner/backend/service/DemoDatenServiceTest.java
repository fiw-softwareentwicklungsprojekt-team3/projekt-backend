package de.htw.studyplanner.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.htw.studyplanner.backend.TestcontainersConfiguration;
import de.htw.studyplanner.backend.dto.PlanVerstoss;
import de.htw.studyplanner.backend.dto.PruefSchwere;
import de.htw.studyplanner.backend.model.Leistung;
import de.htw.studyplanner.backend.model.Nutzende;
import de.htw.studyplanner.backend.model.PlanEintrag;
import de.htw.studyplanner.backend.model.Rolle;
import de.htw.studyplanner.backend.model.Status;
import de.htw.studyplanner.backend.model.Studierende;
import de.htw.studyplanner.backend.repository.LeistungRepository;
import de.htw.studyplanner.backend.repository.NutzendeRepository;
import de.htw.studyplanner.backend.repository.PlanEintragRepository;
import de.htw.studyplanner.backend.repository.StudierendeRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
class DemoDatenServiceTest {

    @Autowired private DemoDatenService demoDatenService;
    @Autowired private NutzendeRepository nutzendeRepository;
    @Autowired private StudierendeRepository studierendeRepository;
    @Autowired private LeistungRepository leistungRepository;
    @Autowired private PlanEintragRepository planEintragRepository;
    @Autowired private PlanPruefer planPruefer;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void legtDreiDemoKontenIdempotentUndMitPassendenFaellenAn() {
        int ersterLauf = demoDatenService.legeDemoDatenAn();
        int zweiterLauf = demoDatenService.legeDemoDatenAn();

        assertThat(ersterLauf).isEqualTo(3);
        assertThat(zweiterLauf).isZero();

        // Professorin direkt ohne Einladungscode
        Nutzende prof = nutzendeRepository.findByEmail(DemoDatenService.PROF_EMAIL).orElseThrow();
        assertThat(prof.getRolle()).isEqualTo(Rolle.PROFESSOR_IN);
        assertThat(prof.isSynthetic()).isFalse();
        assertThat(passwordEncoder.matches(DemoDatenService.PROF_PASSWORT, prof.getPasswortHash())).isTrue();

        // Erstsemester ohne Leistungen und ohne Plan
        Nutzende erstiNutzende = nutzendeRepository.findByEmail(DemoDatenService.ERSTI_EMAIL).orElseThrow();
        assertThat(erstiNutzende.getRolle()).isEqualTo(Rolle.STUDIERENDE);
        assertThat(erstiNutzende.isSynthetic()).isFalse();
        assertThat(passwordEncoder.matches(DemoDatenService.ERSTI_PASSWORT, erstiNutzende.getPasswortHash())).isTrue();
        Studierende ersti = studierendeRepository.findById(erstiNutzende.getNutzendeId()).orElseThrow();
        assertThat(leistungRepository.findByStudierende(ersti)).isEmpty();
        assertThat(planEintragRepository.findByStudierende(ersti)).isEmpty();

        // Studierende mitten im Studium
        Nutzende studNutzende = nutzendeRepository.findByEmail(DemoDatenService.STUDIERENDE_EMAIL).orElseThrow();
        assertThat(studNutzende.getRolle()).isEqualTo(Rolle.STUDIERENDE);
        assertThat(studNutzende.isSynthetic()).isFalse();
        assertThat(passwordEncoder.matches(DemoDatenService.STUDIERENDE_PASSWORT, studNutzende.getPasswortHash())).isTrue();
        Studierende studierende = studierendeRepository.findById(studNutzende.getNutzendeId()).orElseThrow();

        List<Leistung> leistungen = leistungRepository.findByStudierende(studierende);
        assertThat(leistungen)
                .anySatisfy(l -> {
                    assertThat(l.getModul().getCode()).isEqualTo("B22");
                    assertThat(l.getStatus()).isEqualTo(Status.NICHT_BESTANDEN);
                    assertThat(l.getAnzahlVersuche()).isEqualTo(2);
                })
                .anySatisfy(l -> {
                    assertThat(l.getModul().getCode()).isEqualTo("B34");
                    assertThat(l.getStatus()).isEqualTo(Status.BELEGT);
                });

        List<PlanEintrag> plan = planEintragRepository.findByStudierende(studierende);
        int lpWs2026 = plan.stream()
                .filter(e -> e.getSemester().getJahr() == 2026
                        && "WS".equals(e.getSemester().getArt().name()))
                .mapToInt(e -> e.getModul().getLp())
                .sum();
        assertThat(lpWs2026).isGreaterThan(30);

        List<PlanVerstoss> verstoesse = planPruefer.pruefe(studierende, LocalDate.of(2026, 12, 9));
        assertThat(verstoesse)
                .anySatisfy(v -> {
                    assertThat(v.schwere()).isEqualTo(PruefSchwere.FEHLER);
                    assertThat(v.geprueftesModul()).isEqualTo("B56");
                });

        // Offene Module ohne Leistung und ohne Planeintrag (US-64 "fehlt")
        assertThat(leistungen).noneMatch(l -> List.of("B63", "B64", "B65").contains(l.getModul().getCode()));
        assertThat(plan).noneMatch(e -> List.of("B63", "B64", "B65").contains(e.getModul().getCode()));
    }
}
