package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.Mezzo;
import java.util.List;

/**
 * Interfaccia DAO: applica l'Information Hiding nascondendo completamente
 * i dettagli delle query SQL e della tecnologia di persistenza SQLite.
 */
public interface MezzoDAO {

    void salva(Mezzo mezzo);

    Mezzo trovaPerId(int idMezzo);

    List<Mezzo> trovaTutti();

    void aggiornaStato(int idMezzo, String nuovoStato);
}