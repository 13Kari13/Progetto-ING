package it.unibg.smartrescue.service;

import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;

/**
 * Gestisce la sessione dell'utente attualmente autenticato (Pattern Singleton)
 * e verifica i permessi operativi per ruolo (requisito FUN.2).
 */
public class SessioneUtente {

    private static SessioneUtente istanza;
    private Utente utenteCorrente;

    private SessioneUtente() {
        // Costruttore privato per Singleton
    }

    public static synchronized SessioneUtente getInstance() {
        if (istanza == null) {
            istanza = new SessioneUtente();
        }
        return istanza;
    }

    public void apriSessione(Utente utente) {
        this.utenteCorrente = utente;
    }

    public void chiudiSessione() {
        this.utenteCorrente = null;
    }

    public Utente getUtenteCorrente() {
        return utenteCorrente;
    }

    public boolean isLoggato() {
        return utenteCorrente != null;
    }

    // --- VERIFICA RUOLI E PERMESSI (Requisito FUN.2 - Sub-issue #82) ---

    public boolean isVolontario() {
        return isLoggato() && utenteCorrente.getRuolo() == RuoloUtente.VOLONTARIO;
    }

    public boolean isCapoturno() {
        return isLoggato() && utenteCorrente.getRuolo() == RuoloUtente.CAPOTURNO;
    }

    public boolean isAmministratore() {
        return isLoggato() && utenteCorrente.getRuolo() == RuoloUtente.AMMINISTRATORE;
    }

    /**
     * Il Capoturno eredita tutte le funzioni del Volontario (FUN.2).
     * L'Amministratore NON eredita le funzioni del Volontario.
     */
    public boolean puoOperareComeVolontario() {
        return isVolontario() || isCapoturno();
    }

    /**
     * Solo il Capoturno può confermare turni, modificare equipaggi e assegnare sostituti.
     */
    public boolean puoGestireEquipaggioEConfermare() {
        return isCapoturno();
    }

    /**
     * Solo l'Amministratore può pianificare turni, gestire utenti, aree e flotta.
     */
    public boolean puoAmministrareSistema() {
        return isAmministratore();
    }
}