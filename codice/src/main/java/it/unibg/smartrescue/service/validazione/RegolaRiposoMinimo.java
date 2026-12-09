package it.unibg.smartrescue.service.validazione;

import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Strategia di validazione: verifica il riposo minimo tra turni consecutivi.
 * Rispetta la regola DOM.1 e permette la configurabilità della soglia oraria (DOM.7).
 */
public class RegolaRiposoMinimo implements RegolaValidazioneStrategy {

    public static final int SOGLIA_DEFAULT_ORE = 8;

    private final LocalDateTime fineUltimoTurno;
    private final int oreRiposoRichieste;

    /**
     * Costruttore standard con soglia predefinita a 8 ore (DOM.1).
     */
    public RegolaRiposoMinimo(LocalDateTime fineUltimoTurno) {
        this(fineUltimoTurno, SOGLIA_DEFAULT_ORE);
    }

    /**
     * Costruttore flessibile con soglia configurabile (DOM.7).
     * @param fineUltimoTurno data e ora di fine del turno precedente
     * @param oreRiposoRichieste numero di ore minime di riposo richieste
     */
    public RegolaRiposoMinimo(LocalDateTime fineUltimoTurno, int oreRiposoRichieste) {
        this.fineUltimoTurno = fineUltimoTurno;
        this.oreRiposoRichieste = oreRiposoRichieste > 0 ? oreRiposoRichieste : SOGLIA_DEFAULT_ORE;
    }


	public RegolaRiposoMinimo() {
		this.fineUltimoTurno = null;
		this.oreRiposoRichieste = 0;
		// TODO Auto-generated constructor stub
	}

	@Override
    public EsitoValidazione valida(Utente volontario, Turno turno, PosizioneTurno posizione) {
        if (fineUltimoTurno == null || turno == null || turno.getData() == null || turno.getOraInizio() == null) {
            return EsitoValidazione.ok();
        }

        LocalDateTime inizioNuovoTurno = LocalDateTime.of(turno.getData(), turno.getOraInizio());
        Duration intervallo = Duration.between(fineUltimoTurno, inizioNuovoTurno);

        long minutiRichiesti = (long) this.oreRiposoRichieste * 60;

        if (intervallo.isNegative() || intervallo.toMinutes() < minutiRichiesti) {
            long minutiMancanti = minutiRichiesti - intervallo.toMinutes();
            long oreMancanti = minutiMancanti / 60;
            long minutiRestanti = minutiMancanti % 60;

            String errore = String.format(
                "Riposo minimo insufficiente (DOM.1): richiesto intervallo di almeno %d ore. Mancano %d ore e %d minuti.",
                this.oreRiposoRichieste, oreMancanti, minutiRestanti
            );
            return EsitoValidazione.errore(errore);
        }

        return EsitoValidazione.ok();
    }

    public int getOreRiposoRichieste() {
        return oreRiposoRichieste;
    }
}