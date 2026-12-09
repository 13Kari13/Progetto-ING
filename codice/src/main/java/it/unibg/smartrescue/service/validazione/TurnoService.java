package it.unibg.smartrescue.service.validazione;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import it.unibg.smartrescue.service.validazione.RegolaQualificheScadenzeStrategy;
import it.unibg.smartrescue.service.validazione.RegolaRiposoMinimo;
import it.unibg.smartrescue.service.validazione.RegolaValidazioneStrategy;

public class TurnoService {

    private final List<RegolaValidazioneStrategy> regoleValidazione;

    /**
     * Costruttore di default: carica le regole di validazione standard (qualifiche/scadenze e riposo 8h).
     */
    public TurnoService() {
        this.regoleValidazione = new ArrayList<>();
        this.regoleValidazione.add(new RegolaQualificheScadenzeStrategy());
        this.regoleValidazione.add(new RegolaRiposoMinimo());
    }

    /**
     * Costruttore con iniezione delle regole (utile per test o soglie di riposo configurabili).
     */
    public TurnoService(List<RegolaValidazioneStrategy> regoleValidazione) {
        this.regoleValidazione = regoleValidazione != null ? regoleValidazione : new ArrayList<>();
    }

    /**
     * Sub-issue #83: Iscrizione solo se compatibile con la posizione e con tutte le regole attive.
     */
    public EsitoValidazione iscriviVolontario(Utente volontario, Turno turno, PosizioneTurno posizione) {
        if (volontario == null || turno == null || posizione == null) {
            return EsitoValidazione.errore("Uno dei campi risulta essere nullo.");
        }

        if (posizione.getUtenteAssegnato() != null) {
            return EsitoValidazione.errore("La posizione selezionata è già occupata.");
        }

        // Esegue tutte le Strategy di validazione (qualifiche, scadenze, riposo minimo)
        for (RegolaValidazioneStrategy regola : regoleValidazione) {
            EsitoValidazione esito = regola.valida(volontario, turno, posizione);
            if (!esito.isValido()) {
                return esito;
            }
        }

        // Tutte le regole superate: assegna il volontario alla posizione
        posizione.assegnaVolontario(volontario);
        return EsitoValidazione.ok();
    }

    /**
     * Sub-issue #85: Conferma bloccata se il mezzo non è assegnabile (stato, dotazioni o sovrapposizione turni).
     */
    public EsitoValidazione confermaTurno(Turno turno, List<Turno> turniEsistentiDelMezzo) {
        if (turno == null) {
            return EsitoValidazione.errore("Turno non valido.");
        }

        Mezzo mezzo = turno.getMezzo();
        if (mezzo == null) {
            return EsitoValidazione.errore("Impossibile confermare il turno: nessun mezzo assegnato.");
        }

        // 1. Verifica stato DISPONIBILE e dotazioni valide (FUN.31)
        if (!mezzo.isDisponibile(turno.getData(), turno.getOraInizio(), turno.getOraFine())) {
            return EsitoValidazione.errore("Conferma bloccata: il mezzo non è disponibile o ha dotazioni carenti.");
        }

        // 2. Verifica che il mezzo non sia già impegnato in un altro turno sovrapposto
        if (isMezzoSovrapposto(turno, turniEsistentiDelMezzo)) {
            return EsitoValidazione.errore("Conferma bloccata: il mezzo è già assegnato a un altro turno nella stessa fascia oraria.");
        }

        turno.setStato(StatoTurno.CONFERMATO);
        return EsitoValidazione.ok();
    }
    
    /**
     * Controlla se esistono sovrapposizioni temporali (inclusi turni notturni a cavallo della mezzanotte).
     */
    private boolean isMezzoSovrapposto(Turno nuovoTurno, List<Turno> turniEsistenti) {
        if (turniEsistenti == null || turniEsistenti.isEmpty()
                || nuovoTurno.getData() == null || nuovoTurno.getOraInizio() == null || nuovoTurno.getOraFine() == null) {
            return false;
        }

        LocalDateTime inizioNuovo = LocalDateTime.of(nuovoTurno.getData(), nuovoTurno.getOraInizio());
        LocalDateTime fineNuovo = nuovoTurno.getOraFine().isBefore(nuovoTurno.getOraInizio())
                ? LocalDateTime.of(nuovoTurno.getData().plusDays(1), nuovoTurno.getOraFine())
                : LocalDateTime.of(nuovoTurno.getData(), nuovoTurno.getOraFine());

        for (Turno esistente : turniEsistenti) {
            if (esistente == null || esistente.equals(nuovoTurno) || esistente.getStato() == StatoTurno.ANNULLATO) {
                continue;
            }
            if (esistente.getData() == null || esistente.getOraInizio() == null || esistente.getOraFine() == null) {
                continue;
            }

            LocalDateTime inizioEsistente = LocalDateTime.of(esistente.getData(), esistente.getOraInizio());
            LocalDateTime fineEsistente = esistente.getOraFine().isBefore(esistente.getOraInizio())
                    ? LocalDateTime.of(esistente.getData().plusDays(1), esistente.getOraFine())
                    : LocalDateTime.of(esistente.getData(), esistente.getOraFine());

            // Due intervalli [inizioA, fineA) e [inizioB, fineB) si sovrappongono se inizioA < fineB && inizioB < fineA
            if (inizioNuovo.isBefore(fineEsistente) && inizioEsistente.isBefore(fineNuovo)) {
                return true;
            }
        }
        return false;
    }
}