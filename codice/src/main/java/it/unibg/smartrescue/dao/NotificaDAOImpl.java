package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Notifica;
import it.unibg.smartrescue.model.TipoNotifica;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Implementazione JDBC su SQLite dell'interfaccia {@link NotificaDAO}.
 */
public class NotificaDAOImpl implements NotificaDAO {

    private static final Logger logger = LogManager.getLogger(NotificaDAOImpl.class);
    private static final DateTimeFormatter FORMATO_SQLITE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * {@inheritDoc}
     */
    @Override
    public void salva(Notifica notifica, int idDestinatario, Integer idTurno) {
        String sql = "INSERT INTO notifica (idDestinatario, idTurno, tipo, messaggio, letta, dataOraCreazione) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        LocalDateTime creazione = (notifica.getDataOraCreazione() != null)
                ? notifica.getDataOraCreazione()
                : LocalDateTime.now();
        notifica.setDataOraCreazione(creazione);

        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idDestinatario);
                if (idTurno != null) {
                    ps.setInt(2, idTurno);
                } else {
                    ps.setNull(2, Types.INTEGER);
                }
                ps.setString(3, notifica.getTipo().name());
                ps.setString(4, notifica.getMessaggio());
                ps.setInt(5, notifica.isLetta() ? 1 : 0);
                ps.setString(6, creazione.format(FORMATO_SQLITE));
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        notifica.setIdNotifica(keys.getInt(1));
                    }
                }
                logger.info("Notifica {} salvata per utente id={}", notifica.getTipo(), idDestinatario);
            }
        } catch (SQLException e) {
            logger.error("Errore durante salva notifica: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante salva notifica", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Notifica> trovaPerDestinatario(int idDestinatario) {
        List<Notifica> risultato = new ArrayList<>();
        String sql = "SELECT idNotifica, tipo, messaggio, letta, dataOraCreazione "
                   + "FROM notifica WHERE idDestinatario = ? ORDER BY idNotifica DESC";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idDestinatario);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Notifica n = new Notifica();
                        n.setIdNotifica(rs.getInt("idNotifica"));
                        n.setTipo(TipoNotifica.valueOf(rs.getString("tipo")));
                        n.setMessaggio(rs.getString("messaggio"));
                        n.setLetta(rs.getBoolean("letta"));
                        String dataStr = rs.getString("dataOraCreazione");
                        if (dataStr != null) {
                            n.setDataOraCreazione(LocalDateTime.parse(dataStr.replace(' ', 'T')));
                        }
                        risultato.add(n);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaPerDestinatario({}): {}", idDestinatario, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaPerDestinatario notifica", e);
        }
        return risultato;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void segnaComeLetta(int idNotifica) {
        String sql = "UPDATE notifica SET letta = 1 WHERE idNotifica = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idNotifica);
                ps.executeUpdate();
                logger.info("Notifica id={} segnata come letta", idNotifica);
            }
        } catch (SQLException e) {
            logger.error("Errore durante segnaComeLetta({}): {}", idNotifica, e.getMessage());
            throw new RuntimeException("Errore DB durante segnaComeLetta notifica", e);
        }
    }
}