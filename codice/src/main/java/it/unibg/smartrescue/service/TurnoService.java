package it.unibg.smartrescue.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import it.unibg.smartrescue.dao.TurnoDAO;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import it.unibg.smartrescue.service.validazione.RegolaAssegnabilitaMezzo;
import it.unibg.smartrescue.service.validazione.RegolaQualificheScadenzeStrategy;
import it.unibg.smartrescue.service.validazione.RegolaRiposoMinimo;
import it.unibg.smartrescue.service.validazione.RegolaValidazioneStrategy;

public class TurnoService {

    private final TurnoDAO turnoDAO;
    private final List<RegolaValidazioneStrategy> regoleBase;
    private final RegolaAssegnabilitaMezzo regolaMezzo;
    private final int oreRiposoMinimo;

    public TurnoService(TurnoDAO turnoDAO) {
        this(turnoDAO, RegolaRiposoMinimo.SOGLIA_DEFAULT_ORE);
    }

    public TurnoService(TurnoDAO turnoDAO, int oreRiposoMinimo) {
        this.turnoDAO = turnoDAO;
        this.oreRiposoMinimo = oreRiposoMinimo > 0 ? oreRiposoMinimo : RegolaRiposoMinimo.SOGLIA_DEFAULT_ORE;
        this.regoleBase = new ArrayList<>();
        this.regoleBase.add(new RegolaQualificheScadenzeStrategy());
        this.regolaMezzo = new RegolaAssegnabilitaMezzo(turnoDAO);
    }

    public EsitoValidazione iscriviVolontario(Utente volontario, Turno turno, PosizioneTurno posizione) {
        if (volontario == null || turno == null || posizione == null) {
            return EsitoValidazione.errore("Uno dei campi risulta essere nullo.");
        }

        if (posizione.getUtenteAssegnato() != null) {
            return EsitoValidazione.errore("La posizione selezionata è già occupata.");
        }

        LocalDateTime fineUltimoTurno = trovaFineUltimoTurno(volontario, turno);

        List<RegolaValidazioneStrategy> regole = new ArrayList<>(regoleBase);
        regole.add(new RegolaRiposoMinimo(fineUltimoTurno, oreRiposoMinimo));

        for (RegolaValidazioneStrategy regola : regole) {
            EsitoValidazione esito = regola.valida(volontario, turno, posizione);
            if (!esito.isValido()) {
                return esito;
            }
        }

        posizione.assegnaVolontario(volontario);
        aggiornaCoperturaTurno(turno);
        if (turnoDAO != null) {
            turnoDAO.aggiorna(turno);
        }

        return EsitoValidazione.ok();
    }

    public EsitoValidazione confermaTurno(Turno turno) {
        if (turno == null) {
            return EsitoValidazione.errore("Turno non valido.");
        }

        if (turno.getMezzo() != null) {
            EsitoValidazione esitoMezzo = regolaMezzo.valida(turno);
            if (!esitoMezzo.isValido()) {
                return esitoMezzo;
            }
        }

        turno.setStato(StatoTurno.CONFERMATO);
        if (turnoDAO != null) {
            turnoDAO.aggiorna(turno);
        }

        return EsitoValidazione.ok();
    }
    
    /**
     * Sub-issue #84: Conferma del turno e dell'equipaggio da parte del Capoturno (FUN.2, FUN.19, FUN.20, FUN.21).
     */
    public EsitoValidazione confermaTurno(Utente capoturno, Turno turno) {
        if (capoturno == null || !capoturno.isAttivo() || capoturno.getRuolo() != it.unibg.smartrescue.model.RuoloUtente.CAPOTURNO) {
            return EsitoValidazione.errore("Operazione non consentita: solo un Capoturno attivo può confermare il turno.");
        }
        if (turno == null) {
            return EsitoValidazione.errore("Turno non valido.");
        }
        if (turno.getStato() != StatoTurno.INCOMPLETO) {
            return EsitoValidazione.errore("Impossibile confermare: il turno è in stato " + turno.getStato() + ".");
        }
        if (!turno.isEquipaggioConforme()) {
            return EsitoValidazione.errore("Conferma bloccata (FUN.21): equipaggio incompleto, ci sono posizioni obbligatorie scoperte.");
        }
        return confermaTurno(turno);
    }

    private void aggiornaCoperturaTurno(Turno turno) {
        // Verifica la conformità dell'equipaggio; lo stato passa a CONFERMATO al momento della confermaTurno
        if (turno.isEquipaggioConforme() && turno.getStato() == StatoTurno.INCOMPLETO) {
            turno.setStato(StatoTurno.INCOMPLETO);
        }
    }

    private LocalDateTime trovaFineUltimoTurno(Utente volontario, Turno nuovoTurno) {
        if (turnoDAO == null || volontario == null || nuovoTurno == null
                || nuovoTurno.getData() == null || nuovoTurno.getOraInizio() == null) {
            return null;
        }

        List<Turno> turniVolontario = turnoDAO.findByVolontario(volontario.getIdUtente());
        if (turniVolontario == null) {
            return null;
        }

        LocalDateTime inizioNuovo = LocalDateTime.of(nuovoTurno.getData(), nuovoTurno.getOraInizio());
        LocalDateTime ultimaFine = null;

        for (Turno t : turniVolontario) {
            if (t == null || t.equals(nuovoTurno) || t.getStato() == StatoTurno.ANNULLATO
                    || t.getData() == null || t.getOraInizio() == null || t.getOraFine() == null) {
                continue;
            }
            LocalDateTime fineT = t.getOraFine().isBefore(t.getOraInizio())
                    ? LocalDateTime.of(t.getData().plusDays(1), t.getOraFine())
                    : LocalDateTime.of(t.getData(), t.getOraFine());

            if (!fineT.isAfter(inizioNuovo) && (ultimaFine == null || fineT.isAfter(ultimaFine))) {
                ultimaFine = fineT;
            }
        }
        return ultimaFine;
    }
}