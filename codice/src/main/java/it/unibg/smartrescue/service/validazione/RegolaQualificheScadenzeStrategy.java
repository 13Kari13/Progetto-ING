package it.unibg.smartrescue.service.validazione;

import java.time.LocalDate;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.model.UtenteQualifica;

public class RegolaQualificheScadenzeStrategy implements RegolaValidazioneStrategy {

    @Override
    public EsitoValidazione valida(Utente volontario, Turno turno, PosizioneTurno posizione) {
        if (volontario == null || turno == null || posizione == null) {
            return EsitoValidazione.errore("Dati mancanti per verificare le qualifiche (utente, turno o posizione nulli).");
        }

        boolean requisitiOk = posizione.verificaRequisiti(volontario, turno.getData());

        if (!requisitiOk) {
            return EsitoValidazione.errore(
                "Requisiti non soddisfatti (DOM.2): qualifica o patente obbligatoria mancante o scaduta alla data del turno (" + turno.getData() + ")."
            );
        }

        return EsitoValidazione.ok();
    }

    /**
     * Metodo di supporto per verificare la singola scadenza di una qualifica/patente.
     * È valida se non ha scadenza (null) oppure se non scade prima della data del turno.
     */
    public boolean isQualificaValidaAllaData(UtenteQualifica uq, LocalDate dataTurno) {
        if (uq == null || dataTurno == null) {
            return false;
        }
        return uq.isValidaAllaData(dataTurno);
    }
}