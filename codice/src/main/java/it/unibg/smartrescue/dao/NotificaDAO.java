package it.unibg.smartrescue.dao;

import it.unibg.smartrescue.model.Notifica;
import java.util.List;

/**
 * Interfaccia DAO per la persistenza delle notifiche destinate agli utenti su SQLite.
 */
public interface NotificaDAO {

    /**
     * Salva una nuova notifica per un destinatario (eventualmente collegata a un turno).
     *
     * @param notifica oggetto Notifica da salvare
     * @param idDestinatario id dell'utente destinatario
     * @param idTurno id del turno collegato (puo essere null)
     */
    void salva(Notifica notifica, int idDestinatario, Integer idTurno);

    /**
     * Restituisce tutte le notifiche ricevute da un determinato utente, dalla piu recente.
     *
     * @param idDestinatario id dell'utente
     * @return lista delle notifiche dell'utente
     */
    List<Notifica> trovaPerDestinatario(int idDestinatario);

    /**
     * Segna una notifica come letta nel database.
     *
     * @param idNotifica identificativo della notifica
     */
    void segnaComeLetta(int idNotifica);
}