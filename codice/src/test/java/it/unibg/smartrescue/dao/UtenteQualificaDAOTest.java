package it.unibg.smartrescue.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione JUnit 5 per {@link UtenteDAO} e {@link QualificaDAO}.
 * Verifica registrazione utente, ricerca per email, associazione brevetto BLSD con scadenza e lettura da SQLite.
 */
class UtenteQualificaDAOTest {

    private static final String TEST_EMAIL = "mario.rossi.test@cri.it";

    private UtenteDAO utenteDAO;
    private QualificaDAO qualificaDAO;

    @BeforeEach
    void setUp() throws SQLException {
        // Assicura che connessione e schema.sql siano inizializzati
        DatabaseManager.getConnection();
        utenteDAO = new UtenteDAOImpl();
        qualificaDAO = new QualificaDAOImpl();
        pulisciUtenteTest();
    }

    @AfterEach
    void tearDown() throws SQLException {
        pulisciUtenteTest();
    }

    private void pulisciUtenteTest() throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM utente WHERE email = ?")) {
            ps.setString(1, TEST_EMAIL);
            ps.executeUpdate();
        }
    }

    @Test
    void testRegistrazioneUtenteEAssociazioneBLSD() {
        // 1. Crea e salva il volontario
        Utente volontario = new Utente(
                "Mario",
                "Rossi",
                TEST_EMAIL,
                "hash_test_sicuro",
                "3331234567",
                RuoloUtente.VOLONTARIO,
                true
        );
        utenteDAO.salva(volontario);
        assertTrue(volontario.getIdUtente() > 0, "L'idUtente generato da SQLite deve essere > 0");

        // 2. Verifica ricerca per email (login)
        Utente utenteRecuperato = utenteDAO.trovaPerEmail(TEST_EMAIL);
        assertNotNull(utenteRecuperato, "L'utente salvato deve essere recuperabile tramite email");
        assertEquals("Mario", utenteRecuperato.getNome());
        assertEquals(RuoloUtente.VOLONTARIO, utenteRecuperato.getRuolo());

        // 3. Recupera il brevetto BLSD dal catalogo (caricato da schema.sql) e lo associa con scadenza
        Qualifica blsd = qualificaDAO.trovaPerCodice("BLSD");
        assertNotNull(blsd, "La qualifica BLSD deve essere presente nel catalogo");

        LocalDate dataRilascio = LocalDate.of(2026, 1, 15);
        LocalDate dataScadenza = blsd.calcolaDataScadenza(dataRilascio); // +24 mesi -> 2028-01-15
        UtenteQualifica associazione = new UtenteQualifica(utenteRecuperato, blsd, dataRilascio, dataScadenza);
        qualificaDAO.assegnaQualificaUtente(associazione);

        // 4. Verifica che il DAO recuperi il brevetto BLSD con la relativa scadenza
        List<UtenteQualifica> qualificheUtente = qualificaDAO.trovaQualifichePerUtente(utenteRecuperato.getIdUtente());
        assertEquals(1, qualificheUtente.size(), "Il volontario deve avere 1 qualifica associata");
        assertEquals("BLSD", qualificheUtente.get(0).getQualifica().getCodice());
        assertEquals(dataScadenza, qualificheUtente.get(0).getDataScadenza());

        utenteRecuperato.setQualifiche(qualificheUtente);
        assertTrue(utenteRecuperato.haQualificaValida("BLSD", LocalDate.of(2026, 12, 1)),
                "Il brevetto BLSD deve risultare valido prima della scadenza");
    }
}