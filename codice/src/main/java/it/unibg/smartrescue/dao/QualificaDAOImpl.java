package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Implementazione JDBC su SQLite dell'interfaccia {@link QualificaDAO}.
 */
public class QualificaDAOImpl implements QualificaDAO {

    private static final Logger logger = LogManager.getLogger(QualificaDAOImpl.class);

    /**
     * {@inheritDoc}
     */
    @Override
    public void salva(Qualifica qualifica) {
        String sql = "INSERT OR REPLACE INTO qualifica (codice, denominazione, tipologia, permanente, mesiValidita) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, qualifica.getCodice());
                ps.setString(2, qualifica.getDenominazione());
                ps.setString(3, qualifica.getTipologia());
                ps.setInt(4, qualifica.isPermanente() ? 1 : 0);
                if (qualifica.getMesiValidita() != null) {
                    ps.setInt(5, qualifica.getMesiValidita());
                } else {
                    ps.setNull(5, Types.INTEGER);
                }
                ps.executeUpdate();
                logger.info("Qualifica salvata nel catalogo: {}", qualifica.getCodice());
            }
        } catch (SQLException e) {
            logger.error("Errore durante salva qualifica {}: {}", qualifica.getCodice(), e.getMessage());
            throw new RuntimeException("Errore DB durante salva qualifica", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Qualifica trovaPerCodice(String codice) {
        String sql = "SELECT codice, denominazione, tipologia, mesiValidita FROM qualifica WHERE codice = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, codice);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mappaQualifica(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaPerCodice({}): {}", codice, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaPerCodice qualifica", e);
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Qualifica> trovaTutte() {
        List<Qualifica> qualifiche = new ArrayList<>();
        String sql = "SELECT codice, denominazione, tipologia, mesiValidita FROM qualifica ORDER BY codice";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    qualifiche.add(mappaQualifica(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaTutte qualifiche: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante trovaTutte qualifiche", e);
        }
        return qualifiche;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void assegnaQualificaUtente(UtenteQualifica utenteQualifica) {
        String sql = "INSERT OR REPLACE INTO utente_qualifica (idUtente, codiceQualifica, dataRilascio, dataScadenza) "
                   + "VALUES (?, ?, ?, ?)";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, utenteQualifica.getUtente().getIdUtente());
                ps.setString(2, utenteQualifica.getQualifica().getCodice());
                ps.setString(3, utenteQualifica.getDataRilascio().toString());
                if (utenteQualifica.getDataScadenza() != null) {
                    ps.setString(4, utenteQualifica.getDataScadenza().toString());
                } else {
                    ps.setNull(4, Types.VARCHAR);
                }
                ps.executeUpdate();
                logger.info("Qualifica {} assegnata all'utente id={}",
                        utenteQualifica.getQualifica().getCodice(),
                        utenteQualifica.getUtente().getIdUtente());
            }
        } catch (SQLException e) {
            logger.error("Errore durante assegnaQualificaUtente: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante assegnaQualificaUtente", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<UtenteQualifica> trovaQualifichePerUtente(int idUtente) {
        List<UtenteQualifica> risultato = new ArrayList<>();
        String sql = "SELECT uq.idUtente, uq.dataRilascio, uq.dataScadenza, "
                   + "q.codice, q.denominazione, q.tipologia, q.mesiValidita "
                   + "FROM utente_qualifica uq "
                   + "JOIN qualifica q ON uq.codiceQualifica = q.codice "
                   + "WHERE uq.idUtente = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUtente);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Qualifica q = mappaQualifica(rs);
                        Utente u = new Utente();
                        u.setIdUtente(idUtente);

                        LocalDate rilascio = LocalDate.parse(rs.getString("dataRilascio"));
                        String scadenzaStr = rs.getString("dataScadenza");
                        LocalDate scadenza = (scadenzaStr != null) ? LocalDate.parse(scadenzaStr) : null;

                        UtenteQualifica uq = new UtenteQualifica(u, q, rilascio, scadenza);
                        risultato.add(uq);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaQualifichePerUtente({}): {}", idUtente, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaQualifichePerUtente", e);
        }
        return risultato;
    }

    private Qualifica mappaQualifica(ResultSet rs) throws SQLException {
        Qualifica q = new Qualifica();
        q.setCodice(rs.getString("codice"));
        q.setDenominazione(rs.getString("denominazione"));
        q.setTipologia(rs.getString("tipologia"));
        int mv = rs.getInt("mesiValidita");
        q.setMesiValidita(rs.wasNull() ? null : mv);
        return q;
    }
}