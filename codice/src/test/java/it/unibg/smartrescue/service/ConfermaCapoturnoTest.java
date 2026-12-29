package it.unibg.smartrescue.service;

import it.unibg.smartrescue.model.*;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfermaCapoturnoTest {

    @Test
    void testConfermaBloccataSeNonCapoturno() {
        TurnoService service = new TurnoService(null);
        Utente vol = new Utente("Anna", "Rossi", "a@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        Turno turno = creaTurnoCompleto();

        EsitoValidazione esito = service.confermaTurno(vol, turno);
        assertFalse(esito.isValido());
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());
    }

    @Test
    void testConfermaBloccataSeEquipaggioIncompleto() {
        TurnoService service = new TurnoService(null);
        Utente capo = new Utente("Paolo", "Gentile", "p@cri.it", "h", "333", RuoloUtente.CAPOTURNO, true);
        Turno turno = new Turno(LocalDate.of(2026, 12, 28), LocalTime.of(8, 0), LocalTime.of(14, 0), null);
        PosizioneTurno vuota = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        turno.setPosizioni(List.of(vuota)); // Posizione scoperta!

        EsitoValidazione esito = service.confermaTurno(capo, turno);
        assertFalse(esito.isValido());
        assertTrue(esito.getMessaggio().contains("equipaggio incompleto"));
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());
    }

    @Test
    void testConfermaRiuscitaDaCapoturnoConEquipaggioConforme() {
        TurnoService service = new TurnoService(null);
        Utente capo = new Utente("Paolo", "Gentile", "p@cri.it", "h", "333", RuoloUtente.CAPOTURNO, true);
        Turno turno = creaTurnoCompleto();

        EsitoValidazione esito = service.confermaTurno(capo, turno);
        assertTrue(esito.isValido());
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());
    }

    private Turno creaTurnoCompleto() {
        Turno turno = new Turno(LocalDate.of(2026, 12, 28), LocalTime.of(8, 0), LocalTime.of(14, 0), null);
        Utente vol = new Utente("Giulia", "Ferri", "g@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        PosizioneTurno p = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        p.setUtenteAssegnato(vol);
        turno.setPosizioni(List.of(p));
        return turno;
    }
}