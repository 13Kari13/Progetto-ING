package it.unibg.smartrescue.service.validazione;

import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;

public interface RegolaValidazioneStrategy {
	boolean valida(Utente volontario, Turno turno, PosizioneTurno posizione);
}
