package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.AreaServizio;
import java.util.List;

/**
 * Interfaccia DAO per la lettura delle aree di servizio raggruppate per categoria (FUN.6, #98).
 */
public interface AreaServizioDAO {
    List<AreaServizio> trovaTutte();
}