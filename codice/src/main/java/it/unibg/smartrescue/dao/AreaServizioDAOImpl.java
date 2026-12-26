package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.AreaServizio;
import it.unibg.smartrescue.model.CategoriaServizio;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementazione JDBC su SQLite di {@link AreaServizioDAO}.
 */
public class AreaServizioDAOImpl implements AreaServizioDAO {

    private static final Logger logger = LogManager.getLogger(AreaServizioDAOImpl.class);

    @Override
    public List<AreaServizio> trovaTutte() {
        List<AreaServizio> aree = new ArrayList<>();
        String sql = "SELECT idArea, nome, categoria, descrizione, richiedeMezzo, isContinuativo "
                   + "FROM area_servizio ORDER BY idArea";
        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CategoriaServizio cat = parseCategoria(rs.getString("categoria"));
                    AreaServizio area = new AreaServizio(
                            rs.getString("nome"),
                            cat,
                            rs.getString("descrizione"),
                            rs.getBoolean("richiedeMezzo"),
                            rs.getBoolean("isContinuativo")
                    );
                    area.setIdArea(rs.getInt("idArea"));
                    aree.add(area);
                }
            }
        } catch (SQLException e) {
            logger.error("Errore durante trovaTutte aree di servizio: {}", e.getMessage());
            throw new RuntimeException("Errore DB durante lettura aree di servizio", e);
        }
        return aree;
    }

    private CategoriaServizio parseCategoria(String raw) {
        if ("EVENTI_E_AMBULATORI".equals(raw)) {
            return CategoriaServizio.EVENTI_AMBULATORI;
        }
        if ("LOGISTICA_E_CENTRALINO".equals(raw)) {
            return CategoriaServizio.LOGISTICA_CENTRALINO;
        }
        return CategoriaServizio.valueOf(raw);
    }
}