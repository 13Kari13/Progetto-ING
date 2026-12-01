package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.Qualifica;
import it.unibg.smartrescue.model.UtenteQualifica;
import java.util.List;

/**
 * Interfaccia DAO per la gestione del catalogo qualifiche CRI
 * e dell'associazione delle qualifiche ai singoli volontari.
 */
public interface QualificaDAO {

    /**
     * Salva o aggiorna una qualifica nel catalogo.
     *
     * @param qualifica qualifica da salvare
     */
    void salva(Qualifica qualifica);

    /**
     * Cerca una qualifica nel catalogo tramite il suo codice (es. "BLSD").
     *
     * @param codice codice univoco della qualifica
     * @return la Qualifica trovata oppure null se inesistente
     */
    Qualifica trovaPerCodice(String codice);

    /**
     * Restituisce tutte le qualifiche presenti nel catalogo.
     *
     * @return lista completa delle qualifiche
     */
    List<Qualifica> trovaTutte();

    /**
     * Associa una qualifica (con data di rilascio e scadenza) a un utente.
     *
     * @param utenteQualifica associazione utente-qualifica da salvare
     */
    void assegnaQualificaUtente(UtenteQualifica utenteQualifica);

    /**
     * Recupera tutte le qualifiche possedute da un determinato utente.
     *
     * @param idUtente identificativo dell'utente
     * @return lista delle qualifiche possedute dall'utente
     */
    List<UtenteQualifica> trovaQualifichePerUtente(int idUtente);
}