package it.unibg.smartrescue.service;

import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Servizio di autenticazione (Login, Logout, Registrazione e Hashing password).
 * Soddisfa i requisiti FUN.1, FUN.2, NFR.7 e NFR.8.
 */
public class AuthService {

    private static final Logger logger = LogManager.getLogger(AuthService.class);
    private final UtenteDAO utenteDAO;

    public AuthService() {
        this(new UtenteDAOImpl());
    }

    public AuthService(UtenteDAO utenteDAO) {
        this.utenteDAO = utenteDAO;
    }

    /**
     * Registra un nuovo utente salvando la password in formato cifrato SHA-256 (NFR.8).
     */
    public Utente registraUtente(String nome, String cognome, String email, String passwordInChiaro, String telefono, RuoloUtente ruolo) {
        if (email == null || email.isBlank() || passwordInChiaro == null || passwordInChiaro.isBlank()) {
            throw new IllegalArgumentException("Email e password sono obbligatorie.");
        }
        String hash = hashPassword(passwordInChiaro);
        Utente nuovo = new Utente(nome, cognome, email.trim(), hash, telefono, ruolo, true);
        utenteDAO.salva(nuovo);
        logger.info("Nuovo utente registrato: {} con ruolo {}", email, ruolo);
        return nuovo;
    }

    /**
     * Esegue il login verificando email, password cifrata e stato attivo dell'account (FUN.1).
     *
     * @param email email inserita dall'utente
     * @param passwordInChiaro password inserita dall'utente
     * @return true se autenticazione riuscita, false altrimenti
     */
    public boolean login(String email, String passwordInChiaro) {
        if (email == null || email.isBlank() || passwordInChiaro == null || passwordInChiaro.isBlank()) {
            return false;
        }

        Utente utente = utenteDAO.trovaPerEmail(email.trim());
        if (utente == null) {
            logger.warn("Tentativo di login fallito: email non trovata ({})", email);
            return false;
        }

        if (!utente.isAttivo()) {
            logger.warn("Tentativo di login bloccato: account disattivato ({})", email);
            return false;
        }

        String hashInserito = hashPassword(passwordInChiaro);
        if (hashInserito.equals(utente.getPasswordHash())) {
            SessioneUtente.getInstance().apriSessione(utente);
            logger.info("Login effettuato con successo: {} ({})", utente.getEmail(), utente.getRuolo());
            return true;
        }

        logger.warn("Tentativo di login fallito: password errata per {}", email);
        return false;
    }

    /**
     * Chiude la sessione corrente dell'utente.
     */
    public void logout() {
        Utente corrente = SessioneUtente.getInstance().getUtenteCorrente();
        if (corrente != null) {
            logger.info("Logout effettuato per {}", corrente.getEmail());
        }
        SessioneUtente.getInstance().chiudiSessione();
    }

    /**
     * Calcola l'hash SHA-256 della password (NFR.8: nessuna password in chiaro).
     */
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 non disponibile", e);
        }
    }
}