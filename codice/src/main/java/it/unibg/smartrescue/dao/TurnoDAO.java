package it.unibg.smartrescue.dao;
import java.time.*;
import java.util.List;
import it.unibg.smartrescue.model.Turno;

public interface TurnoDAO {
	
	
	/* Serve ad aggiornare lo stato del turno e le relative assegnazioni alle posizioni
	 * nel database
	 */
	void aggiorna(Turno turno);
	
	/**
	 * Restituisce tutti i turni presenti in una determinata data
	 * 
	 */
	List<Turno> findByData(LocalDate data);
	
	/**
	 * Restituisce i turni di un volontario a cui risulta essere iscritto
	 */
	List<Turno> findByVolontario(int idVolontario);
	
	/**
     * Recupera tutti i turni di un intero mese con relative posizioni, area e mezzo (per calendario a semafori #95).
     */
	/**
	 * Recupera tutti i turni di un intero mese con relative posizioni, area e mezzo (per calendario a semafori #95).
	 */
	default List<Turno> findByMeseConDettagli(YearMonth mese) {
	    return List.of();
	}
}
