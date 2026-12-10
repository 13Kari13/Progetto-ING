package it.unibg.smartrescue.service;

import it.unibg.smartrescue.dao.NotificaDAO;
import it.unibg.smartrescue.dao.NotificaDAOImpl;
import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.QualificaDAOImpl;
import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.model.Notifica;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.TipoNotifica;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import it.unibg.smartrescue.service.validazione.RegolaQualificheScadenzeStrategy;
import it.unibg.smartrescue.service.validazione.RegolaRiposoMinimo;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Servizio Smart Dispatch per la ricerca automatica dei sostituti idonei (FUN.24 - #90)
 * e la relativa assegnazione con notifica da parte del Capoturno (FUN.25, FUN.26 - #92).
 */
public class SmartDispatchService {

    private static final Logger logger = LogManager.getLogger(SmartDispatchService.class);

    private final UtenteDAO utenteDAO;
    private final QualificaDAO qualificaDAO;
    private final NotificaDAO notificaDAO;
    private final RegolaQualificheScadenzeStrategy regolaQualifiche;

    /**
     * Costruttore predefinito con i DAO SQLite standard.
     */
    public SmartDispatchService() {
        this(new UtenteDAOImpl(), new QualificaDAOImpl(), new NotificaDAOImpl());
    }

    /**
     * Costruttore con iniezione dei DAO.
     *
     * @param utenteDAO DAO utenti
     * @param qualificaDAO DAO qualifiche
     * @param notificaDAO DAO notifiche
     */
    public SmartDispatchService(UtenteDAO utenteDAO, QualificaDAO qualificaDAO, NotificaDAO notificaDAO) {
        this.utenteDAO = utenteDAO;
        this.qualificaDAO = qualificaDAO;
        this.notificaDAO = notificaDAO;
        this.regolaQualifiche = new RegolaQualificheScadenzeStrategy();
    }

    /**
     * Cerca tutti i volontari attivi idonei e disponibili a ricoprire una posizione scoperta (FUN.24).
     * Verifica assenza di turni sovrapposti, validita delle qualifiche e riposo minimo di 8 ore.
     *
     * @param turno turno contenente la posizione scoperta
     * @param posizione posizione da coprire
     * @return lista dei candidati idonei
     */
    public List<Utente> cercaSostitutiIdonei(Turno turno, PosizioneTurno posizione) {
        List<Utente> candidatiIdonei = new ArrayList<>();
        if (turno == null || posizione == null || turno.getData() == null
                || turno.getOraInizio() == null || turno.getOraFine() == null) {
            return candidatiIdonei;
        }
        if (!posizione.isLibera()) {
            logger.warn("Posizione {} gia occupata: nessuna ricerca sostituti necessaria.", posizione.getNomeRuolo());
            return candidatiIdonei;
        }

        List<Utente> tuttiUtenti = utenteDAO.trovaTutti();
        for (Utente u : tuttiUtenti) {
            if (isCandidatoIdoneo(u, turno, posizione)) {
                candidatiIdonei.add(u);
            }
        }

        logger.info("Smart Dispatch per turno {} ({}): trovati {} sostituti idonei.",
                turno.getData(), posizione.getNomeRuolo(), candidatiIdonei.size());
        return candidatiIdonei;
    }

    /**
     * Assegna un sostituto alla posizione scoperta, aggiorna il DB e invia una notifica (FUN.25, FUN.26).
     *
     * @param turno turno interessato
     * @param posizione posizione scoperta
     * @param sostituto volontario scelto dal Capoturno
     * @return true se l'assegnazione e riuscita, false altrimenti
     */
    public boolean assegnaSostituto(Turno turno, PosizioneTurno posizione, Utente sostituto) {
        if (turno == null || posizione == null || sostituto == null || !posizione.isLibera()) {
            return false;
        }
        if (!isCandidatoIdoneo(sostituto, turno, posizione)) {
            logger.warn("Assegnazione sostituto rifiutata: {} non soddisfa i requisiti.", sostituto.getEmail());
            return false;
        }

        posizione.setTurno(turno);
        posizione.assegnaVolontario(sostituto);
        if (posizione.isLibera()) {
            return false;
        }

        if (posizione.getIdPosizione() > 0 && sostituto.getIdUtente() > 0) {
            utenteDAO.aggiornaAssegnazionePosizione(
                    posizione.getIdPosizione(),
                    sostituto.getIdUtente(),
                    posizione.getDataAssegnazione()
            );
        }

        String nomeRuolo = (posizione.getNomeRuolo() != null) ? posizione.getNomeRuolo() : "turno";
        String msg = String.format("Sei stato assegnato come sostituto per il ruolo %s in data %s (%s-%s).",
                nomeRuolo, turno.getData(), turno.getOraInizio(), turno.getOraFine());
        Notifica notifica = new Notifica(TipoNotifica.SOSTITUZIONE, msg, LocalDateTime.now());
        if (sostituto.getIdUtente() > 0) {
            Integer idTurno = (turno.getIdTurno() > 0) ? turno.getIdTurno() : null;
            notificaDAO.salva(notifica, sostituto.getIdUtente(), idTurno);
        }

        logger.info("Sostituto {} assegnato al ruolo {} per il turno del {}",
                sostituto.getEmail(), nomeRuolo, turno.getData());
        return true;
    }

    /**
     * Versione con controllo autorizzazione Capoturno (FUN.2, FUN.25).
     *
     * @param capoturno utente che esegue l'operazione
     * @param turno turno interessato
     * @param posizione posizione scoperta
     * @param sostituto volontario da assegnare
     * @return true se autorizzato e assegnazione completata
     */
    public boolean assegnaSostituto(Utente capoturno, Turno turno, PosizioneTurno posizione, Utente sostituto) {
        if (capoturno == null || !capoturno.isAttivo() || capoturno.getRuolo() != RuoloUtente.CAPOTURNO) {
            logger.warn("Tentativo non autorizzato di assegnare un sostituto.");
            return false;
        }
        return assegnaSostituto(turno, posizione, sostituto);
    }

    private boolean isCandidatoIdoneo(Utente u, Turno turno, PosizioneTurno posizione) {
        if (u == null || !u.isAttivo()) {
            return false;
        }
        // Solo Volontari e Capoturno svolgono turni operativi (l'Amministratore non eredita le funzioni)
        if (u.getRuolo() != RuoloUtente.VOLONTARIO && u.getRuolo() != RuoloUtente.CAPOTURNO) {
            return false;
        }

        if (u.getIdUtente() > 0 && (u.getQualifiche() == null || u.getQualifiche().isEmpty())) {
            u.setQualifiche(qualificaDAO.trovaQualifichePerUtente(u.getIdUtente()));
        }
        if (u.getIdUtente() > 0 && (u.getTurni() == null || u.getTurni().isEmpty())) {
            u.setTurni(utenteDAO.trovaTurniPerUtente(u.getIdUtente()));
        }

        EsitoValidazione esitoQualifiche = regolaQualifiche.valida(u, turno, posizione);
        if (!esitoQualifiche.isValido()) {
            return false;
        }

        return rispettaDisponibilitaERiposo(u, turno, posizione);
    }

    private boolean rispettaDisponibilitaERiposo(Utente u, Turno nuovoTurno, PosizioneTurno posizione) {
        if (u.getTurni() == null || u.getTurni().isEmpty()) {
            return true;
        }

        LocalDateTime inizioNuovo = LocalDateTime.of(nuovoTurno.getData(), nuovoTurno.getOraInizio());
        LocalDateTime fineNuovo = calcolaFine(nuovoTurno);

        LocalDateTime fineTurnoPrecedentePiuVicino = null;

        for (Turno esistente : u.getTurni()) {
            if (esistente.getStato() == StatoTurno.ANNULLATO
                    || esistente.getData() == null
                    || esistente.getOraInizio() == null
                    || esistente.getOraFine() == null) {
                continue;
            }

            LocalDateTime inizioEsistente = LocalDateTime.of(esistente.getData(), esistente.getOraInizio());
            LocalDateTime fineEsistente = calcolaFine(esistente);

            // 1. Esclude sovrapposizioni dirette nella stessa fascia oraria
            if (inizioNuovo.isBefore(fineEsistente) && fineNuovo.isAfter(inizioEsistente)) {
                return false;
            }

            // 2. Tiene traccia del turno precedente piu vicino per applicare RegolaRiposoMinimo (WP8)
            if (!fineEsistente.isAfter(inizioNuovo)) {
                if (fineTurnoPrecedentePiuVicino == null || fineEsistente.isAfter(fineTurnoPrecedentePiuVicino)) {
                    fineTurnoPrecedentePiuVicino = fineEsistente;
                }
            }

            // 3. Controlla anche che tra la fine del nuovo turno e un eventuale turno successivo ci siano >= 8h
            if (!inizioEsistente.isBefore(fineNuovo)) {
                long minutiPrimaSuccessivo = Duration.between(fineNuovo, inizioEsistente).toMinutes();
                if (minutiPrimaSuccessivo < (long) RegolaRiposoMinimo.SOGLIA_DEFAULT_ORE * 60) {
                    return false;
                }
            }
        }

        if (fineTurnoPrecedentePiuVicino != null) {
            RegolaRiposoMinimo regolaRiposo = new RegolaRiposoMinimo(fineTurnoPrecedentePiuVicino);
            return regolaRiposo.valida(u, nuovoTurno, posizione).isValido();
        }

        return true;
    }

    private LocalDateTime calcolaFine(Turno t) {
        LocalDateTime fine = LocalDateTime.of(t.getData(), t.getOraFine());
        if (!t.getOraFine().isAfter(t.getOraInizio())) {
            fine = fine.plusDays(1);
        }
        return fine;
    }
}