package it.unibg.smartrescue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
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

        String sqlTurno = "UPDATE turno SET stato = ?, idMezzo = ? WHERE idTurno = ?";
        String sqlPosizione = "UPDATE posizione_turno SET idVolontario = ? WHERE idPosizione = ?";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psTurno = conn.prepareStatement(sqlTurno)) {
                psTurno.setString(1, turno.getStato().name());
                if (turno.getMezzo() != null) {
                    psTurno.setInt(2, turno.getMezzo().getIdMezzo());
                } else {
                    psTurno.setNull(2, Types.INTEGER);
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
                            psPos.setNull(1, Types.INTEGER);
                        }
                        psPos.setInt(2, pos.getIdPosizione());
                        psPos.addBatch();
                    }
                    psPos.executeBatch();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    // ignora eventuale errore sul rollback
                }
            }
            throw new RuntimeException("Errore durante l'aggiornamento del turno su DB: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ex) {
                    // ignora eventuale errore nel ripristino dell'autoCommit
                }
            }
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

        String sql = "SELECT idTurno, data, oraInizio, oraFine, stato, idMezzo FROM turno WHERE data = ?";

        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, data.toString());

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        risultati.add(mappaTurno(rs));
                    }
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
                SELECT DISTINCT t.idTurno, t.data, t.oraInizio, t.oraFine, t.stato, t.idMezzo
                FROM turno t
                JOIN posizione_turno p ON t.idTurno = p.idTurno
                WHERE p.idVolontario = ?
                """;

        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idVolontario);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        risultati.add(mappaTurno(rs));
                    }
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
        int id = rs.getInt("idTurno");
        LocalDate data = LocalDate.parse(rs.getString("data"));
        LocalTime oraInizio = LocalTime.parse(rs.getString("oraInizio"));
        LocalTime oraFine = LocalTime.parse(rs.getString("oraFine"));
        StatoTurno stato = StatoTurno.valueOf(rs.getString("stato"));

        Turno turno = new Turno();
        turno.setIdTurno(id);
        turno.setData(data);
        turno.setOraInizio(oraInizio);
        turno.setOraFine(oraFine);
        turno.setStato(stato);

        int idMezzo = rs.getInt("idMezzo");
        if (!rs.wasNull()) {
            Mezzo mezzo = new Mezzo();
            mezzo.setIdMezzo(idMezzo);
            turno.setMezzo(mezzo);
        }

        return turno;
    }
    @Override
    public List<Turno> findByMeseConDettagli(YearMonth mese) {
        List<Turno> risultati = new ArrayList<>();
        if (mese == null) {
            return risultati;
        }

        String prefissoMese = mese.toString() + "%"; // es. "2026-12%"
        String sql = """
                SELECT t.idTurno, t.data, t.oraInizio, t.oraFine, t.fasciaOraria, t.stato, t.note,
                       a.idArea, a.nome AS nomeArea, a.categoria, a.descrizione AS descArea, a.richiedeMezzo, a.isContinuativo,
                       m.idMezzo, m.sigla AS siglaMezzo, m.targa, m.stato AS statoMezzo
                FROM turno t
                JOIN area_servizio a ON t.idArea = a.idArea
                LEFT JOIN mezzo m ON t.idMezzo = m.idMezzo
                WHERE t.data LIKE ?
                ORDER BY t.data, t.oraInizio
                """;

        try {
            Connection conn = DatabaseManager.getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, prefissoMese);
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

                        // Mappa AreaServizio
                        String catStr = rs.getString("categoria");
                        it.unibg.smartrescue.model.CategoriaServizio cat =
                                "EVENTI_E_AMBULATORI".equals(catStr) ? it.unibg.smartrescue.model.CategoriaServizio.EVENTI_AMBULATORI
                              : "LOGISTICA_E_CENTRALINO".equals(catStr) ? it.unibg.smartrescue.model.CategoriaServizio.LOGISTICA_CENTRALINO
                              : it.unibg.smartrescue.model.CategoriaServizio.valueOf(catStr);

                        it.unibg.smartrescue.model.AreaServizio area = new it.unibg.smartrescue.model.AreaServizio(
                                rs.getString("nomeArea"), cat, rs.getString("descArea"),
                                rs.getBoolean("richiedeMezzo"), rs.getBoolean("isContinuativo")
                        );
                        area.setIdArea(rs.getInt("idArea"));
                        t.setAreaServizio(area);

                        // Mappa Mezzo se presente
                        int idMezzo = rs.getInt("idMezzo");
                        if (!rs.wasNull()) {
                            Mezzo m = new Mezzo();
                            m.setIdMezzo(idMezzo);
                            m.setModello(rs.getString("siglaMezzo"));
                            m.setTarga(rs.getString("targa"));
                            m.setStato(it.unibg.smartrescue.model.StatoMezzo.valueOf(rs.getString("statoMezzo")));
                            t.setMezzo(m);
                        }

                        // Carica le posizioni del turno con eventuale volontario assegnato
                        t.setPosizioni(caricaPosizioniTurno(conn, t));
                        risultati.add(t);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Errore lettura turni del mese: " + e.getMessage(), e);
        }
        return risultati;
    }

    private List<PosizioneTurno> caricaPosizioniTurno(Connection conn, Turno turno) throws SQLException {
        List<PosizioneTurno> lista = new ArrayList<>();
        String sql = """
                SELECT p.idPosizione, p.nomeRuolo, p.obbligatoria, p.descrizioneAttivita, p.dataAssegnazione,
                       u.idUtente, u.nome, u.cognome, u.email
                FROM posizione_turno p
                LEFT JOIN utente u ON p.idVolontario = u.idUtente
                WHERE p.idTurno = ?
                ORDER BY p.idPosizione
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, turno.getIdTurno());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PosizioneTurno p = new PosizioneTurno(
                            rs.getString("nomeRuolo"),
                            rs.getBoolean("obbligatoria"),
                            rs.getString("descrizioneAttivita")
                    );
                    p.setIdPosizione(rs.getInt("idPosizione"));
                    p.setTurno(turno);

                    int idUt = rs.getInt("idUtente");
                    if (!rs.wasNull()) {
                        it.unibg.smartrescue.model.Utente u = new it.unibg.smartrescue.model.Utente();
                        u.setIdUtente(idUt);
                        u.setNome(rs.getString("nome"));
                        u.setCognome(rs.getString("cognome"));
                        u.setEmail(rs.getString("email"));
                        p.setUtenteAssegnato(u);
                    }
                    p.setRequisiti(caricaRequisitiPosizione(conn, p.getIdPosizione()));
                    lista.add(p);
                }
            }
        }
        return lista;
    }
    
    private List<it.unibg.smartrescue.model.PosizioneRequisito> caricaRequisitiPosizione(Connection conn, int idPosizione) throws SQLException {
        List<it.unibg.smartrescue.model.PosizioneRequisito> reqs = new ArrayList<>();
        String sql = "SELECT pr.idRequisito, pr.gruppoAlternativa, q.codice, q.denominazione, q.tipologia, q.mesiValidita "
                   + "FROM posizione_requisito pr JOIN qualifica q ON pr.codiceQualifica = q.codice "
                   + "WHERE pr.idPosizione = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPosizione);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    it.unibg.smartrescue.model.Qualifica q = new it.unibg.smartrescue.model.Qualifica();
                    q.setCodice(rs.getString("codice"));
                    q.setDenominazione(rs.getString("denominazione"));
                    q.setTipologia(rs.getString("tipologia"));
                    int mv = rs.getInt("mesiValidita");
                    q.setMesiValidita(rs.wasNull() ? null : mv);

                    it.unibg.smartrescue.model.PosizioneRequisito pr = new it.unibg.smartrescue.model.PosizioneRequisito(rs.getInt("gruppoAlternativa"));
                    pr.setIdRequisito(rs.getInt("idRequisito"));
                    pr.setQualifica(q);
                    reqs.add(pr);
                }
            }
        }
        return reqs;
    }
}