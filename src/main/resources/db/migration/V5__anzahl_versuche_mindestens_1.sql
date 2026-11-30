-- V5: leistung.anzahl_versuche vereinheitlichen (immer 1..4 inkl. aktuellem Versuch)
--
-- Bisher hatte anzahl_versuche den Default 0 (CHECK 0..4), wodurch über die API
-- angelegte BELEGT-/BESTANDEN-Leistungen echter Studierender 0 statt 1 erhielten, während der
-- StudierendenGenerator bei synthetischen Daten immer 1..4 schrieb.

UPDATE leistung
   SET anzahl_versuche = 1
 WHERE anzahl_versuche = 0;

ALTER TABLE leistung
    DROP CONSTRAINT leistung_anzahl_versuche_check,
    ALTER COLUMN anzahl_versuche SET DEFAULT 1,
    ADD CONSTRAINT chk_leistung_anzahl_versuche
        CHECK (anzahl_versuche BETWEEN 1 AND 4);
