package it.unibg.smartrescue.service;

import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.database.DatabaseManager;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private static final String EMAIL_VOL = "vol.test@cri.it";
    private static final String EMAIL_CAPO = "capo.test@cri.it";
    private static final String EMAIL_ADMIN = "admin.test@cri.it";

    private UtenteDAO utenteDAO;
    private AuthService authService;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseManager.getConnection(); // Assicura che il DB e le tabelle siano inizializzati
        utenteDAO = new UtenteDAOImpl();
        authService = new AuthService(utenteDAO);
        pulisciUtentiTest();
        SessioneUtente.getInstance().chiudiSessione();
    }

    @AfterEach
    void tearDown() {
        SessioneUtente.getInstance().chiudiSessione();
        pulisciUtentiTest();
    }

    private void pulisciUtentiTest() {
        for (String email : new String[]{EMAIL_VOL, EMAIL_CAPO, EMAIL_ADMIN}) {
            Utente u = utenteDAO.trovaPerEmail(email);
            if (u != null) {
                utenteDAO.elimina(u.getIdUtente());
            }
        }
    }

    @Test
    void testRegistrazionePasswordCifrataELoginValido() {
        Utente registrato = authService.registraUtente("Mario", "Rossi", EMAIL_VOL, "segreta123", "333123456", RuoloUtente.VOLONTARIO);
        
        // NFR.8: verifica che la password NON sia salvata in chiaro
        assertNotEquals("segreta123", registrato.getPasswordHash());

        // Login con password corretta
        assertTrue(authService.login(EMAIL_VOL, "segreta123"));
        assertTrue(SessioneUtente.getInstance().isLoggato());
        assertEquals(EMAIL_VOL, SessioneUtente.getInstance().getUtenteCorrente().getEmail());

        // Logout
        authService.logout();
        assertFalse(SessioneUtente.getInstance().isLoggato());
    }

    @Test
    void testLoginFallitoPasswordErrataOEmailInesistente() {
        authService.registraUtente("Mario", "Rossi", EMAIL_VOL, "segreta123", "333123456", RuoloUtente.VOLONTARIO);

        assertFalse(authService.login(EMAIL_VOL, "passwordSbagliata"));
        assertFalse(authService.login("inesistente@cri.it", "segreta123"));
        assertFalse(SessioneUtente.getInstance().isLoggato());
    }

    @Test
    void testLoginBloccatoSeUtenteDisattivato() {
        Utente disattivo = new Utente("Luigi", "Verdi", EMAIL_VOL, AuthService.hashPassword("pass123"), "333000", RuoloUtente.VOLONTARIO, false);
        utenteDAO.salva(disattivo);

        assertFalse(authService.login(EMAIL_VOL, "pass123"));
        assertFalse(SessioneUtente.getInstance().isLoggato());
    }

    @Test
    void testPermessiPerRuolo_FUN2() {
        // 1. Test Volontario
        authService.registraUtente("Vol", "Test", EMAIL_VOL, "p1", "111", RuoloUtente.VOLONTARIO);
        authService.login(EMAIL_VOL, "p1");
        assertTrue(SessioneUtente.getInstance().puoOperareComeVolontario());
        assertFalse(SessioneUtente.getInstance().puoGestireEquipaggioEConfermare());
        assertFalse(SessioneUtente.getInstance().puoAmministrareSistema());

        // 2. Test Capoturno (eredita funzioni del Volontario + gestione squadra)
        authService.registraUtente("Capo", "Test", EMAIL_CAPO, "p2", "222", RuoloUtente.CAPOTURNO);
        authService.login(EMAIL_CAPO, "p2");
        assertTrue(SessioneUtente.getInstance().puoOperareComeVolontario(), "Il Capoturno deve ereditare i permessi da Volontario");
        assertTrue(SessioneUtente.getInstance().puoGestireEquipaggioEConfermare());
        assertFalse(SessioneUtente.getInstance().puoAmministrareSistema());

        // 3. Test Amministratore (NON eredita dal Volontario)
        authService.registraUtente("Admin", "Test", EMAIL_ADMIN, "p3", "333", RuoloUtente.AMMINISTRATORE);
        authService.login(EMAIL_ADMIN, "p3");
        assertFalse(SessioneUtente.getInstance().puoOperareComeVolontario(), "L'Amministratore NON eredita dal Volontario");
        assertFalse(SessioneUtente.getInstance().puoGestireEquipaggioEConfermare());
        assertTrue(SessioneUtente.getInstance().puoAmministrareSistema());
    }
}