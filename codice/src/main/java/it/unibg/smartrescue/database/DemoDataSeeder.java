package it.unibg.smartrescue.database;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Popola il database con utenti, qualifiche, mezzi e turni iniziali di esempio
 * solo se la tabella turno è vuota.
 */
public class DemoDataSeeder {

    private static final Logger logger = LogManager.getLogger(DemoDataSeeder.class);

    private DemoDataSeeder() {
    }

    public static void inizializzaDatiDemoSeVuoto() {
        try {
            Connection conn = DatabaseManager.getConnection();
            // 1. Utenti demo e ambulanza
            int idVol1 = inserisciUtenteSeAssente(conn, "Giulia", "Ferri", "giulia.ferri@cri.it", "VOLONTARIO", "volontario123");
            int idVol2 = inserisciUtenteSeAssente(conn, "Marco", "Bellini", "marco.bellini@cri.it", "VOLONTARIO", "volontario123");
            int idVol3 = inserisciUtenteSeAssente(conn, "Paolo", "Gentile", "paolo.gentile@cri.it", "CAPOTURNO", "capoturno123");
           
            int idAnna = inserisciUtenteSeAssente(conn, "Anna", "Rossi", "anna@cri.it", "VOLONTARIO", "volontario123");
            inserisciUtenteSeAssente(conn, "Admin", "CRI", "admin@cri.it", "AMMINISTRATORE", "admin123");
            assegnaQualificaSeAssente(conn, idAnna, "CRI", "2024-01-10", null);
            assegnaQualificaSeAssente(conn, idAnna, "BLSD", "2025-05-01", "2027-05-01");
            assegnaQualificaSeAssente(conn, idAnna, "PAT_CRI_EM", "2021-09-12", "2026-09-12");

            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM turno")) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return; // Esistono già turni nel DB
                }
            }

           
            int idMezzo = inserisciMezzoSeAssente(conn, "AMB-12", "CRI123BG", "AMBULANZA", "DISPONIBILE");

            YearMonth mese = YearMonth.now();
            LocalDate oggi = LocalDate.now();
            int gVerde = Math.min(10, mese.lengthOfMonth());
            int gGiallo = Math.min(15, mese.lengthOfMonth());
            int gRosso = Math.min(20, mese.lengthOfMonth());
            int gMensa = Math.min(18, mese.lengthOfMonth());
            int gBimb = Math.min(22, mese.lengthOfMonth());
            int gSport = Math.min(25, mese.lengthOfMonth());

            // 2. Turno VERDE (Servizio H12 - tutte le posizioni coperte)
            int tVerde = inserisciTurno(conn, "Servizio H12", idMezzo, mese.atDay(gVerde), "08:00", "20:00", "CONFERMATO");
            inserisciPosizione(conn, tVerde, "Capo equipaggio", idVol3);
            inserisciPosizione(conn, tVerde, "Autista", idVol2);
            inserisciPosizione(conn, tVerde, "Soccorritore", idVol1);

            // 3. Turno GIALLO (Servizio H12 - 1 su 3)
            int tGiallo = inserisciTurno(conn, "Servizio H12", idMezzo, mese.atDay(gGiallo), "08:00", "20:00", "INCOMPLETO");
            inserisciPosizione(conn, tGiallo, "Capo equipaggio", idVol1);
            int posGialloAut = inserisciPosizione(conn, tGiallo, "Autista", null);
            inserisciRequisito(conn, posGialloAut, "PAT_CRI_EM");
            inserisciPosizione(conn, tGiallo, "Soccorritore", null);

            // 4. Turno ROSSO (Servizio H24 - 0 su 3)
            int tRosso = inserisciTurno(conn, "Servizio H24", idMezzo, mese.atDay(gRosso), "20:00", "00:00", "INCOMPLETO");
            inserisciPosizione(conn, tRosso, "Capo equipaggio", null);
            int posRossoAut = inserisciPosizione(conn, tRosso, "Autista", null);
            inserisciRequisito(conn, posRossoAut, "PAT_CRI_EM");
            inserisciPosizione(conn, tRosso, "Soccorritore", null);

            // 5. Altre categorie (#98)
            int tOggi = inserisciTurno(conn, "Servizio H12", idMezzo, oggi.plusDays(1), "08:00", "13:00", "INCOMPLETO");
            inserisciPosizione(conn, tOggi, "Capo equipaggio", idVol3);
            int posOggiAut = inserisciPosizione(conn, tOggi, "Autista", null);
            inserisciRequisito(conn, posOggiAut, "PAT_CRI_EM");

            int tMensa = inserisciTurno(conn, "Mensa Stazione", null, mese.atDay(gMensa), "18:30", "21:00", "INCOMPLETO");
            inserisciPosizione(conn, tMensa, "Volontario Mensa 1", idVol1);
            inserisciPosizione(conn, tMensa, "Volontario Mensa 2", null);

            int tBimb = inserisciTurno(conn, "Bimbambulanza", idMezzo, mese.atDay(gBimb), "09:00", "12:00", "INCOMPLETO");
            int posBimbAut = inserisciPosizione(conn, tBimb, "Autista", null);
            inserisciRequisito(conn, posBimbAut, "PAT_CRI_EM");
            inserisciPosizione(conn, tBimb, "Volontario 1", null);

            int tSport = inserisciTurno(conn, "Sportello Sociale", null, mese.atDay(gSport), "09:30", "12:30", "CONFERMATO");
            inserisciPosizione(conn, tSport, "Operatore Sportello", idVol2);

            logger.info("Dati dimostrativi inizializzati su SQLite per il mese {}.", mese);
        } catch (Exception e) {
            logger.error("Errore durante il seeding iniziale dei turni: {}", e.getMessage());
        }
    }

    private static int inserisciUtenteSeAssente(Connection conn, String nome, String cognome, String email, String ruolo, String passwordChiaro) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT idUtente FROM utente WHERE email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String sql = "INSERT INTO utente (nome, cognome, email, passwordHash, telefono, ruolo, attivo) VALUES (?, ?, ?, ?, '3330000000', ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nome);
            ps.setString(2, cognome);
            ps.setString(3, email);
            ps.setString(4, it.unibg.smartrescue.service.AuthService.hashPassword(passwordChiaro));
            ps.setString(5, ruolo);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return 1;
    }

    private static void assegnaQualificaSeAssente(Connection conn, int idUtente, String cod, String ril, String scad) throws SQLException {
        String sql = "INSERT OR IGNORE INTO utente_qualifica (idUtente, codiceQualifica, dataRilascio, dataScadenza) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtente);
            ps.setString(2, cod);
            ps.setString(3, ril);
            if (scad != null) ps.setString(4, scad); else ps.setNull(4, Types.VARCHAR);
            ps.executeUpdate();
        }
    }

    private static int inserisciMezzoSeAssente(Connection conn, String sigla, String targa, String tipo, String stato) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT idMezzo FROM mezzo WHERE targa = ?")) {
            ps.setString(1, targa);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String sql = "INSERT INTO mezzo (sigla, targa, tipo, stato) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sigla);
            ps.setString(2, targa);
            ps.setString(3, tipo);
            ps.setString(4, stato);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return 1;
    }

    private static int inserisciTurno(Connection conn, String nomeArea, Integer idMezzo, LocalDate data, String ini, String fin, String stato) throws SQLException {
        int idArea = 1;
        try (PreparedStatement ps = conn.prepareStatement("SELECT idArea FROM area_servizio WHERE nome = ?")) {
            ps.setString(1, nomeArea);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) idArea = rs.getInt(1);
            }
        }
        String sql = "INSERT INTO turno (idArea, idMezzo, data, oraInizio, oraFine, stato) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idArea);
            if (idMezzo != null) ps.setInt(2, idMezzo); else ps.setNull(2, Types.INTEGER);
            ps.setString(3, data.toString());
            ps.setString(4, ini);
            ps.setString(5, fin);
            ps.setString(6, stato);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return 1;
    }

    private static int inserisciPosizione(Connection conn, int idTurno, String ruolo, Integer idVolontario) throws SQLException {
        String sql = "INSERT INTO posizione_turno (idTurno, nomeRuolo, obbligatoria, idVolontario) VALUES (?, ?, 1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idTurno);
            ps.setString(2, ruolo);
            if (idVolontario != null) ps.setInt(3, idVolontario); else ps.setNull(3, Types.INTEGER);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return -1;
    }

    private static void inserisciRequisito(Connection conn, int idPosizione, String codiceQualifica) throws SQLException {
        if (idPosizione <= 0) return;
        String sql = "INSERT OR IGNORE INTO posizione_requisito (idPosizione, codiceQualifica, gruppoAlternativa) VALUES (?, ?, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPosizione);
            ps.setString(2, codiceQualifica);
            ps.executeUpdate();
        }
    }
}