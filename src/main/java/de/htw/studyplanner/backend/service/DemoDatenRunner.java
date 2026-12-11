package de.htw.studyplanner.backend.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Legt beim Start die festen Demo-Konten an, aber nur im Profil "demo":
 *
 * <pre>./mvnw spring-boot:run -Dspring-boot.run.profiles=demo</pre>
 *
 * <p>Ohne dieses Profil passiert nichts, damit auf Produktivsystemen keine
 * Demo-Zugänge angelegt werden.
 */
@Component
@Profile("demo")
public class DemoDatenRunner implements CommandLineRunner {

    private final DemoDatenService demoDatenService;

    /**
     * Erstellt den Runner.
     *
     * @param demoDatenService Service zum Anlegen der Demo-Konten
     */
    public DemoDatenRunner(DemoDatenService demoDatenService) {
        this.demoDatenService = demoDatenService;
    }

    @Override
    public void run(String... args) {
        int angelegt = demoDatenService.legeDemoDatenAn();
        System.out.printf("--- Demo-Daten: %d Konto/Konten neu angelegt ---%n", angelegt);
    }
}
