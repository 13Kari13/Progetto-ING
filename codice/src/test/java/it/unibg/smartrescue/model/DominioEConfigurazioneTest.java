package it.unibg.smartrescue.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Suite di test unitari per il ciclo di vita di Turno e le entità del package model.
 */
class DominioEConfigurazioneTest {

    @Test
    void testAreaServizioEPianificaTurno() {
        AreaServizio vuota = new AreaServizio();
        vuota.setIdArea(10);
        vuota.setNome("Mensa Stazione");
        vuota.setCategoria(CategoriaServizio.MENSE);
        vuota.setDescrizione("Distribuzione pasti");
        vuota.setContinuativo(false);

        assertEquals(10, vuota.getIdArea());
        assertEquals("Mensa Stazione", vuota.getNome());
        assertEquals(CategoriaServizio.MENSE, vuota.getCategoria());
        assertEquals("Distribuzione pasti", vuota.getDescrizione());
        assertFalse(vuota.isContinuativo());
        assertFalse(vuota.necessitaMezzo());

        AreaServizio emergenza = new AreaServizio(
                "Servizio H12", CategoriaServizio.EMERGENZA, "Emergenza 118", true, true);
        assertTrue(emergenza.necessitaMezzo());
        assertTrue(emergenza.isContinuativo());

        Turno turno = emergenza.pianificaTurno(
                LocalDate.of(2026, 12, 30), LocalTime.of(8, 0), LocalTime.of(13, 0));
        assertNotNull(turno);
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());
        assertEquals(emergenza, turno.getAreaServizio());
    }

    @Test
    void testTurnoCicloDiVitaECoperturaSemafori() {
        Turno turno = new Turno(LocalDate.of(2026, 12, 30), LocalTime.of(8, 0), LocalTime.of(14, 0), null);
        turno.setFasciaOraria("08:00-14:00");
        turno.setNote("Note di prova");
        assertEquals("08:00-14:00", turno.getFasciaOraria());
        assertEquals("Note di prova", turno.getNote());

        // Nessuna posizione -> non conforme e copertura ROSSO
        turno.setPosizioni(null);
        assertFalse(turno.isEquipaggioConforme());
        assertEquals(LivelloCopertura.ROSSO, turno.calcolaCopertura());

        turno.setPosizioni(List.of());
        assertFalse(turno.isEquipaggioConforme());
        assertEquals(LivelloCopertura.ROSSO, turno.calcolaCopertura());

        Utente v1 = new Utente("Anna", "Rossi", "a@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        Utente v2 = new Utente("Luca", "Bianchi", "l@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);

        PosizioneTurno p1 = new PosizioneTurno("Capo", true, "Capo equipaggio");
        PosizioneTurno p2 = new PosizioneTurno("Autista", true, "Guida");
        turno.setPosizioni(List.of(p1, p2));

        // 0 coperte -> ROSSO, conferma non consentita
        assertEquals(LivelloCopertura.ROSSO, turno.calcolaCopertura());
        turno.conferma();
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());

        // 1 su 2 coperta -> GIALLO, conferma non consentita
        p1.setUtenteAssegnato(v1);
        assertEquals(LivelloCopertura.GIALLO, turno.calcolaCopertura());
        turno.conferma();
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());

        // 2 su 2 coperte -> VERDE
        p2.setUtenteAssegnato(v2);
        assertEquals(LivelloCopertura.VERDE, turno.calcolaCopertura());
        assertTrue(turno.isEquipaggioConforme());

        // Mezzo non disponibile blocca la conferma
        Mezzo mezzo = new Mezzo("CRITEST", "AMB-01", TipoMezzo.AMBULANZA, StatoMezzo.IN_MANUTENZIONE, LocalDate.of(2027, 1, 1));
        turno.setMezzo(mezzo);
        turno.conferma();
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());

        // Con mezzo disponibile: INCOMPLETO -> CONFERMATO -> OPERATIVO -> CONCLUSO
        mezzo.cambiaStato(StatoMezzo.DISPONIBILE);
        turno.avvia(); // non parte se non è CONFERMATO
        assertEquals(StatoTurno.INCOMPLETO, turno.getStato());

        turno.conferma();
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());

        // Richiamare conferma su turno già confermato o annullare quando operativo non cambia stato
        turno.conferma();
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());

        turno.chiudi(); // non chiude se non è OPERATIVO
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());

        turno.avvia();
        assertEquals(StatoTurno.OPERATIVO, turno.getStato());

        turno.annulla(); // non annulla se già OPERATIVO
        assertEquals(StatoTurno.OPERATIVO, turno.getStato());

        turno.chiudi();
        assertEquals(StatoTurno.CONCLUSO, turno.getStato());
        assertEquals(StatoMezzo.DISPONIBILE, mezzo.getStato());
    }

    @Test
    void testTurnoAnnullamentoLiberaPosizioniEMezzo() {
        Mezzo mezzo = new Mezzo("CRIANN", "AMB-02", TipoMezzo.AMBULANZA, StatoMezzo.IN_SERVIZIO, null);
        Utente v1 = new Utente("Anna", "Rossi", "a@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        PosizioneTurno p1 = new PosizioneTurno("Soccorritore", true, "Soccorso");
        p1.setUtenteAssegnato(v1);

        Turno tIncompleto = new Turno(LocalDate.of(2026, 12, 31), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        tIncompleto.setPosizioni(List.of(p1));
        tIncompleto.setMezzo(mezzo);
        tIncompleto.annulla();
        assertEquals(StatoTurno.ANNULLATO, tIncompleto.getStato());
        assertTrue(p1.isLibera());
        assertEquals(StatoMezzo.DISPONIBILE, mezzo.getStato());

        // Annullamento da CONFERMATO senza mezzo né posizioni
        Turno tConfermato = new Turno();
        tConfermato.setPosizioni(null);
        tConfermato.setStato(StatoTurno.CONFERMATO);
        tConfermato.annulla();
        assertEquals(StatoTurno.ANNULLATO, tConfermato.getStato());
    }

    @Test
    void testConfigurazioneNotificaQualificaDotazioneEMezzo() {
        // Configurazione (DOM.7)
        Configurazione cfgVuota = new Configurazione();
        cfgVuota.setChiave("ORE_RIPOSO_MINIME");
        cfgVuota.setDescrizione("Ore minime di riposo");
        assertEquals("ORE_RIPOSO_MINIME", cfgVuota.getChiave());
        assertEquals("Ore minime di riposo", cfgVuota.getDescrizione());
        assertNull(cfgVuota.getValore());
        assertEquals(0, cfgVuota.getValoreInt());
        assertEquals(0.0, cfgVuota.getValoreDouble());

        Configurazione cfgInt = new Configurazione(" 8 ", "Riposo");
        assertEquals(8, cfgInt.getValoreInt());
        cfgInt.setValore("50.5");
        assertEquals(50.5, cfgInt.getValoreDouble(), 0.001);

        // Notifica
        Notifica notifica = new Notifica(TipoNotifica.CONFERMA_TURNO, "Turno confermato", LocalDateTime.now());
        assertFalse(notifica.isLetta());
        notifica.segnaComeLetta();
        assertTrue(notifica.isLetta());
        notifica.segnaComeLetta(); // seconda chiamata con letta già true
        assertTrue(notifica.isLetta());

        // Qualifica e PosizioneRequisito
        Qualifica patente = new Qualifica("Patente CRI", "PATENTE", 60);
        assertFalse(patente.isPermanente());
        assertTrue(patente.isPatente());
        assertEquals(LocalDate.of(2031, 1, 10), patente.calcolaDataScadenza(LocalDate.of(2026, 1, 10)));

        Qualifica permanente = new Qualifica("Corso CRI", "Base", null);
        assertTrue(permanente.isPermanente());
        assertFalse(permanente.isPatente());
        assertNull(permanente.calcolaDataScadenza(LocalDate.of(2026, 1, 10)));

        PosizioneRequisito pr = new PosizioneRequisito(1);
        pr.setIdRequisito(5);
        pr.setGruppoAlternativa(2);
        assertEquals(5, pr.getIdRequisito());
        assertEquals(2, pr.getGruppoAlternativa());
        assertTrue(pr.appartieneAGruppo(2));

        // Dotazione e Mezzo
        Dotazione d = new Dotazione();
        d.setIdDotazione(3);
        d.setNome("DAE");
        d.setUnitaMisura("%");
        d.setSogliaMinima(0.0);
        d.setValoreAttuale(0.0);
        d.setStato(StatoDotazione.NON_OPERATIVA);
        assertEquals(3, d.getIdDotazione());
        d.simulaParametro(); // copre ramo sogliaMinima == 0
        d.aggiornaValoreEStato(0.0);
        assertEquals(StatoDotazione.NON_OPERATIVA, d.getStato());
        assertFalse(d.isConforme());
        d.setSogliaMinima(50.0);
        d.aggiornaValoreEStato(50.0); // esattamente sulla soglia -> CARENTE
        assertEquals(StatoDotazione.CARENTE, d.getStato());
        d.aggiornaValoreEStato(75.0);
        assertEquals(StatoDotazione.OK, d.getStato());
        assertTrue(d.isConforme());

        Mezzo mezzoVuoto = new Mezzo();
        mezzoVuoto.setTarga("BG999ZZ");
        mezzoVuoto.setTipo(TipoMezzo.AUTOVETTURA);
        mezzoVuoto.setStato(StatoMezzo.DISPONIBILE);
        LocalDate dataMan = LocalDate.of(2027, 3, 15);
        mezzoVuoto.setProssimaManutenzione(dataMan);
        assertEquals(dataMan, mezzoVuoto.getProssimaManutenzione());
        mezzoVuoto.setDotazioni(null);
        assertTrue(mezzoVuoto.verificaDotazioni());
        assertTrue(mezzoVuoto.isDisponibile(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(12, 0)));
        mezzoVuoto.simulaParametriSuRichiesta();

        d.aggiornaValoreEStato(10.0);
        mezzoVuoto.setDotazioni(List.of(d));
        assertFalse(mezzoVuoto.isDisponibile(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(12, 0)));
    }
}