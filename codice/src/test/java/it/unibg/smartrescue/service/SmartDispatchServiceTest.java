package it.unibg.smartrescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.smartrescue.dao.NotificaDAO;
import it.unibg.smartrescue.dao.NotificaDAOImpl;
import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.QualificaDAOImpl;
import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Notifica;
import it.unibg.smartrescue.model.PosizioneRequisito;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.TipoNotifica;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Suite di test JUnit 5 per {@link SmartDispatchService} e {@link NotificaDAO} (WP10 - #90, #91, #92).
 */
class SmartDispatchServiceTest {

    private static final String PREFIX_EMAIL = "test.dispatch.";
    private static final String TEST_NOTE = "TEST_SMART_DISPATCH";

    private UtenteDAO utenteDAO;
    private QualificaDAO qualificaDAO;
    private NotificaDAO notificaDAO;
    private SmartDispatchService smartDispatchService;

    private Qualifica blsd;
    private int idAreaTest;

    @BeforeEach
    void setUp() throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        utenteDAO = new UtenteDAOImpl();
        qualificaDAO = new QualificaDAOImpl();
        notificaDAO = new NotificaDAOImpl();
        smartDispatchService = new SmartDispatchService(utenteDAO, qualificaDAO, notificaDAO);

        pulisciDatiTest();
        blsd = qualificaDAO.trovaPerCodice("BLSD");
        idAreaTest = leggiPrimaAreaId(conn);
    }

    @AfterEach
    void tearDown() throws SQLException {
        pulisciDatiTest();
    }

    private void pulisciDatiTest() throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        try (PreparedStatement psTurni = conn.prepareStatement("DELETE FROM turno WHERE note = ?")) {
            psTurni.setString(1, TEST_NOTE);
            psTurni.executeUpdate();
        }
        try (PreparedStatement psUtenti = conn.prepareStatement("DELETE FROM utente WHERE email LIKE ?")) {
            psUtenti.setString(1, PREFIX_EMAIL + "%");
            psUtenti.executeUpdate();
        }
    }

    private int leggiPrimaAreaId(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT idArea FROM area_servizio LIMIT 1")) {
            if (rs.next()) {
                return rs.getInt("idArea");
            }
        }
        throw new IllegalStateException("Nessuna area_servizio trovata nel DB di test");
    }

    @Test
    void testRicercaSostitutiFiltraRiposoScadenzeSovrapposizioniERuolo() throws SQLException {
        LocalDate giorno = LocalDate.of(2026, 12, 20);
        Turno turnoScoperto = new Turno(giorno, LocalTime.of(18, 0), LocalTime.of(22, 0), null);

        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio emergenza");
        PosizioneRequisito reqBLSD = new PosizioneRequisito(0);
        reqBLSD.setQualifica(blsd);
        pos.setRequisiti(List.of(reqBLSD));

        // 1. Volontario idoneo: ha BLSD valido e nessun turno vicino -> PROPOSTO
        Utente idoneo = creaESalvaUtente("idoneo", RuoloUtente.VOLONTARIO, true);
        assegnaBlsd(idoneo, giorno.plusMonths(6));

        // 2. Volontario con brevetto BLSD scaduto -> ESCLUSO
        Utente scaduto = creaESalvaUtente("scaduto", RuoloUtente.VOLONTARIO, true);
        assegnaBlsd(scaduto, giorno.minusDays(1));

        // 3. Volontario con turno precedente su SQLite finito alle 13:00 (solo 5h < 8h di riposo) -> ESCLUSO
        Utente pocoRiposo = creaESalvaUtente("riposo", RuoloUtente.VOLONTARIO, true);
        assegnaBlsd(pocoRiposo, giorno.plusMonths(6));
        salvaTurnoConAssegnazioneSuDB(giorno, LocalTime.of(8, 0), LocalTime.of(13, 0),
                StatoTurno.CONFERMATO, pocoRiposo.getIdUtente());

        // 4. Volontario gia impegnato su SQLite in un turno sovrapposto (19:00-21:00) -> ESCLUSO
        Utente sovrapposto = creaESalvaUtente("sovrapposto", RuoloUtente.VOLONTARIO, true);
        assegnaBlsd(sovrapposto, giorno.plusMonths(6));
        salvaTurnoConAssegnazioneSuDB(giorno, LocalTime.of(19, 0), LocalTime.of(21, 0),
                StatoTurno.CONFERMATO, sovrapposto.getIdUtente());

        // 5. Amministratore: anche se attivo con BLSD, non svolge turni operativi -> ESCLUSO
        Utente admin = creaESalvaUtente("admin", RuoloUtente.AMMINISTRATORE, true);
        assegnaBlsd(admin, giorno.plusMonths(6));

        List<Utente> candidati = smartDispatchService.cercaSostitutiIdonei(turnoScoperto, pos);
        assertTrue(candidati.stream().anyMatch(u -> u.getEmail().equals(idoneo.getEmail())));
        assertFalse(candidati.stream().anyMatch(u -> u.getEmail().equals(scaduto.getEmail())));
        assertFalse(candidati.stream().anyMatch(u -> u.getEmail().equals(pocoRiposo.getEmail())));
        assertFalse(candidati.stream().anyMatch(u -> u.getEmail().equals(sovrapposto.getEmail())));
        assertFalse(candidati.stream().anyMatch(u -> u.getEmail().equals(admin.getEmail())));
    }

    @Test
    void testTurnoAnnullatoNonBloccaRiposoEPosizioneOccupataRestituisceVuoto() throws SQLException {
        LocalDate giorno = LocalDate.of(2026, 12, 21);
        Turno turnoScoperto = new Turno(giorno, LocalTime.of(15, 0), LocalTime.of(20, 0), null);
        PosizioneTurno pos = new PosizioneTurno("Soccorritore", true, "Equipaggio");

        // Un turno precedente ANNULLATO (10:00-14:00) non deve bloccare il riposo del volontario
        Utente volontario = creaESalvaUtente("annullato", RuoloUtente.VOLONTARIO, true);
        salvaTurnoConAssegnazioneSuDB(giorno, LocalTime.of(10, 0), LocalTime.of(14, 0),
                StatoTurno.ANNULLATO, volontario.getIdUtente());

        List<Utente> candidati = smartDispatchService.cercaSostitutiIdonei(turnoScoperto, pos);
        assertTrue(candidati.stream().anyMatch(u -> u.getEmail().equals(volontario.getEmail())));

        // Se la posizione e gia occupata, cercaSostitutiIdonei restituisce lista vuota
        pos.setUtenteAssegnato(volontario);
        assertTrue(smartDispatchService.cercaSostitutiIdonei(turnoScoperto, pos).isEmpty());
    }

    @Test
    void testAssegnazioneSostitutoDaCapoturnoAggiornaDBENotifica() throws SQLException {
        LocalDate giorno = LocalDate.of(2026, 12, 22);
        int idTurno = salvaTurnoSuDB(giorno, LocalTime.of(14, 0), LocalTime.of(19, 0), StatoTurno.INCOMPLETO);
        int idPosizione = salvaPosizioneSuDB(idTurno, "Autista", null);

        Turno turno = new Turno(giorno, LocalTime.of(14, 0), LocalTime.of(19, 0), null);
        turno.setIdTurno(idTurno);

        PosizioneTurno pos = new PosizioneTurno("Autista", true, "Guida ambulanza");
        pos.setIdPosizione(idPosizione);
        PosizioneRequisito reqBLSD = new PosizioneRequisito(0);
        reqBLSD.setQualifica(blsd);
        pos.setRequisiti(List.of(reqBLSD));

        Utente volontarioNonCapoturno = creaESalvaUtente("semplice", RuoloUtente.VOLONTARIO, true);
        Utente capoturno = creaESalvaUtente("capo", RuoloUtente.CAPOTURNO, true);
        Utente sostituto = creaESalvaUtente("sostituto", RuoloUtente.VOLONTARIO, true);
        assegnaBlsd(sostituto, giorno.plusMonths(12));

        // Un volontario semplice non puo assegnare sostituti al posto del Capoturno
        assertFalse(smartDispatchService.assegnaSostituto(volontarioNonCapoturno, turno, pos, sostituto));
        assertTrue(pos.isLibera());

        // Il Capoturno assegna il sostituto: aggiorna posizione_turno e salva la Notifica su SQLite
        assertTrue(smartDispatchService.assegnaSostituto(capoturno, turno, pos, sostituto));
        assertFalse(pos.isLibera());
        assertEquals(sostituto.getEmail(), pos.getUtenteAssegnato().getEmail());

        // Verifica su SQLite tramite UtenteDAO che il turno risulti ora assegnato al sostituto
        List<Turno> turniSostituto = utenteDAO.trovaTurniPerUtente(sostituto.getIdUtente());
        assertEquals(1, turniSostituto.size());
        assertEquals(idTurno, turniSostituto.get(0).getIdTurno());

        // Verifica che la notifica sia salvata in DB e poi marcabile come letta
        List<Notifica> notifiche = notificaDAO.trovaPerDestinatario(sostituto.getIdUtente());
        assertEquals(1, notifiche.size());
        assertEquals(TipoNotifica.SOSTITUZIONE, notifiche.get(0).getTipo());
        assertFalse(notifiche.get(0).isLetta());

        notificaDAO.segnaComeLetta(notifiche.get(0).getIdNotifica());
        List<Notifica> aggiornate = notificaDAO.trovaPerDestinatario(sostituto.getIdUtente());
        assertTrue(aggiornate.get(0).isLetta());
    }

    private Utente creaESalvaUtente(String suffisso, RuoloUtente ruolo, boolean attivo) {
        Utente u = new Utente("Nome", "Cognome", PREFIX_EMAIL + suffisso + "@cri.it",
                "hash_test", "3330001111", ruolo, attivo);
        utenteDAO.salva(u);
        return u;
    }

    private void assegnaBlsd(Utente u, LocalDate scadenza) {
        LocalDate rilascio = scadenza.minusMonths(24);
        UtenteQualifica uq = new UtenteQualifica(u, blsd, rilascio, scadenza);
        qualificaDAO.assegnaQualificaUtente(uq);
    }

    private void salvaTurnoConAssegnazioneSuDB(LocalDate data, LocalTime inizio, LocalTime fine,
            StatoTurno stato, int idVolontario) throws SQLException {
        int idTurno = salvaTurnoSuDB(data, inizio, fine, stato);
        salvaPosizioneSuDB(idTurno, "Soccorritore", idVolontario);
    }

    private int salvaTurnoSuDB(LocalDate data, LocalTime inizio, LocalTime fine, StatoTurno stato) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO turno (idArea, data, oraInizio, oraFine, stato, note) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idAreaTest);
            ps.setString(2, data.toString());
            ps.setString(3, inizio.toString());
            ps.setString(4, fine.toString());
            ps.setString(5, stato.name());
            ps.setString(6, TEST_NOTE);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Impossibile inserire turno di test");
    }

    private int salvaPosizioneSuDB(int idTurno, String ruolo, Integer idVolontario) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO posizione_turno (idTurno, nomeRuolo, obbligatoria, idVolontario) VALUES (?, ?, 1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idTurno);
            ps.setString(2, ruolo);
            if (idVolontario != null) {
                ps.setInt(3, idVolontario);
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Impossibile inserire posizione_turno di test");
    }
}