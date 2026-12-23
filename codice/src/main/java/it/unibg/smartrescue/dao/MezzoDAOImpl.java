package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Dotazione;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.StatoDotazione;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.TipoMezzo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementazione JDBC su SQLite dell'interfaccia {@link MezzoDAO}.
 * Allineata alle tabelle 'mezzo' e 'dotazione' definite in schema.sql.
 */
public class MezzoDAOImpl implements MezzoDAO {

    private static final Logger logger = LogManager.getLogger(MezzoDAOImpl.class);

    @Override
    public void salva(Mezzo mezzo) {
        String sqlMezzo = "INSERT INTO mezzo (sigla, targa, tipo, stato, prossimaManutenzione) VALUES (?, ?, ?, ?, ?)";
        String sqlDot = "INSERT INTO dotazione (idMezzo, nome, unitaMisura, valoreAttuale, sogliaMinima, stato) "
                      + "VALUES (?, ?, ?, ?, ?, ?)";

        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sqlMezzo, Statement.RETURN_GENERATED_KEYS)) {
                // schema.sql richiede sigla NOT NULL UNIQUE: usiamo modello se presente, altrimenti la targa
                String sigla = (mezzo.getModello() != null && !mezzo.getModello().isBlank())
                        ? mezzo.getModello()
                        : mezzo.getTarga();
                ps.setString(1, sigla);
                ps.setString(2, mezzo.getTarga());
                ps.setString(3, (mezzo.getTipo() != null) ? mezzo.getTipo().name() : TipoMezzo.AMBULANZA.name());
                ps.setString(4, (mezzo.getStato() != null) ? mezzo.getStato().name() : StatoMezzo.DISPONIBILE.name());
                if (mezzo.getProssimaManutenzione() != null) {
                    ps.setString(5, mezzo.getProssimaManutenzione().toString());
                } else {
                    ps.setNull(5, Types.VARCHAR);
                }
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        mezzo.setIdMezzo(keys.getInt(1));
                    }
                }
            }

            // Salva eventuali dotazioni collegate al mezzo
            if (mezzo.getDotazioni() != null && !mezzo.getDotazioni().isEmpty()) {
                try (PreparedStatement psDot = conn.prepareStatement(sqlDot, Statement.RETURN_GENERATED_KEYS)) {
                    for (Dotazione d : mezzo.getDotazioni()) {
                        psDot.setInt(1, mezzo.getIdMezzo());
                        psDot.setString(2, d.getNome());
                        psDot.setString(3, d.getUnitaMisura());
                        psDot.setDouble(4, d.getValoreAttuale());
                        psDot.setDouble(5, d.getSogliaMinima());
                        psDot.setString(6, (d.getStato() != null) ? d.getStato().name() : StatoDotazione.OK.name());
                        psDot.executeUpdate();
                        try (ResultSet keysDot = psDot.getGeneratedKeys()) {
                            if (keysDot.next()) {
                                d.setIdDotazione(keysDot.getInt(1));
                            }
                        }
                    }
                }
            }

            logger.info("Mezzo salvato su SQLite: {} (id={})", mezzo.getTarga(), mezzo.getIdMezzo());
        } catch (SQLException e) {
            logger.error("Errore durante salva mezzo {}: {}", mezzo.getTarga(), e.getMessage());
            throw new RuntimeException("Errore DB durante salva mezzo", e);
        }
    }

    @Override
    public Mezzo trovaPerId(int idMezzo) {
        String sql = "SELECT idMezzo, sigla, targa, tipo, stato, prossimaManutenzione FROM mezzo WHERE idMezzo = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idMezzo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Mezzo m = mappaMezzo(rs);
                        m.setDotazioni(trovaDotazioniPerMezzo(conn, m.getIdMezzo()));
                        return m;
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaPerId({}): {}", idMezzo, e.getMessage());
            throw new RuntimeException("Errore DB durante trovaPerId mezzo", e);
        }
        return null;
    }

    @Override
    public List<Mezzo> trovaTutti() {
        List<Mezzo> mezzi = new ArrayList<>();
        String sql = "SELECT idMezzo, sigla, targa, tipo, stato, prossimaManutenzione FROM mezzo ORDER BY idMezzo";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Mezzo m = mappaMezzo(rs);
                    m.setDotazioni(trovaDotazioniPerMezzo(conn, m.getIdMezzo()));
                    mezzi.add(m);
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaTutti mezzi: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante trovaTutti mezzi", e);
        }
        return mezzi;
    }

    @Override
    public void aggiornaStato(int idMezzo, String nuovoStato) {
        String sql = "UPDATE mezzo SET stato = ? WHERE idMezzo = ?";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nuovoStato);
                ps.setInt(2, idMezzo);
                ps.executeUpdate();
                logger.info("Aggiornato stato del mezzo id={} a {}", idMezzo, nuovoStato);
            }
        } catch (SQLException e) {
            logger.error("Errore durante aggiornaStato({}): {}", idMezzo, e.getMessage());
            throw new RuntimeException("Errore DB durante aggiornaStato mezzo", e);
        }
    }

    private Mezzo mappaMezzo(ResultSet rs) throws SQLException {
        Mezzo m = new Mezzo();
        m.setIdMezzo(rs.getInt("idMezzo"));
        m.setModello(rs.getString("sigla"));
        m.setTarga(rs.getString("targa"));
        m.setTipo(TipoMezzo.valueOf(rs.getString("tipo")));
        m.setStato(StatoMezzo.valueOf(rs.getString("stato")));
        String manStr = rs.getString("prossimaManutenzione");
        if (manStr != null) {
            m.setProssimaManutenzione(LocalDate.parse(manStr));
        }
        return m;
    }

    private List<Dotazione> trovaDotazioniPerMezzo(Connection conn, int idMezzo) throws SQLException {
        List<Dotazione> lista = new ArrayList<>();
        String sql = "SELECT idDotazione, nome, unitaMisura, valoreAttuale, sogliaMinima, stato "
                   + "FROM dotazione WHERE idMezzo = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMezzo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Dotazione d = new Dotazione(
                            rs.getString("nome"),
                            rs.getString("unitaMisura"),
                            rs.getDouble("sogliaMinima"),
                            StatoDotazione.valueOf(rs.getString("stato")),
                            rs.getDouble("valoreAttuale")
                    );
                    d.setIdDotazione(rs.getInt("idDotazione"));
                    lista.add(d);
                }
            }
        }
        return lista;
    }
}