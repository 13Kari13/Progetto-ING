package it.unibg.smartrescue.service;

import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Servizio per la segnalazione di assenza e annullamento iscrizione da parte del volontario.
 * Implementa UC-6, FUN.13, FUN.14 e la soglia configurabile DOM.7 (Sub-issue #89).
 */
public class AssenzaService {

    private static final Logger logger = LogManager.getLogger(AssenzaService.class);
    public static final int SOGLIA_DEFAULT_ORE_RAVVICINATO = 48;

    private final int sogliaOreRavvicinato;
    private final UtenteDAO utenteDAO;

    public AssenzaService() {
        this(SOGLIA_DEFAULT_ORE_RAVVICINATO, null);
    }

    public AssenzaService(int sogliaOreRavvicinato) {
        this(sogliaOreRavvicinato, null);
    }

    /**
     * Costruttore completo con DAO per persistere l'annullamento su SQLite (integrazione con WP7/WP10).
     */
    public AssenzaService(int sogliaOreRavvicinato, UtenteDAO utenteDAO) {
        this.sogliaOreRavvicinato = sogliaOreRavvicinato > 0 ? sogliaOreRavvicinato : SOGLIA_DEFAULT_ORE_RAVVICINATO;
        this.utenteDAO = utenteDAO;
    }

    public static class EsitoAssenza {
        private final boolean annullamentoRiuscito;
        private final boolean annullamentoRavvicinato;
        private final String messaggio;

        public EsitoAssenza(boolean annullamentoRiuscito, boolean annullamentoRavvicinato, String messaggio) {
            this.annullamentoRiuscito = annullamentoRiuscito;
            this.annullamentoRavvicinato = annullamentoRavvicinato;
            this.messaggio = messaggio;
        }

        public boolean isAnnullamentoRiuscito() {
            return annullamentoRiuscito;
        }

        public boolean isAnnullamentoRavvicinato() {
            return annullamentoRavvicinato;
        }

        public String getMessaggio() {
            return messaggio;
        }
    }

    public EsitoAssenza segnalaAssenza(Utente volontario, Turno turno, PosizioneTurno posizione, LocalDateTime adesso) {
        if (volontario == null || turno == null || posizione == null) {
            return new EsitoAssenza(false, false, "Dati mancanti per segnalare l'assenza.");
        }

        // 1. Il turno non deve essere già operativo, concluso o annullato (UC-6 / FUN.13)
        if (turno.getStato() == StatoTurno.OPERATIVO
                || turno.getStato() == StatoTurno.CONCLUSO
                || turno.getStato() == StatoTurno.ANNULLATO) {
            return new EsitoAssenza(false, false, "Impossibile annullare: il turno è già " + turno.getStato());
        }

        LocalDateTime inizioTurno = LocalDateTime.of(turno.getData(), turno.getOraInizio());
        LocalDateTime riferimentoOra = (adesso != null) ? adesso : LocalDateTime.now();

        if (!inizioTurno.isAfter(riferimentoOra)) {
            return new EsitoAssenza(false, false, "Impossibile annullare un turno già iniziato.");
        }

        // 2. Verifica che il volontario sia effettivamente assegnato a quella posizione
        Utente assegnato = posizione.getUtenteAssegnato();
        if (assegnato == null || (assegnato.getIdUtente() != volontario.getIdUtente()
                && !volontario.getEmail().equals(assegnato.getEmail()))) {
            return new EsitoAssenza(false, false, "Il volontario non risulta iscritto a questa posizione.");
        }

        // 3. Libera la posizione in memoria e, se collegato al DB, aggiorna SQLite
        posizione.liberaPosizione();
        if (utenteDAO != null && posizione.getIdPosizione() > 0) {
            utenteDAO.aggiornaAssegnazionePosizione(posizione.getIdPosizione(), null, null);
        }

        if (turno.getStato() == StatoTurno.CONFERMATO && !turno.isEquipaggioConforme()) {
            turno.setStato(StatoTurno.INCOMPLETO);
        }

        // 4. Controlla se l'annullamento è ravvicinato (entro 48h -> attiva ricerca sostituti FUN.14)
        long oreMancanti = Duration.between(riferimentoOra, inizioTurno).toHours();
        boolean ravvicinato = oreMancanti <= this.sogliaOreRavvicinato;

        logger.info("Assenza registrata per {} sul turno del {} (mancano {}h, ravvicinato={})",
                volontario.getEmail(), turno.getData(), oreMancanti, ravvicinato);

        String msg = ravvicinato
                ? "Iscrizione annullata (annullamento ravvicinato entro " + sogliaOreRavvicinato + "h: ricerca sostituti avviata)."
                : "Iscrizione annullata con successo.";

        return new EsitoAssenza(true, ravvicinato, msg);
    }

    public int getSogliaOreRavvicinato() {
        return sogliaOreRavvicinato;
    }
}