package it.unibg.smartrescue.service.validazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.smartrescue.model.PosizioneRequisito;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Suite di test JUnit 5 sui casi limite per qualifiche, scadenze,
 * requisiti alternativi/obbligatori e vincolo delle 8 ore di riposo (WP8 - #51).
 */
class CasiLimiteValidazioneTest {

    private RegolaQualificheScadenzeStrategy strategy;
    private Qualifica qualificaTS;
    private Qualifica qualificaSA;
    private Qualifica qualificaTSSA;
    private Qualifica qualificaBLSD;

    @BeforeEach
    void setUp() {
        strategy = new RegolaQualificheScadenzeStrategy();

        qualificaTS = new Qualifica("Trasporto Sanitario", "Qualifica Sanitaria", null);
        qualificaTS.setCodice("TS");

        qualificaSA = new Qualifica("Soccorritore Ambulanza", "Qualifica Sanitaria", null);
        qualificaSA.setCodice("SA");

        qualificaTSSA = new Qualifica("Trasporto e Soccorso Ambulanza", "Qualifica Sanitaria", null);
        qualificaTSSA.setCodice("TSSA");

        qualificaBLSD = new Qualifica("BLSD", "Abilitazione Sanitaria", 24);
        qualificaBLSD.setCodice("BLSD");
    }

    @Test
    void testScadenzaQualificaCasiLimite() {
        LocalDate dataTurno = LocalDate.of(2026, 12, 10);
        Utente volontario = creaVolontario("test1@cri.it", true);

        // Caso limite 1: qualifica permanente (scadenza null) -> sempre valida
        UtenteQualifica permanente = new UtenteQualifica(volontario, qualificaTS, LocalDate.of(2020, 1, 1), null);
        assertTrue(strategy.isQualificaValidaAllaData(permanente, dataTurno));

        // Caso limite 2: scade esattamente il giorno dopo il turno -> valida
        UtenteQualifica validaDomani = new UtenteQualifica(volontario, qualificaBLSD,
                LocalDate.of(2024, 12, 11), dataTurno.plusDays(1));
        assertTrue(strategy.isQualificaValidaAllaData(validaDomani, dataTurno));

        // Caso limite 3: scade il giorno stesso del turno (isAfter = false) -> non valida
        UtenteQualifica scadeOggi = new UtenteQualifica(volontario, qualificaBLSD,
                LocalDate.of(2024, 12, 10), dataTurno);
        assertFalse(strategy.isQualificaValidaAllaData(scadeOggi, dataTurno));

        // Caso limite 4: scaduta il giorno prima -> non valida
        UtenteQualifica scadutaIeri = new UtenteQualifica(volontario, qualificaBLSD,
                LocalDate.of(2024, 12, 9), dataTurno.minusDays(1));
        assertFalse(strategy.isQualificaValidaAllaData(scadutaIeri, dataTurno));

        // Caso limite 5: input null -> false senza eccezioni
        assertFalse(strategy.isQualificaValidaAllaData(null, dataTurno));
        assertFalse(strategy.isQualificaValidaAllaData(permanente, null));
    }

    @Test
    void testPreavvisoInScadenzaSogliaEsatta() {
        Utente volontario = creaVolontario("test2@cri.it", true);
        LocalDate oggi = LocalDate.now();

        // Scade esattamente fra 30 giorni con soglia 30 -> in scadenza (true)
        UtenteQualifica limiteEsatto = new UtenteQualifica(volontario, qualificaBLSD,
                oggi.minusMonths(23), oggi.plusDays(30));
        assertTrue(limiteEsatto.isInScadenza(30));

        // Scade fra 31 giorni con soglia 30 -> non ancora in scadenza (false)
        UtenteQualifica oltreSoglia = new UtenteQualifica(volontario, qualificaBLSD,
                oggi.minusMonths(23), oggi.plusDays(31));
        assertFalse(oltreSoglia.isInScadenza(30));

        // Permanente -> mai in scadenza (false)
        UtenteQualifica permanente = new UtenteQualifica(volontario, qualificaTS, oggi.minusYears(1), null);
        assertFalse(permanente.isInScadenza(30));
    }

    @Test
    void testParametriNullEUtenteDisattivato() {
        LocalDate dataTurno = LocalDate.of(2026, 12, 15);
        Turno turno = new Turno(dataTurno, LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Vol 1", true, "Supporto");

        // Parametri null sulla Strategy -> false
        assertFalse(strategy.valida(null, turno, pos).isValido());
        assertFalse(strategy.valida(creaVolontario("a@cri.it", true), null, pos).isValido());
        assertFalse(strategy.valida(creaVolontario("b@cri.it", true), turno, null).isValido());

        // Utente disattivato (attivo = false) anche su posizione senza requisiti -> rifiutato
        Utente disattivato = creaVolontario("disattivato@cri.it", false);
        assertFalse(strategy.valida(disattivato, turno, pos).isValido());

        // Utente attivo su posizione senza requisiti -> accettato
        Utente attivo = creaVolontario("attivo@cri.it", true);
        assertTrue(strategy.valida(attivo, turno, pos).isValido());
    }

    @Test
    void testRequisitiObbligatoriEAlternativiOR() {
        LocalDate dataTurno = LocalDate.of(2026, 12, 20);
        Turno turno = new Turno(dataTurno, LocalTime.of(8, 0), LocalTime.of(13, 0), null);

        // Posizione richiede: TS (gruppo 0 obbligatorio) AND (SA OR TSSA nel gruppo 1)
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Soccorso 118");
        pos.setTurno(turno);

        PosizioneRequisito reqTS = new PosizioneRequisito(0);
        reqTS.setQualifica(qualificaTS);
        PosizioneRequisito reqSA = new PosizioneRequisito(1);
        reqSA.setQualifica(qualificaSA);
        PosizioneRequisito reqTSSA = new PosizioneRequisito(1);
        reqTSSA.setQualifica(qualificaTSSA);
        pos.setRequisiti(List.of(reqTS, reqSA, reqTSSA));

        // Caso A: ha solo TS (manca SA o TSSA del gruppo 1) -> false
        Utente soloTS = creaVolontario("solots@cri.it", true);
        soloTS.setQualifiche(List.of(new UtenteQualifica(soloTS, qualificaTS, LocalDate.of(2024, 1, 1), null)));
        assertFalse(strategy.valida(soloTS, turno, pos).isValido());

        // Caso B: ha solo SA (manca TS del gruppo 0) -> false
        Utente soloSA = creaVolontario("solosa@cri.it", true);
        soloSA.setQualifiche(List.of(new UtenteQualifica(soloSA, qualificaSA, LocalDate.of(2024, 1, 1), null)));
        assertFalse(strategy.valida(soloSA, turno, pos).isValido());

        // Caso C: ha TS + solo TSSA (soddisfa gruppo 0 e alternativa OR del gruppo 1) -> true
        Utente idoneo = creaVolontario("idoneo@cri.it", true);
        idoneo.setQualifiche(List.of(
                new UtenteQualifica(idoneo, qualificaTS, LocalDate.of(2024, 1, 1), null),
                new UtenteQualifica(idoneo, qualificaTSSA, LocalDate.of(2024, 1, 1), null)
        ));
        assertTrue(strategy.valida(idoneo, turno, pos).isValido());

        // Caso D: posizione già occupata non viene sovrascritta da un altro utente idoneo
        pos.assegnaVolontario(idoneo);
        Utente altroIdoneo = creaVolontario("altro@cri.it", true);
        altroIdoneo.setQualifiche(List.of(
                new UtenteQualifica(altroIdoneo, qualificaTS, LocalDate.of(2024, 1, 1), null),
                new UtenteQualifica(altroIdoneo, qualificaSA, LocalDate.of(2024, 1, 1), null)
        ));
        pos.assegnaVolontario(altroIdoneo);
        assertEquals("idoneo@cri.it", pos.getUtenteAssegnato().getEmail());
    }

    @Test
    void testRiposoMinimoOttoOreCasiLimiteETurnoNotturno() {
        Utente volontario = creaVolontario("riposo@cri.it", true);
        LocalDate giorno = LocalDate.of(2026, 12, 5);

        // Turno 1: 08:00 - 13:00
        Turno turnoDiurno = new Turno(giorno, LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        volontario.setTurni(List.of(turnoDiurno));

        // Sovrapposizione diretta alle 10:00 -> false
        assertFalse(volontario.rispettaRiposoMinimo(LocalDateTime.of(giorno, LocalTime.of(10, 0))));

        // 7 ore e 59 minuti dopo la fine (20:59) -> false (sotto le 8 ore)
        assertFalse(volontario.rispettaRiposoMinimo(LocalDateTime.of(giorno, LocalTime.of(20, 59))));

        // Esattamente 8 ore dopo la fine (21:00) -> true (caso limite esatto!)
        assertTrue(volontario.rispettaRiposoMinimo(LocalDateTime.of(giorno, LocalTime.of(21, 0))));

        // Turno notturno a cavallo della mezzanotte: 20:00 -> 02:00 del giorno successivo
        Turno turnoNotturno = new Turno(giorno, LocalTime.of(20, 0), LocalTime.of(2, 0), null);
        volontario.setTurni(List.of(turnoNotturno));

        LocalDate giornoDopo = giorno.plusDays(1);
        // Alle 09:59 (7h59m dopo le 02:00) -> false
        assertFalse(volontario.rispettaRiposoMinimo(LocalDateTime.of(giornoDopo, LocalTime.of(9, 59))));
        // Alle 10:00 esatte (8h00m dopo le 02:00) -> true
        assertTrue(volontario.rispettaRiposoMinimo(LocalDateTime.of(giornoDopo, LocalTime.of(10, 0))));
    }

    private Utente creaVolontario(String email, boolean attivo) {
        return new Utente("Mario", "Rossi", email, "hash_pwd", "3331234567", RuoloUtente.VOLONTARIO, attivo);
    }
}