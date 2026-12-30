package it.unibg.smartrescue.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Entità di dominio Mezzo.
 * Gestisce lo stato operativo della flotta e le dotazioni sanitarie di bordo.
 */
public class Mezzo {

    private int idMezzo;
    private String targa;
    private String modello;
    private TipoMezzo tipo;
    private StatoMezzo stato;
    private LocalDate prossimaManutenzione;
    private List<Dotazione> dotazioni = new ArrayList<>();

    // Costruttore vuoto
    public Mezzo() {
    }

    // Costruttore SENZA ID (usato per registrare nuovi mezzi prima dell'inserimento nel DB)
    public Mezzo(String targa, String modello, TipoMezzo tipo, StatoMezzo stato, LocalDate prossimaManutenzione) {
        this.targa = Objects.requireNonNull(targa, "La targa non può essere nulla");
        this.modello = modello;
        this.tipo = tipo;
        this.stato = stato != null ? stato : StatoMezzo.DISPONIBILE;
        this.prossimaManutenzione = prossimaManutenzione;
    }

    // Costruttore CON ID (usato dal DAO quando recupera un mezzo esistente da SQLite)
    public Mezzo(int idMezzo, String targa, String modello, TipoMezzo tipo, StatoMezzo stato, LocalDate prossimaManutenzione) {
        this(targa, modello, tipo, stato, prossimaManutenzione);
        this.idMezzo = idMezzo;
    }

    /**
     * Verifica se il mezzo è operativo e idoneo per un turno.
     * Rispetta la regola FUN.31: non disponibile se in manutenzione, fuori servizio o dotazioni carenti.
     */
    public boolean isDisponibile(LocalDate data, LocalTime inizio, LocalTime fine) {
        return this.stato==StatoMezzo.DISPONIBILE && this.verificaDotazioni();
    }

    /**
     * Cambia lo stato operativo del mezzo (es. passa a IN_MANUTENZIONE o FUORI_SERVIZIO).
     */
    public void cambiaStato(StatoMezzo nuovoStato) {
        this.stato = Objects.requireNonNull(nuovoStato, "Il nuovo stato non può essere nullo");
    }

    /**
     * Controlla che tutte le dotazioni a bordo siano conformi (es. ossigeno sopra soglia).
     */
    public boolean verificaDotazioni() {
        if (dotazioni == null || dotazioni.isEmpty()) {
            return true;
        }
        for (Dotazione d : dotazioni) {
            if (d != null && !d.isConforme()) {
                return false;
            }
        }
        return true;
    }

    public int getIdMezzo() {
        return idMezzo;
    }

    public void setIdMezzo(int idMezzo) {
        this.idMezzo = idMezzo;
    }

    public String getTarga() {
        return targa;
    }

    public void setTarga(String targa) {
        this.targa = Objects.requireNonNull(targa, "La targa non può essere nulla");
    }

    public String getModello() {
        return modello;
    }

    public void setModello(String modello) {
        this.modello = modello;
    }

    public TipoMezzo getTipo() {
        return tipo;
    }

    public void setTipo(TipoMezzo tipo) {
        this.tipo = tipo;
    }

    public StatoMezzo getStato() {
        return stato;
    }

    public void setStato(StatoMezzo stato) {
        this.stato = stato;
    }

    public LocalDate getProssimaManutenzione() {
        return prossimaManutenzione;
    }

    public void setProssimaManutenzione(LocalDate prossimaManutenzione) {
        this.prossimaManutenzione = prossimaManutenzione;
    }

    public List<Dotazione> getDotazioni() {
        return dotazioni;
    }

    public void setDotazioni(List<Dotazione> dotazioni) {
        this.dotazioni = dotazioni != null ? dotazioni : new ArrayList<>();
    }
    
    /**
     * Esegue su richiesta la simulazione dei parametri telemetrici di tutte le dotazioni a bordo (FUN.34).
     */
    public void simulaParametriSuRichiesta() {
        if (dotazioni != null) {
            for (Dotazione d : dotazioni) {
                if (d != null) {
                    d.simulaParametro();
                }
            }
        }
    }
}