package it.unibg.smartrescue.service.validazione;

import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;

/**
 * Interfaccia del Pattern Strategy (GoF) per le regole di validazione turni.
 */
public interface RegolaValidazione {

    /**
     * Valida l'idoneità del volontario per la posizione nel turno.
     * 
     * @param volontario il volontario che richiede l'iscrizione
     * @param posizione  la posizione all'interno dell'equipaggio
     * @param turno      il turno da svolgere
     * @return EsitoValidazione con esito positivo o motivo del blocco
     */
    EsitoValidazione valida(Utente volontario, PosizioneTurno posizione, Turno turno);
}