package it.unibg.smartrescue.service.validazione;

import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;

/**
 * Interfaccia del Pattern Strategy (GoF) per le regole di validazione turni.
 */

public interface RegolaValidazioneStrategy {
	/**
     * Valida l'idoneità del volontario per la posizione nel turno.
     * 
     * @param volontario il volontario che richiede l'iscrizione
     * @param posizione  la posizione all'interno dell'equipaggio
     * @param turno      il turno da svolgere
     * @return EsitoValidazione con esito positivo o motivo del blocco
     */
	EsitoValidazione valida(Utente volontario, Turno turno, PosizioneTurno posizione);
}
