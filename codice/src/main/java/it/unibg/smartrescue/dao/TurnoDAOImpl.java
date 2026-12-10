package it.unibg.smartrescue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;

public class TurnoDAOImpl implements TurnoDAO {

    /**
     * Aggiorna lo stato del turno e le assegnazioni delle posizioni su SQLite.
     */
    @Override
    public void aggiorna(Turno turno) {
        if (turno == null) {
            return;
        }

        String sqlTurno = "UPDATE turno SET stato = ?, id_mezzo = ? WHERE id = ?";
        String sqlPosizione = "UPDATE posizione_turno SET id_utente = ? WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false); // Transazione atomica: o salva tutto o fa rollback

            try (PreparedStatement psTurno = conn.prepareStatement(sqlTurno)) {
                psTurno.setString(1, turno.getStato().name());
                if (turno.getMezzo() != null) {
                    psTurno.setInt(2, turno.getMezzo().getIdMezzo());
                } else {
                    psTurno.setNull(2, java.sql.Types.INTEGER);
                }
                psTurno.setInt(3, turno.getIdTurno());
                psTurno.executeUpdate();
            }

            if (turno.getPosizioni() != null) {
                try (PreparedStatement psPos = conn.prepareStatement(sqlPosizione)) {
                    for (PosizioneTurno pos : turno.getPosizioni()) {
                        if (pos.getUtenteAssegnato() != null) {
                            psPos.setInt(1, pos.getUtenteAssegnato().getIdUtente());
                        } else {
                            psPos.setNull(1, java.sql.Types.INTEGER);
                        }
                        psPos.setInt(2, pos.getIdPosizione());
                        psPos.addBatch();
                    }
                    psPos.executeBatch();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Errore durante l'aggiornamento del turno su DB: " + e.getMessage(), e);
        }
    }

    /**
     * Recupera tutti i turni in una certa data (per verificare sovrapposizioni del mezzo).
     */
    @Override
    public List<Turno> findByData(LocalDate data) {
        List<Turno> risultati = new ArrayList<>();
        if (data == null) {
            return risultati;
        }

        String sql = "SELECT id, data, ora_inizio, ora_fine, stato, id_mezzo FROM turno WHERE data = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, data.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    risultati.add(mappaTurno(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Errore durante la lettura dei turni per data: " + e.getMessage(), e);
        }

        return risultati;
    }

    /**
     * Recupera tutti i turni a cui un volontario è iscritto (per verificare il riposo minimo DOM.1).
     */
    @Override
    public List<Turno> findByVolontario(int idVolontario) {
        List<Turno> risultati = new ArrayList<>();

        String sql = """
                SELECT DISTINCT t.id, t.data, t.ora_inizio, t.ora_fine, t.stato, t.id_mezzo
                FROM turno t
                JOIN posizione_turno p ON t.id = p.id_turno
                WHERE p.id_utente = ?
                """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idVolontario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    risultati.add(mappaTurno(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Errore durante la lettura dei turni del volontario: " + e.getMessage(), e);
        }

        return risultati;
    }

    /**
     * Metodo helper per trasformare una riga del ResultSet in un oggetto Turno.
     */
    private Turno mappaTurno(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        LocalDate data = LocalDate.parse(rs.getString("data"));
        LocalTime oraInizio = LocalTime.parse(rs.getString("ora_inizio"));
        LocalTime oraFine = LocalTime.parse(rs.getString("ora_fine"));
        StatoTurno stato = StatoTurno.valueOf(rs.getString("stato"));

        Turno turno = new Turno();
        turno.setIdTurno(id);
        turno.setData(data);
        turno.setOraInizio(oraInizio);
        turno.setOraFine(oraFine);
        turno.setStato(stato);

        int idMezzo = rs.getInt("id_mezzo");
        if (!rs.wasNull()) {
            Mezzo mezzo = new Mezzo();
            mezzo.setIdMezzo(idMezzo);
            turno.setMezzo(mezzo);
        }

        return turno;
    }
}