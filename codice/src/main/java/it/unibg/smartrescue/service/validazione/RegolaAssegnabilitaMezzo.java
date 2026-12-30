package it.unibg.smartrescue.service.validazione;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import it.unibg.smartrescue.dao.TurnoDAO;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.Turno;

public class RegolaAssegnabilitaMezzo {

    private final TurnoDAO turnoDAO;

    public RegolaAssegnabilitaMezzo(TurnoDAO turnoDAO) {
        this.turnoDAO = turnoDAO;
    }

    public EsitoValidazione valida(Turno turno) {
        if (turno == null) {
            return EsitoValidazione.errore("Turno non valido.");
        }

        Mezzo mezzo = turno.getMezzo();
        if (mezzo == null) {
            return EsitoValidazione.errore("Nessun mezzo assegnato al turno.");
        }

        List<String> carenze = new ArrayList<>();

        // 1. Verifica stato operativo del mezzo (FUN.31)
        if (mezzo.getStato() != StatoMezzo.DISPONIBILE) {
            carenze.add("Mezzo non disponibile (stato attuale: " + mezzo.getStato() + ")");
        }

        // 2. Verifica dotazioni obbligatorie (FUN.31)
        if (!mezzo.verificaDotazioni()) {
            carenze.add("Dotazioni obbligatorie del mezzo carenti o non conformi");
        }

        // 3. Controllo sovrapposizioni orarie tramite TurnoDAO (data del turno e giorno prima per eventuali turni notturni)
        if (turnoDAO != null && turno.getData() != null) {
            List<Turno> turniDaControllare = new ArrayList<>();
            turniDaControllare.addAll(turnoDAO.findByData(turno.getData().minusDays(1)));
            turniDaControllare.addAll(turnoDAO.findByData(turno.getData()));

            if (isMezzoSovrapposto(turno, mezzo, turniDaControllare)) {
                carenze.add("Mezzo già assegnato a un altro turno nella stessa data e fascia oraria");
            }
        }

        // Restituisce l'esito negativo con l'elenco dettagliato delle carenze (FUN.21)
        if (!carenze.isEmpty()) {
            return EsitoValidazione.errore("Mezzo non assegnabile: " + String.join("; ", carenze) + ".");
        }

        return EsitoValidazione.ok();
    }

    private boolean isMezzoSovrapposto(Turno nuovoTurno, Mezzo mezzoTarget, List<Turno> turniEsistenti) {
        if (nuovoTurno.getOraInizio() == null || nuovoTurno.getOraFine() == null) {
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
            if (esistente.getMezzo() == null || !esistente.getMezzo().equals(mezzoTarget)) {
                continue;
            }
            if (esistente.getData() == null || esistente.getOraInizio() == null || esistente.getOraFine() == null) {
                continue;
            }

            LocalDateTime inizioEsistente = LocalDateTime.of(esistente.getData(), esistente.getOraInizio());
            LocalDateTime fineEsistente = esistente.getOraFine().isBefore(esistente.getOraInizio())
                    ? LocalDateTime.of(esistente.getData().plusDays(1), esistente.getOraFine())
                    : LocalDateTime.of(esistente.getData(), esistente.getOraFine());

            if (inizioNuovo.isBefore(fineEsistente) && inizioEsistente.isBefore(fineNuovo)) {
                return true;
            }
        }
        return false;
    }
}