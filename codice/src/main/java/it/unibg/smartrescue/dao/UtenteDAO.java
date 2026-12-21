package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.Turno;
import java.time.LocalDate;
import it.unibg.smartrescue.model.Utente;
import java.util.List;

/**
 * Interfaccia DAO per la gestione della persistenza degli utenti (volontari, capoturno, amministratori).
 * Applica l'Information Hiding nascondendo le query SQL su SQLite.
 */
public interface UtenteDAO {

    /**
     * Registra un nuovo utente nel database e valorizza il suo idUtente generato.
     *
     * @param utente oggetto Utente da salvare
     */
    void salva(Utente utente);

    /**
     * Cerca un utente tramite il suo identificativo univoco.
     *
     * @param idUtente identificativo dell'utente
     * @return l'Utente trovato oppure null se inesistente
     */
    Utente trovaPerId(int idUtente);

    /**
     * Cerca un utente tramite indirizzo email (utilizzato per login/autenticazione).
     *
     * @param email email dell'utente
     * @return l'Utente trovato oppure null se inesistente
     */
    Utente trovaPerEmail(String email);

    /**
     * Restituisce l'elenco completo degli utenti registrati.
     *
     * @return lista di tutti gli utenti
     */
    List<Utente> trovaTutti();

    /**
     * Elimina un utente dal database tramite il suo id.
     *
     * @param idUtente identificativo dell'utente da rimuovere
     */
    void elimina(int idUtente);

    /**
     * Recupera tutti i turni a cui l'utente e attualmente assegnato.
     *
     * @param idUtente identificativo dell'utente
     * @return lista dei turni dell'utente
     */
    List<Turno> trovaTurniPerUtente(int idUtente);

    /**
     * Aggiorna l'assegnazione di un volontario su una posizione di un turno nel DB.
     *
     * @param idPosizione identificativo della posizione
     * @param idVolontario id del volontario assegnato (null per liberare)
     * @param dataAssegnazione data dell'assegnazione (null per liberare)
     */
    void aggiornaAssegnazionePosizione(int idPosizione, Integer idVolontario, LocalDate dataAssegnazione);
}