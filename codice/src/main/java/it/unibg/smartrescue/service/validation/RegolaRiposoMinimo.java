package it.unibg.smartrescue.service.validation;

import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Verifica il rispetto delle 8 ore minime di riposo (DOM.1).
 */
public class RegolaRiposoMinimo implements RegolaValidazione {

    private static final int ORE_RIPOSO_MINIMO = 8;
    private final LocalDateTime fineUltimoTurno;

    /**
     * Costruttore per testare o verificare il riposo dato l'ultimo turno svolto.
     * @param fineUltimoTurno data e ora di fine del precedente turno svolto dal volontario
     */
    public RegolaRiposoMinimo(LocalDateTime fineUltimoTurno) {
        this.fineUltimoTurno = fineUltimoTurno;
    }

    @Override
    public EsitoValidazione valida(Utente volontario, PosizioneTurno posizione, Turno turno) {
        if (fineUltimoTurno == null || turno == null || turno.getData() == null || turno.getOraInizio() == null) {
            // Se non c'è un turno precedente registrato, il riposo è rispettato
            return EsitoValidazione.ok();
        }

        LocalDateTime inizioNuovoTurno = LocalDateTime.of(turno.getData(), turno.getOraInizio());
        Duration intervallo = Duration.between(fineUltimoTurno, inizioNuovoTurno);

        if (intervallo.isNegative() || intervallo.toMinutes() < (ORE_RIPOSO_MINIMO * 60)) {
            long minutiMancanti = (ORE_RIPOSO_MINIMO * 60) - intervallo.toMinutes();
            long oreMancanti = minutiMancanti / 60;
            long minutiRestanti = minutiMancanti % 60;

            String errore = String.format(
                "Riposo minimo insufficiente (DOM.1): richiesto intervallo di almeno 8 ore. Mancano %d ore e %d minuti.",
                oreMancanti, minutiRestanti
            );
            return EsitoValidazione.errore(errore);
        }

        return EsitoValidazione.ok();
    }
}