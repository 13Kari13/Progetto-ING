package it.unibg.smartrescue.service;

import it.unibg.smartrescue.model.*;
import it.unibg.smartrescue.service.AssenzaService.EsitoAssenza;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MezzoAssenzaTest {

    // --- TEST SUB-ISSUE #87: Simulazione parametri Mezzo e Dotazione ---

    @Test
    void testSimulazioneParametriDotazioneSuRichiesta() {
        Dotazione ossigeno = new Dotazione("Bombola O2", "bar", 50.0, StatoDotazione.OK, 120.0);
        Mezzo ambulanza = new Mezzo("CRI01", "Ducato", TipoMezzo.AMBULANZA, StatoMezzo.DISPONIBILE, LocalDate.of(2027, 5, 1));
        ambulanza.setDotazioni(List.of(ossigeno));

        MezzoService mezzoService = new MezzoService();
        List<Dotazione> carenti = mezzoService.simulaEVerificaDotazioni(ambulanza);

        // Verifica che la simulazione aggiorni lo stato in modo coerente al valore generato
        if (ossigeno.getValoreAttuale() > ossigeno.getSogliaMinima()) {
            assertEquals(StatoDotazione.OK, ossigeno.getStato());
            assertTrue(carenti.isEmpty());
        } else {
            assertNotEquals(StatoDotazione.OK, ossigeno.getStato());
            assertEquals(1, carenti.size());
        }

        // Test deterministico di dotazione sotto soglia (CARENTE)
        ossigeno.aggiornaValoreEStato(30.0);
        assertEquals(StatoDotazione.CARENTE, ossigeno.getStato());
        assertFalse(ossigeno.isConforme());
        assertFalse(ambulanza.verificaDotazioni());
    }

    // --- TEST SUB-ISSUE #89: Segnalazione Assenza e Annullamento Ravvicinato (<48h) ---

    @Test
    void testSegnalazioneAssenzaNormaleERavvicinata() {
        Utente vol = new Utente("Mario", "Rossi", "mario@cri.it", "hash", "333", RuoloUtente.VOLONTARIO, true);
        vol.setIdUtente(1);

        Turno turno = new Turno(LocalDate.of(2026, 12, 25), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        pos.setUtenteAssegnato(vol);
        turno.setPosizioni(List.of(pos));
        turno.setStato(StatoTurno.CONFERMATO);

        AssenzaService service = new AssenzaService(); // soglia default 48 ore

        // Caso A: Annullamento ravvicinato (mancano 24 ore al turno <= 48h)
        LocalDateTime adessoRavvicinato = LocalDateTime.of(2026, 12, 24, 8, 0);
        EsitoAssenza esito = service.segnalaAssenza(vol, turno, pos, adessoRavvicinato);

        assertTrue(esito.isAnnullamentoRiuscito());
        assertTrue(esito.isAnnullamentoRavvicinato(), "Entro 48 ore deve segnalare annullamento ravvicinato (FUN.14)");
        assertTrue(pos.isLibera(), "La posizione deve essere stata liberata");
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato(), "Un turno confermato che perde un membro deve tornare INCOMPLETO");
    }

    @Test
    void testSegnalazioneAssenzaBloccataSeTurnoIniziato() {
        Utente vol = new Utente("Mario", "Rossi", "mario@cri.it", "hash", "333", RuoloUtente.VOLONTARIO, true);
        Turno turno = new Turno(LocalDate.of(2026, 12, 25), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        turno.setStato(StatoTurno.OPERATIVO);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        pos.setUtenteAssegnato(vol);

        AssenzaService service = new AssenzaService();
        EsitoAssenza esito = service.segnalaAssenza(vol, turno, pos, LocalDateTime.of(2026, 12, 25, 9, 0));

        assertFalse(esito.isAnnullamentoRiuscito());
        assertFalse(pos.isLibera());
    }
    
    @Test
    void testSegnalazioneAssenzaConLargoAnticipo_NonRavvicinata() {
        Utente vol = new Utente("Mario", "Rossi", "mario@cri.it", "hash", "333", RuoloUtente.VOLONTARIO, true);
        vol.setIdUtente(1);

        Turno turno = new Turno(LocalDate.of(2026, 12, 25), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        pos.setUtenteAssegnato(vol);
        turno.setPosizioni(List.of(pos));

        AssenzaService service = new AssenzaService(); // soglia default 48h

        // Segnala 72 ore prima (3 giorni prima > 48h) -> NON è ravvicinato!
        LocalDateTime adessoConAnticipo = LocalDateTime.of(2026, 12, 22, 8, 0);
        EsitoAssenza esito = service.segnalaAssenza(vol, turno, pos, adessoConAnticipo);

        assertTrue(esito.isAnnullamentoRiuscito());
        assertFalse(esito.isAnnullamentoRavvicinato(), "Con 72 ore di anticipo non deve attivare l'annullamento ravvicinato");
        assertTrue(pos.isLibera());
    }
    
    @Test
    void testPersistenzaMezzoEDotazioniSuSQLite() throws Exception {
        java.sql.Connection conn = it.unibg.smartrescue.database.DatabaseManager.getConnection();
        try (java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM mezzo WHERE targa = 'TEST_CRI_01'")) {
            ps.executeUpdate();
        }

        it.unibg.smartrescue.dao.MezzoDAO mezzoDAO = new it.unibg.smartrescue.dao.MezzoDAOImpl();
        Dotazione ossigeno = new Dotazione("Ossigeno", "bar", 50.0, StatoDotazione.OK, 110.0);
        Mezzo ambulanza = new Mezzo("TEST_CRI_01", "SIGLA_TEST_01", TipoMezzo.AMBULANZA, StatoMezzo.DISPONIBILE, LocalDate.of(2027, 6, 1));
        ambulanza.setDotazioni(List.of(ossigeno));

        mezzoDAO.salva(ambulanza);
        assertTrue(ambulanza.getIdMezzo() > 0);

        Mezzo dalDb = mezzoDAO.trovaPerId(ambulanza.getIdMezzo());
        assertNotNull(dalDb);
        assertEquals("TEST_CRI_01", dalDb.getTarga());
        assertEquals(1, dalDb.getDotazioni().size());

        MezzoService mezzoService = new MezzoService(mezzoDAO);
        mezzoService.impostaStatoMezzo(dalDb, StatoMezzo.IN_MANUTENZIONE);
        assertEquals(StatoMezzo.IN_MANUTENZIONE, mezzoDAO.trovaPerId(ambulanza.getIdMezzo()).getStato());

        // Pulizia finale
        try (java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM mezzo WHERE targa = 'TEST_CRI_01'")) {
            ps.executeUpdate();
        }
    }
}