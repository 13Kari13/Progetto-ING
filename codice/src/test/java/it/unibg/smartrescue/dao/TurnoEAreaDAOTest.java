package it.unibg.smartrescue.dao;

import static org.junit.jupiter.api.Assertions.*;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.AreaServizio;
import it.unibg.smartrescue.model.CategoriaServizio;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.TipoMezzo;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione JUnit 5 su SQLite per AreaServizioDAOImpl e TurnoDAOImpl.
 */
class TurnoEAreaDAOTest {

    private static final String TEST_EMAIL = "turno.dao.test@cri.it";
    private static final String TEST_TARGA = "TEST_DAO_TURNO";
    private static final String TEST_NOTE = "TEST_TURNO_DAO";

    private AreaServizioDAO areaDAO;
    private TurnoDAO turnoDAO;
    private UtenteDAO utenteDAO;
    private MezzoDAO mezzoDAO;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseManager.getConnection();
        areaDAO = new AreaServizioDAOImpl();
        turnoDAO = new TurnoDAOImpl();
        utenteDAO = new UtenteDAOImpl();
        mezzoDAO = new MezzoDAOImpl();
        pulisciDatiTest();
    }

    @AfterEach
    void tearDown() throws SQLException {
        pulisciDatiTest();
    }

    private void pulisciDatiTest() throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM turno WHERE note = ?")) {
            ps.setString(1, TEST_NOTE);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM utente WHERE email = ?")) {
            ps.setString(1, TEST_EMAIL);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM mezzo WHERE targa = ?")) {
            ps.setString(1, TEST_TARGA);
            ps.executeUpdate();
        }
    }

    @Test
    void testAreaServizioDAO_TrovaTutteLe16AreeECategorie() {
        List<AreaServizio> aree = areaDAO.trovaTutte();
        assertTrue(aree.size() >= 16, "Devono essere presenti almeno le 16 aree CRI da schema.sql");
        assertTrue(aree.stream().anyMatch(a -> a.getCategoria() == CategoriaServizio.EMERGENZA));
        assertTrue(aree.stream().anyMatch(a -> a.getCategoria() == CategoriaServizio.EVENTI_AMBULATORI));
        assertTrue(aree.stream().anyMatch(a -> a.getCategoria() == CategoriaServizio.SOCIALE));
        assertTrue(aree.stream().anyMatch(a -> a.getCategoria() == CategoriaServizio.LOGISTICA_CENTRALINO));
        assertTrue(aree.stream().anyMatch(a -> a.getCategoria() == CategoriaServizio.MENSE));
    }

    @Test
    void testTurnoDAO_FindByDataVolontarioMeseEAggiorna() throws SQLException {
        // Casi null sicuri
        assertTrue(turnoDAO.findByData(null).isEmpty());
        assertTrue(turnoDAO.findByMeseConDettagli(null).isEmpty());
        turnoDAO.aggiorna(null);

        // Prepara utente e mezzo reali su SQLite
        Utente vol = new Utente("Elena", "Neri", TEST_EMAIL, "hash", "333", RuoloUtente.VOLONTARIO, true);
        utenteDAO.salva(vol);

        Mezzo mezzo = new Mezzo(TEST_TARGA, "AMB-DAO-TEST", TipoMezzo.AMBULANZA, StatoMezzo.DISPONIBILE, null);
        mezzoDAO.salva(mezzo);

        LocalDate data = LocalDate.of(2027, 1, 15);
        int idAreaEmergenza = trovaIdArea("Servizio H12");
        int idAreaEventi = trovaIdArea("Ambulatorio Galgario");
        int idAreaLogistica = trovaIdArea("Centralino");

        // Turno 1 con mezzo, 2 posizioni (1 assegnata, 1 libera con requisito BLSD)
        int idT1 = inserisciTurno(idAreaEmergenza, mezzo.getIdMezzo(), data, "08:00", "13:00", "INCOMPLETO");
        int idP1 = inserisciPosizione(idT1, "Capo equipaggio", vol.getIdUtente());
        int idP2 = inserisciPosizione(idT1, "Autista", null);
        inserisciRequisito(idP2, "BLSD");

        // Turno 2 e 3 senza mezzo (copre EVENTI_E_AMBULATORI e LOGISTICA_E_CENTRALINO)
        inserisciTurno(idAreaEventi, null, data, "20:30", "22:00", "INCOMPLETO");
        inserisciTurno(idAreaLogistica, null, data.plusDays(1), "07:00", "13:00", "INCOMPLETO");

        // 1. Verifica findByData
        List<Turno> perData = turnoDAO.findByData(data);
        assertTrue(perData.stream().anyMatch(t -> t.getIdTurno() == idT1 && t.getMezzo() != null));

        // 2. Verifica findByVolontario
        List<Turno> perVol = turnoDAO.findByVolontario(vol.getIdUtente());
        assertEquals(1, perVol.size());
        assertEquals(idT1, perVol.get(0).getIdTurno());

        // 3. Verifica findByMeseConDettagli
        List<Turno> delMese = turnoDAO.findByMeseConDettagli(YearMonth.of(2027, 1));
        Turno t1Caricato = delMese.stream().filter(t -> t.getIdTurno() == idT1).findFirst().orElse(null);
        assertNotNull(t1Caricato);
        assertEquals("Servizio H12", t1Caricato.getAreaServizio().getNome());
        assertEquals(2, t1Caricato.getPosizioni().size());
        assertEquals(TEST_EMAIL, t1Caricato.getPosizioni().get(0).getUtenteAssegnato().getEmail());
        assertTrue(t1Caricato.getPosizioni().get(1).isLibera());
        assertEquals(1, t1Caricato.getPosizioni().get(1).getRequisiti().size());

        // 4. Verifica aggiorna (cambia stato, rimuove mezzo e libera posizione idP1)
        t1Caricato.setStato(StatoTurno.CONFERMATO);
        t1Caricato.setMezzo(null);
        t1Caricato.getPosizioni().get(0).liberaPosizione();
        assertEquals(idP1, t1Caricato.getPosizioni().get(0).getIdPosizione());
        turnoDAO.aggiorna(t1Caricato);

        List<Turno> dopoAggiorna = turnoDAO.findByVolontario(vol.getIdUtente());
        assertTrue(dopoAggiorna.isEmpty(), "Dopo aggiorna con posizione liberata il volontario non deve più avere il turno");

        // Verifica metodo default di interfaccia TurnoDAO
        TurnoDAO daoSoloInterfaccia = new TurnoDAO() {
            @Override public void aggiorna(Turno turno) {}
            @Override public List<Turno> findByData(LocalDate d) { return List.of(); }
            @Override public List<Turno> findByVolontario(int idV) { return List.of(); }
        };
        assertTrue(daoSoloInterfaccia.findByMeseConDettagli(YearMonth.now()).isEmpty());
    }

    private int trovaIdArea(String nomeArea) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT idArea FROM area_servizio WHERE nome = ?")) {
            ps.setString(1, nomeArea);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new IllegalStateException("Area non trovata: " + nomeArea);
    }

    private int inserisciTurno(int idArea, Integer idMezzo, LocalDate data, String ini, String fin, String stato) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO turno (idArea, idMezzo, data, oraInizio, oraFine, fasciaOraria, stato, note) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idArea);
            if (idMezzo != null) ps.setInt(2, idMezzo); else ps.setNull(2, Types.INTEGER);
            ps.setString(3, data.toString());
            ps.setString(4, ini);
            ps.setString(5, fin);
            ps.setString(6, ini + "-" + fin);
            ps.setString(7, stato);
            ps.setString(8, TEST_NOTE);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Errore insert turno test");
    }

    private int inserisciPosizione(int idTurno, String ruolo, Integer idVol) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO posizione_turno (idTurno, nomeRuolo, obbligatoria, descrizioneAttivita, idVolontario) "
                   + "VALUES (?, ?, 1, 'Attivita test', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idTurno);
            ps.setString(2, ruolo);
            if (idVol != null) ps.setInt(3, idVol); else ps.setNull(3, Types.INTEGER);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Errore insert posizione test");
    }

    private void inserisciRequisito(int idPos, String codice) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO posizione_requisito (idPosizione, codiceQualifica, gruppoAlternativa) VALUES (?, ?, 0)")) {
            ps.setInt(1, idPos);
            ps.setString(2, codice);
            ps.executeUpdate();
        }
    }
}