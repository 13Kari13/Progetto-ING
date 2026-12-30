package it.unibg.smartrescue.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unibg.smartrescue.dao.TurnoDAO;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;

class TurnoServiceTest {

    private InMemoryTurnoDAO turnoDAO;
    private TurnoService turnoService;

    @BeforeEach
    void setUp() {
        turnoDAO = new InMemoryTurnoDAO();
        turnoService = new TurnoService(turnoDAO);
    }

    @Test
    void testIscrizioneAccettata_QualificheValideERiposoRispettato() {
        Utente volontario = creaVolontarioIdoneo(1);
        Turno turno = creaTurnoBase(10, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), LocalTime.of(14, 0));
        PosizioneTurno posizione = creaPosizioneLibera(turno, true);

        // Turno precedente terminato 10 ore prima (> 8 ore di riposo)
        Turno turnoPrecedente = creaTurnoBase(9, LocalDate.of(2026, 12, 14), LocalTime.of(16, 0), LocalTime.of(22, 0));
        turnoDAO.aggiungiTurnoPerVolontario(volontario.getIdUtente(), turnoPrecedente);

        EsitoValidazione esito = turnoService.iscriviVolontario(volontario, turno, posizione);

        assertTrue(esito.isValido(), "L'iscrizione dovrebbe essere accettata.");
        assertEquals(volontario, posizione.getUtenteAssegnato(), "Il volontario deve risultare assegnato alla posizione.");
        assertTrue(turnoDAO.aggiornamentiEseguiti > 0, "Il turno deve essere salvato tramite DAO.");
    }

    @Test
    void testIscrizioneBloccata_QualificheNonValideOScadute() {
        Utente volontarioNonQualificato = creaVolontarioIdoneo(2);
        Turno turno = creaTurnoBase(11, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), LocalTime.of(14, 0));
        PosizioneTurno posizione = creaPosizioneLibera(turno, false);

        EsitoValidazione esito = turnoService.iscriviVolontario(volontarioNonQualificato, turno, posizione);

        assertFalse(esito.isValido(), "L'iscrizione deve essere bloccata se mancano le qualifiche.");
        assertNull(posizione.getUtenteAssegnato(), "La posizione deve restare vuota.");
        assertEquals(0, turnoDAO.aggiornamentiEseguiti, "Nessun salvataggio su DB deve avvenire in caso di blocco.");
    }

    @Test
    void testIscrizioneBloccata_RiposoMinimoInsufficiente() {
        Utente volontario = creaVolontarioIdoneo(3);
        Turno nuovoTurno = creaTurnoBase(12, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), LocalTime.of(14, 0));
        PosizioneTurno posizione = creaPosizioneLibera(nuovoTurno, true);

        // Turno precedente terminato alle 03:00 dello stesso giorno -> solo 5 ore di riposo (< 8 ore)
        Turno turnoNotturnoPrecedente = creaTurnoBase(11, LocalDate.of(2026, 12, 14), LocalTime.of(20, 0), LocalTime.of(3, 0));
        turnoDAO.aggiungiTurnoPerVolontario(volontario.getIdUtente(), turnoNotturnoPrecedente);

        EsitoValidazione esito = turnoService.iscriviVolontario(volontario, nuovoTurno, posizione);

        assertFalse(esito.isValido(), "L'iscrizione deve essere bloccata per riposo minimo insufficiente (DOM.1).");
        assertNull(posizione.getUtenteAssegnato());
        assertEquals(0, turnoDAO.aggiornamentiEseguiti);
    }

    @Test
    void testIscrizioneBloccata_PosizioneGiaOccupata() {
        Utente primoVolontario = creaVolontarioIdoneo(4);
        Utente secondoVolontario = creaVolontarioIdoneo(5);
        Turno turno = creaTurnoBase(13, LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), LocalTime.of(14, 0));
        PosizioneTurno posizione = creaPosizioneLibera(turno, true);
        posizione.assegnaVolontario(primoVolontario);

        EsitoValidazione esito = turnoService.iscriviVolontario(secondoVolontario, turno, posizione);

        assertFalse(esito.isValido(), "Non deve essere possibile iscriversi a una posizione già occupata.");
        assertEquals(primoVolontario, posizione.getUtenteAssegnato());
    }

    
    @Test
    void testConfermaTurnoAccettata_MezzoDisponibileEDotazioniOk() {
        Mezzo ambulanza = creaMezzo(1, StatoMezzo.DISPONIBILE, true);
        Turno turno = creaTurnoBase(20, LocalDate.of(2026, 12, 16), LocalTime.of(8, 0), LocalTime.of(20, 0));
        turno.setMezzo(ambulanza);

        EsitoValidazione esito = turnoService.confermaTurno(turno);

        assertTrue(esito.isValido(), "Il turno con mezzo disponibile e conforme deve essere confermato.");
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());
        assertEquals(1, turnoDAO.aggiornamentiEseguiti);
    }

    @Test
    void testConfermaBloccata_MezzoInManutenzione() {
        Mezzo ambulanzaGuasta = creaMezzo(2, StatoMezzo.IN_MANUTENZIONE, true);
        Turno turno = creaTurnoBase(21, LocalDate.of(2026, 12, 16), LocalTime.of(8, 0), LocalTime.of(20, 0));
        turno.setMezzo(ambulanzaGuasta);

        EsitoValidazione esito = turnoService.confermaTurno(turno);

        assertFalse(esito.isValido(), "La conferma deve essere bloccata se il mezzo è in manutenzione.");
        assertNotEquals(StatoTurno.CONFERMATO, turno.getStato());
        assertEquals(0, turnoDAO.aggiornamentiEseguiti);
    }

    @Test
    void testConfermaBloccata_DotazioniCarenti() {
        Mezzo ambulanzaSenzaDotazioni = creaMezzo(3, StatoMezzo.DISPONIBILE, false);
        Turno turno = creaTurnoBase(22, LocalDate.of(2026, 12, 16), LocalTime.of(8, 0), LocalTime.of(20, 0));
        turno.setMezzo(ambulanzaSenzaDotazioni);

        EsitoValidazione esito = turnoService.confermaTurno(turno);

        assertFalse(esito.isValido(), "La conferma deve essere bloccata se le dotazioni obbligatorie sono carenti (FUN.31).");
        assertNotEquals(StatoTurno.CONFERMATO, turno.getStato());
        assertEquals(0, turnoDAO.aggiornamentiEseguiti);
    }

    @Test
    void testConfermaBloccata_MezzoGiaOccupatoInAltroTurnoSovrapposto() {
        Mezzo ambulanza = creaMezzo(4, StatoMezzo.DISPONIBILE, true);
        LocalDate data = LocalDate.of(2026, 12, 16);

        // Turno già esistente dalle 08:00 alle 14:00 sullo stesso mezzo
        Turno turnoEsistente = creaTurnoBase(30, data, LocalTime.of(8, 0), LocalTime.of(14, 0));
        turnoEsistente.setMezzo(ambulanza);
        turnoEsistente.setStato(StatoTurno.CONFERMATO);
        turnoDAO.aggiungiTurnoPerData(data, turnoEsistente);

        // Nuovo turno sovrapposto dalle 12:00 alle 18:00 sullo stesso mezzo
        Turno nuovoTurno = creaTurnoBase(31, data, LocalTime.of(12, 0), LocalTime.of(18, 0));
        nuovoTurno.setMezzo(ambulanza);

        EsitoValidazione esito = turnoService.confermaTurno(nuovoTurno);

        assertFalse(esito.isValido(), "La conferma deve essere bloccata se il mezzo è già occupato nella stessa fascia oraria.");
        assertNotEquals(StatoTurno.CONFERMATO, nuovoTurno.getStato());
        assertEquals(0, turnoDAO.aggiornamentiEseguiti);
    }

    
    private Utente creaVolontarioIdoneo(int id) {
        Utente u = new Utente();
        u.setIdUtente(id);
        return u;
    }

    private Turno creaTurnoBase(int id, LocalDate data, LocalTime inizio, LocalTime fine) {
        Turno t = new Turno();
        t.setIdTurno(id);
        t.setData(data);
        t.setOraInizio(inizio);
        t.setOraFine(fine);
        t.setStato(StatoTurno.INCOMPLETO);
        return t;
    }

    private PosizioneTurno creaPosizioneLibera(Turno turno, boolean requisitiSoddisfatti) {
        PosizioneTurno p = new PosizioneTurno() {
            @Override
            public boolean verificaRequisiti(Utente volontario, LocalDate dataTurno) {
                return requisitiSoddisfatti;
            }
        };
        if (turno.getPosizioni() != null) {
            turno.getPosizioni().add(p);
        }
        return p;
    }

    private Mezzo creaMezzo(int id, StatoMezzo stato, boolean dotazioniOk) {
        Mezzo m = new Mezzo() {
            @Override
            public boolean verificaDotazioni() {
                return dotazioniOk;
            }
        };
        m.setIdMezzo(id);
        m.setStato(stato);
        return m;
    }

    private static class InMemoryTurnoDAO implements TurnoDAO {
        int aggiornamentiEseguiti = 0;
        private final List<Turno> turni = new ArrayList<>();
        private final Map<Integer, List<Turno>> turniPerVolontario = new HashMap<>();

        void aggiungiTurnoPerData(LocalDate data, Turno t) {
            turni.add(t);
        }

        void aggiungiTurnoPerVolontario(int idVolontario, Turno t) {
            turniPerVolontario.computeIfAbsent(idVolontario, k -> new ArrayList<>()).add(t);
        }

        @Override
        public void aggiorna(Turno turno) {
            aggiornamentiEseguiti++;
        }

        @Override
        public List<Turno> findByData(LocalDate data) {
            List<Turno> res = new ArrayList<>();
            for (Turno t : turni) {
                if (data != null && data.equals(t.getData())) {
                    res.add(t);
                }
            }
            return res;
        }

        @Override
        public List<Turno> findByVolontario(int idVolontario) {
            return turniPerVolontario.getOrDefault(idVolontario, new ArrayList<>());
        }
    }
}