package it.unibg.smartrescue.service;

import it.unibg.smartrescue.dao.MezzoDAO;
import it.unibg.smartrescue.model.Dotazione;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.StatoMezzo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Servizio per la gestione della flotta mezzi e la simulazione su richiesta
 * dei parametri telemetrici di bordo (FUN.34, UC-24, UC-25 - Sub-issue #87).
 */
public class MezzoService {

    private static final Logger logger = LogManager.getLogger(MezzoService.class);
    private final MezzoDAO mezzoDAO;

    public MezzoService() {
        this(null);
    }

    public MezzoService(MezzoDAO mezzoDAO) {
        this.mezzoDAO = mezzoDAO;
    }

    /**
     * Aggiorna i parametri simulati del mezzo su richiesta e restituisce la lista
     * delle eventuali dotazioni carenti o non operative.
     *
     * @param mezzo il mezzo da ispezionare
     * @return lista delle dotazioni risultate carenti/non operative (vuota se tutto OK)
     */
    public List<Dotazione> simulaEVerificaDotazioni(Mezzo mezzo) {
        List<Dotazione> carenti = new ArrayList<>();
        if (mezzo == null) {
            return carenti;
        }

        mezzo.simulaParametriSuRichiesta();
        logger.info("Simulazione parametri IoT eseguita su richiesta per mezzo {}", mezzo.getTarga());

        if (mezzo.getDotazioni() != null) {
            for (Dotazione d : mezzo.getDotazioni()) {
                if (d != null && !d.isConforme()) {
                    carenti.add(d);
                    logger.warn("Dotazione carente su mezzo {}: {} ({} {})",
                            mezzo.getTarga(), d.getNome(), d.getValoreAttuale(), d.getUnitaMisura());
                }
            }
        }
        return carenti;
    }

    /**
     * Cambia lo stato operativo di un mezzo (FUN.30).
     */
    public void impostaStatoMezzo(Mezzo mezzo, StatoMezzo nuovoStato) {
        if (mezzo == null || nuovoStato == null) {
            throw new IllegalArgumentException("Mezzo e nuovo stato sono obbligatori.");
        }
        mezzo.cambiaStato(nuovoStato);
        if (mezzoDAO != null && mezzo.getIdMezzo() > 0) {
            mezzoDAO.aggiornaStato(mezzo.getIdMezzo(), nuovoStato.name()); // <-- Controlla che ci sia!
        }
        logger.info("Stato del mezzo {} aggiornato a {}", mezzo.getTarga(), nuovoStato);
    }
}
