package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Implementazione JDBC su SQLite dell'interfaccia {@link UtenteDAO}.
 */
public class UtenteDAOImpl implements UtenteDAO {

    private static final Logger logger = LogManager.getLogger(UtenteDAOImpl.class);

    /**
     * {@inheritDoc}
     */
    @Override
    public void salva(Utente utente) {
        String sql = "INSERT INTO utente (nome, cognome, email, passwordHash, telefono, ruolo, attivo) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, utente.getNome());
                ps.setString(2, utente.getCognome());
                ps.setString(3, utente.getEmail());
                ps.setString(4, utente.getPasswordHash());
                ps.setString(5, utente.getTelefono());
                ps.setString(6, utente.getRuolo().name());
                ps.setInt(7, utente.isAttivo() ? 1 : 0);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        utente.setIdUtente(keys.getInt(1));
                    }
                }
                logger.info("Utente salvato con successo: {} (id={})", utente.getEmail(), utente.getIdUtente());
            }
        } catch (SQLException e) {
            logger.error("Errore durante il salvataggio dell'utente {}: {}", utente.getEmail(), e.getMessage());
            throw new RuntimeException("Errore DB durante salva utente", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Utente trovaPerId(int idUtente) {
        String sql = "SELECT idUtente, nome, cognome, email, passwordHash, telefono, ruolo, attivo "
                   + "FROM utente WHERE idUtente = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUtente);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mappaUtente(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaPerId({}): {}", idUtente, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaPerId utente", e);
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Utente trovaPerEmail(String email) {
        String sql = "SELECT idUtente, nome, cognome, email, passwordHash, telefono, ruolo, attivo "
                   + "FROM utente WHERE email = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mappaUtente(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaPerEmail({}): {}", email, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaPerEmail utente", e);
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Utente> trovaTutti() {
        List<Utente> utenti = new ArrayList<>();
        String sql = "SELECT idUtente, nome, cognome, email, passwordHash, telefono, ruolo, attivo FROM utente";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    utenti.add(mappaUtente(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaTutti utenti: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante trovaTutti utenti", e);
        }
        return utenti;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void elimina(int idUtente) {
        String sql = "DELETE FROM utente WHERE idUtente = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUtente);
                ps.executeUpdate();
                logger.info("Utente eliminato con id={}", idUtente);
            }
        } catch (SQLException e) {
            logger.error("Errore durante eliminazione utente {}: {}", idUtente, e.getMessage());
            throw new RuntimeException("Errore DB durante elimina utente", e);
        }
    }

    private Utente mappaUtente(ResultSet rs) throws SQLException {
        Utente u = new Utente();
        u.setIdUtente(rs.getInt("idUtente"));
        u.setNome(rs.getString("nome"));
        u.setCognome(rs.getString("cognome"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("passwordHash"));
        u.setTelefono(rs.getString("telefono"));
        u.setRuolo(RuoloUtente.valueOf(rs.getString("ruolo")));
        u.setAttivo(rs.getBoolean("attivo"));
        return u;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Turno> trovaTurniPerUtente(int idUtente) {
        List<Turno> turni = new ArrayList<>();
        String sql = "SELECT t.idTurno, t.data, t.oraInizio, t.oraFine, t.fasciaOraria, t.stato, t.note "
                   + "FROM turno t "
                   + "JOIN posizione_turno pt ON t.idTurno = pt.idTurno "
                   + "WHERE pt.idVolontario = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUtente);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Turno t = new Turno();
                        t.setIdTurno(rs.getInt("idTurno"));
                        t.setData(LocalDate.parse(rs.getString("data")));
                        t.setOraInizio(LocalTime.parse(rs.getString("oraInizio")));
                        t.setOraFine(LocalTime.parse(rs.getString("oraFine")));
                        t.setFasciaOraria(rs.getString("fasciaOraria"));
                        t.setStato(StatoTurno.valueOf(rs.getString("stato")));
                        t.setNote(rs.getString("note"));
                        turni.add(t);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaTurniPerUtente({}): {}", idUtente, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaTurniPerUtente", e);
        }
        return turni;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void aggiornaAssegnazionePosizione(int idPosizione, Integer idVolontario, LocalDate dataAssegnazione) {
        String sql = "UPDATE posizione_turno SET idVolontario = ?, dataAssegnazione = ? WHERE idPosizione = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (idVolontario != null) {
                    ps.setInt(1, idVolontario);
                } else {
                    ps.setNull(1, Types.INTEGER);
                }
                if (dataAssegnazione != null) {
                    ps.setString(2, dataAssegnazione.toString());
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                ps.setInt(3, idPosizione);
                ps.executeUpdate();
                logger.info("Aggiornata posizione id={} con volontario id={}", idPosizione, idVolontario);
            }
        } catch (SQLException e) {
            logger.error("Errore durante aggiornaAssegnazionePosizione({}): {}", idPosizione, e.getMessage());
            throw new RuntimeException("Errore DB durante aggiornaAssegnazionePosizione", e);
        }
    }
}