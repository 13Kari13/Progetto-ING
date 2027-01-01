package it.unibg.smartrescue.service;

import static org.junit.jupiter.api.Assertions.*;

import it.unibg.smartrescue.dao.NotificaDAO;
import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.TurnoDAO;
import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.Notifica;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.TipoMezzo;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;
import it.unibg.smartrescue.service.AssenzaService.EsitoAssenza;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import it.unibg.smartrescue.service.validazione.RegolaAssegnabilitaMezzo;
import it.unibg.smartrescue.service.validazione.RegolaRiposoMinimo;
import it.unibg.smartrescue.util.PasswordUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Test unitari sui casi limite e sui rami decisionali della Business Logic.
 */
class ServiceCoperturaRamiTest {

    @Test
    void testRegolaRiposoMinimoRamiSecondari() {
        RegolaRiposoMinimo regolaDefault = new RegolaRiposoMinimo();
        assertTrue(regolaDefault.valida(null, null, null).isValido());

        RegolaRiposoMinimo regolaNegativa = new RegolaRiposoMinimo(LocalDateTime.of(2026, 12, 10, 12, 0), -3);
        assertEquals(RegolaRiposoMinimo.SOGLIA_DEFAULT_ORE, regolaNegativa.getOreRiposoRichieste());

        Turno turnoSenzaOrario = new Turno();
        assertTrue(regolaNegativa.valida(null, turnoSenzaOrario, null).isValido());

        // Turno che inizia PRIMA della fine del turno precedente -> intervallo negativo
        Turno turnoSovrapposto = new Turno(LocalDate.of(2026, 12, 10), LocalTime.of(10, 0), LocalTime.of(14, 0), null);
        EsitoValidazione esito = regolaNegativa.valida(null, turnoSovrapposto, null);
        assertFalse(esito.isValido());
        assertTrue(esito.getMessaggio().contains("Riposo minimo insufficiente"));
    }

    @Test
    void testRegolaAssegnabilitaMezzoRamiNotturniENull() {
        Mezzo mezzoTarget = new Mezzo("TG1", "AMB-1", TipoMezzo.AMBULANZA, StatoMezzo.DISPONIBILE, null);
        Mezzo altroMezzo = new Mezzo("TG2", "AMB-2", TipoMezzo.AMBULANZA, StatoMezzo.DISPONIBILE, null);
        LocalDate data = LocalDate.of(2026, 12, 18);

        Turno turnoAnnullato = new Turno(data, LocalTime.of(20, 0), LocalTime.of(2, 0), null);
        turnoAnnullato.setMezzo(mezzoTarget);
        turnoAnnullato.setStato(StatoTurno.ANNULLATO);

        Turno turnoAltroMezzo = new Turno(data, LocalTime.of(20, 0), LocalTime.of(2, 0), null);
        turnoAltroMezzo.setMezzo(altroMezzo);

        Turno turnoSenzaOrari = new Turno(data, null, null, null);
        turnoSenzaOrari.setMezzo(mezzoTarget);

        Turno turnoDiurnoLibero = new Turno(data, LocalTime.of(8, 0), LocalTime.of(14, 0), null);
        turnoDiurnoLibero.setMezzo(mezzoTarget);

        TurnoDAO daoStub = new TurnoDAO() {
            @Override public void aggiorna(Turno t) {}
            @Override public List<Turno> findByVolontario(int idV) { return List.of(); }
            @Override public List<Turno> findByData(LocalDate d) {
                return d.equals(data)
                        ? List.of(turnoAnnullato, turnoAltroMezzo, turnoSenzaOrari, turnoDiurnoLibero)
                        : List.of();
            }
        };

        RegolaAssegnabilitaMezzo regola = new RegolaAssegnabilitaMezzo(daoStub);
        assertFalse(regola.valida(null).isValido());

        Turno senzaMezzo = new Turno(data, LocalTime.of(15, 0), LocalTime.of(19, 0), null);
        assertFalse(regola.valida(senzaMezzo).isValido());

        // Turno notturno 22:00 -> 04:00 non sovrapposto a 08:00-14:00 -> OK
        Turno turnoNotturno = new Turno(data, LocalTime.of(22, 0), LocalTime.of(4, 0), null);
        turnoNotturno.setMezzo(mezzoTarget);
        assertTrue(regola.valida(turnoNotturno).isValido());

        // Regola senza DAO non fallisce
        RegolaAssegnabilitaMezzo regolaSenzaDao = new RegolaAssegnabilitaMezzo(null);
        assertTrue(regolaSenzaDao.valida(turnoNotturno).isValido());
    }

    @Test
    void testTurnoServiceRamiNullSenzaMezzoEConfermaCapoturno() {
        TurnoDAO daoConTurni = new TurnoDAO() {
            @Override public void aggiorna(Turno t) {}
            @Override public List<Turno> findByData(LocalDate d) { return List.of(); }
            @Override public List<Turno> findByVolontario(int idV) {
                Turno t1 = new Turno(LocalDate.of(2026, 12, 10), LocalTime.of(8, 0), LocalTime.of(12, 0), null);
                Turno t2 = new Turno(LocalDate.of(2026, 12, 11), LocalTime.of(20, 0), LocalTime.of(2, 0), null);
                Turno tAnnullato = new Turno(LocalDate.of(2026, 12, 12), LocalTime.of(10, 0), LocalTime.of(14, 0), null);
                tAnnullato.setStato(StatoTurno.ANNULLATO);
                return List.of(t1, t2, tAnnullato);
            }
        };

        TurnoService service = new TurnoService(daoConTurni, -5);
        Utente vol = new Utente("Mario", "Rossi", "m@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        vol.setIdUtente(1);
        Turno turno = new Turno(LocalDate.of(2026, 12, 12), LocalTime.of(12, 0), LocalTime.of(18, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");

        assertFalse(service.iscriviVolontario(null, turno, pos).isValido());
        assertFalse(service.iscriviVolontario(vol, null, pos).isValido());
        assertFalse(service.iscriviVolontario(vol, turno, null).isValido());
        assertTrue(service.iscriviVolontario(vol, turno, pos).isValido());

        // Conferma turno base null e senza mezzo
        assertFalse(service.confermaTurno(null).isValido());
        assertTrue(service.confermaTurno(turno).isValido());
        assertEquals(StatoTurno.CONFERMATO, turno.getStato());

        // Conferma capoturno con parametri non validi o turno già confermato o mezzo guasto
        Utente capoDisattivo = new Utente("Capo", "No", "c@cri.it", "h", "333", RuoloUtente.CAPOTURNO, false);
        Utente capoAttivo = new Utente("Capo", "Si", "cs@cri.it", "h", "333", RuoloUtente.CAPOTURNO, true);

        assertFalse(service.confermaTurno(null, turno).isValido());
        assertFalse(service.confermaTurno(capoDisattivo, turno).isValido());
        assertFalse(service.confermaTurno(capoAttivo, null).isValido());
        assertFalse(service.confermaTurno(capoAttivo, turno).isValido()); // già CONFERMATO

        Turno turnoConMezzoGuasto = new Turno(LocalDate.of(2026, 12, 15), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        PosizioneTurno posCoperta = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        posCoperta.setUtenteAssegnato(vol);
        turnoConMezzoGuasto.setPosizioni(List.of(posCoperta));
        turnoConMezzoGuasto.setMezzo(new Mezzo("TGG", "AMB-G", TipoMezzo.AMBULANZA, StatoMezzo.FUORI_SERVIZIO, null));
        assertFalse(service.confermaTurno(capoAttivo, turnoConMezzoGuasto).isValido());
    }

    @Test
    void testAssenzaServiceAuthMezzoServiceEPasswordUtil() {
        // PasswordUtil null
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));

        // AuthService validazioni
        AuthService auth = new AuthService();
        assertThrows(IllegalArgumentException.class,
                () -> auth.registraUtente("A", "B", "", "pass", "333", RuoloUtente.VOLONTARIO));
        assertThrows(IllegalArgumentException.class,
                () -> auth.registraUtente("A", "B", "a@cri.it", " ", "333", RuoloUtente.VOLONTARIO));
        assertFalse(auth.login(null, "p"));
        assertFalse(auth.login(" ", "p"));
        assertFalse(auth.login("a@cri.it", null));
        assertFalse(auth.login("a@cri.it", " "));
        SessioneUtente.getInstance().chiudiSessione();
        auth.logout();

        // MezzoService casi null
        MezzoService mezzoService = new MezzoService();
        assertTrue(mezzoService.simulaEVerificaDotazioni(null).isEmpty());
        Mezzo senzaDotazioni = new Mezzo();
        senzaDotazioni.setDotazioni(null);
        assertTrue(mezzoService.simulaEVerificaDotazioni(senzaDotazioni).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> mezzoService.impostaStatoMezzo(null, StatoMezzo.DISPONIBILE));
        assertThrows(IllegalArgumentException.class, () -> mezzoService.impostaStatoMezzo(senzaDotazioni, null));

        // AssenzaService con DAO stub e casi limite
        List<Integer> posizioniLiberate = new ArrayList<>();
        UtenteDAO daoStub = new UtenteDAO() {
            @Override public void salva(Utente u) {}
            @Override public Utente trovaPerId(int id) { return null; }
            @Override public Utente trovaPerEmail(String e) { return null; }
            @Override public List<Utente> trovaTutti() { return List.of(); }
            @Override public void elimina(int id) {}
            @Override public List<Turno> trovaTurniPerUtente(int id) { return List.of(); }
            @Override public void aggiornaAssegnazionePosizione(int idPos, Integer idVol, LocalDate d) {
                posizioniLiberate.add(idPos);
            }
        };

        AssenzaService assenzaService = new AssenzaService(-10, daoStub);
        assertEquals(AssenzaService.SOGLIA_DEFAULT_ORE_RAVVICINATO, assenzaService.getSogliaOreRavvicinato());

        Utente vol = new Utente("Mario", "Rossi", "mario@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        vol.setIdUtente(1);
        Utente altro = new Utente("Luigi", "Verdi", "luigi@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        altro.setIdUtente(2);

        Turno turno = new Turno(LocalDate.of(2099, 1, 10), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");
        pos.setIdPosizione(77);

        assertFalse(assenzaService.segnalaAssenza(null, turno, pos, null).isAnnullamentoRiuscito());
        assertFalse(assenzaService.segnalaAssenza(vol, null, pos, null).isAnnullamentoRiuscito());
        assertFalse(assenzaService.segnalaAssenza(vol, turno, null, null).isAnnullamentoRiuscito());

        // Turno concluso o annullato
        turno.setStato(StatoTurno.CONCLUSO);
        assertFalse(assenzaService.segnalaAssenza(vol, turno, pos, null).isAnnullamentoRiuscito());
        turno.setStato(StatoTurno.ANNULLATO);
        assertFalse(assenzaService.segnalaAssenza(vol, turno, pos, null).isAnnullamentoRiuscito());

        // Posizione vuota o assegnata a un altro utente
        turno.setStato(StatoTurno.INCOMPLETO);
        assertFalse(assenzaService.segnalaAssenza(vol, turno, pos, null).isAnnullamentoRiuscito());
        pos.setUtenteAssegnato(altro);
        assertFalse(assenzaService.segnalaAssenza(vol, turno, pos, null).isAnnullamentoRiuscito());

        // Annullamento riuscito con adesso == null su turno futuro e chiamata a UtenteDAO
        pos.setUtenteAssegnato(vol);
        EsitoAssenza ok = assenzaService.segnalaAssenza(vol, turno, pos, null);
        assertTrue(ok.isAnnullamentoRiuscito());
        assertEquals(List.of(77), posizioniLiberate);
    }

    @Test
    void testSmartDispatchServiceCasiLimiteInMemoria() {
        LocalDate giorno = LocalDate.of(2026, 12, 24);
        Utente disattivo = new Utente("No", "Att", "no@cri.it", "h", "333", RuoloUtente.VOLONTARIO, false);
        Utente conTurnoDopo = new Utente("Si", "Turn", "si@cri.it", "h", "333", RuoloUtente.VOLONTARIO, true);
        // Ha un turno successivo il 25/12 dalle 08:00 -> troppo vicino alla fine del turno notturno 22:00-04:00 (solo 4h!)
        Turno turnoSuccessivo = new Turno(giorno.plusDays(1), LocalTime.of(8, 0), LocalTime.of(13, 0), null);
        conTurnoDopo.setTurni(List.of(turnoSuccessivo));

        UtenteDAO uDao = new UtenteDAO() {
            @Override public void salva(Utente u) {}
            @Override public Utente trovaPerId(int id) { return null; }
            @Override public Utente trovaPerEmail(String e) { return null; }
            @Override public List<Utente> trovaTutti() { return List.of(disattivo, conTurnoDopo); }
            @Override public void elimina(int id) {}
            @Override public List<Turno> trovaTurniPerUtente(int id) { return List.of(); }
            @Override public void aggiornaAssegnazionePosizione(int idPos, Integer idVol, LocalDate d) {}
        };
        QualificaDAO qDao = new QualificaDAO() {
            @Override public void salva(Qualifica q) {}
            @Override public Qualifica trovaPerCodice(String c) { return null; }
            @Override public List<Qualifica> trovaTutte() { return List.of(); }
            @Override public void assegnaQualificaUtente(UtenteQualifica uq) {}
            @Override public List<UtenteQualifica> trovaQualifichePerUtente(int id) { return List.of(); }
        };
        NotificaDAO nDao = new NotificaDAO() {
            @Override public void salva(Notifica n, int idDest, Integer idT) {}
            @Override public List<Notifica> trovaPerDestinatario(int idDest) { return List.of(); }
            @Override public void segnaComeLetta(int idN) {}
        };

        SmartDispatchService dispatch = new SmartDispatchService(uDao, qDao, nDao);
        SmartDispatchService dispatchDefault = new SmartDispatchService();
        assertNotNull(dispatchDefault);

        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Notte");
        assertTrue(dispatch.cercaSostitutiIdonei(null, pos).isEmpty());
        assertTrue(dispatch.cercaSostitutiIdonei(new Turno(), pos).isEmpty());

        Turno turnoNotturno = new Turno(giorno, LocalTime.of(22, 0), LocalTime.of(4, 0), null);
        assertTrue(dispatch.cercaSostitutiIdonei(turnoNotturno, null).isEmpty());
        assertTrue(dispatch.cercaSostitutiIdonei(turnoNotturno, pos).isEmpty()); // escluso per turno successivo < 8h

        assertFalse(dispatch.assegnaSostituto(null, pos, conTurnoDopo));
        assertFalse(dispatch.assegnaSostituto(turnoNotturno, null, conTurnoDopo));
        assertFalse(dispatch.assegnaSostituto(turnoNotturno, pos, null));
        assertFalse(dispatch.assegnaSostituto(turnoNotturno, pos, disattivo));
        assertFalse(dispatch.assegnaSostituto(null, turnoNotturno, pos, conTurnoDopo));
        assertFalse(dispatch.assegnaSostituto(disattivo, turnoNotturno, pos, conTurnoDopo));
    }
}