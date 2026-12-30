package it.unibg.smartrescue.model;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * # Classe Turno
 * 
 * Rappresenta i turni pianificati per una specifica AreaServizio, in una determinata data e fascia oraria,
 * composta da un insieme di posizioni da coprire e da un eventuale Mezzo associato.
 */
public class Turno {

    private int idTurno;
    private LocalDate data;
    private LocalTime oraInizio;
    private LocalTime oraFine;
    private String fasciaOraria;
    private StatoTurno stato;
    private String note;
    private AreaServizio areaServizio;
    private Mezzo mezzo;
    private List<PosizioneTurno> posizioni = new ArrayList<>();

    /**
     * Costruttore di default: imposta lo stato iniziale a INCOMPLETO
     */
    public Turno() {
        this.stato = StatoTurno.INCOMPLETO;
    }

    public Turno(LocalDate d, LocalTime i, LocalTime f, AreaServizio a) {
        this();
        this.data = d;
        this.oraInizio = i;
        this.oraFine = f;
        this.areaServizio = a;
    }

    /**
  * Calcola data e ora di inizio del turno.
  *
  * @return LocalDateTime di inizio oppure null se data o oraInizio sono null
  */
 public LocalDateTime calcolaInizioDateTime() {
     if (this.data == null || this.oraInizio == null) {
         return null;
     }
     return LocalDateTime.of(this.data, this.oraInizio);
 }

 /**
  * Calcola data e ora di fine del turno, gestendo anche i turni notturni
  * che terminano oltre la mezzanotte (il giorno successivo).
  *
  * @return LocalDateTime di fine oppure null se data o orari sono null
  */
 public LocalDateTime calcolaFineDateTime() {
     if (this.data == null || this.oraInizio == null || this.oraFine == null) {
         return null;
     }
     LocalDateTime fine = LocalDateTime.of(this.data, this.oraFine);
     if (!this.oraFine.isAfter(this.oraInizio)) {
         fine = fine.plusDays(1);
     }
     return fine;
 }

    // ==========================================
    // METODI DI BUSINESS LOGIC
    // ==========================================

    /**
     * Verifica che tutte le posizioni obbligatorie del turno siano coperte.
     */
    public boolean isEquipaggioConforme() {
        if (posizioni == null || posizioni.isEmpty()) {
            return false;
        }
        for (PosizioneTurno p : posizioni) {
            if (p.isLibera()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Conferma il turno solo se l'equipaggio è conforme e il mezzo è disponibile.
     */
    public void conferma() {
        boolean mezzoOk = (mezzo == null) || (mezzo.isDisponibile(this.data, this.oraInizio, this.oraFine) && mezzo.verificaDotazioni());
        if (this.stato == StatoTurno.INCOMPLETO && isEquipaggioConforme() && mezzoOk) {
            this.stato = StatoTurno.CONFERMATO;
        }
    }

    /**
     * Porta il turno in stato OPERATIVO all'inizio del servizio.
     */
    public void avvia() {
        if (this.stato == StatoTurno.CONFERMATO) {
            this.stato = StatoTurno.OPERATIVO;
            if (mezzo != null) {
                mezzo.cambiaStato(StatoMezzo.IN_MANUTENZIONE); // oppure lo stato operativo del mezzo
            }
        }
    }

    /**
     * Conclude il turno e rimette il mezzo in stato DISPONIBILE.
     */
    public void chiudi() {
        if (this.stato == StatoTurno.OPERATIVO) {
            this.stato = StatoTurno.CONCLUSO;
            if (mezzo != null) {
                mezzo.cambiaStato(StatoMezzo.DISPONIBILE);
            }
        }
    }

    /**
     * Annulla il turno se non è ancora iniziato e libera i volontari e il mezzo.
     */
    public void annulla() {
        if (this.stato == StatoTurno.INCOMPLETO || this.stato == StatoTurno.CONFERMATO) {
            this.stato = StatoTurno.ANNULLATO;
            if (posizioni != null) {
                for (PosizioneTurno p : posizioni) {
                    p.liberaPosizione();
                }
            }
            if (mezzo != null) {
                mezzo.cambiaStato(StatoMezzo.DISPONIBILE);
            }
        }
    }

    /**
     * Calcola il livello visivo di copertura per la dashboard a semafori.
     */
    public LivelloCopertura calcolaCopertura() {
        if (posizioni == null || posizioni.isEmpty()) {
            return LivelloCopertura.ROSSO;
        }
        int coperte = 0;
        for (PosizioneTurno p : posizioni) {
            if (!p.isLibera()) {
                coperte++;
            }
        }
        if (coperte == posizioni.size()) {
            return LivelloCopertura.VERDE;
        } else if (coperte > 0) {
            return LivelloCopertura.GIALLO;
        } else {
            return LivelloCopertura.ROSSO;
        }
    }

    // ==========================================
    // GETTER E SETTER (PULITI, SENZA DUPLICATI)
    // ==========================================

    public int getIdTurno() {
        return idTurno;
    }

    public void setIdTurno(int idTurno) {
        this.idTurno = idTurno;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public LocalTime getOraInizio() {
        return oraInizio;
    }

    public void setOraInizio(LocalTime oraInizio) {
        this.oraInizio = oraInizio;
    }

    public LocalTime getOraFine() {
        return oraFine;
    }

    public void setOraFine(LocalTime oraFine) {
        this.oraFine = oraFine;
    }

    public String getFasciaOraria() {
        return fasciaOraria;
    }

    public void setFasciaOraria(String fasciaOraria) {
        this.fasciaOraria = fasciaOraria;
    }

    public StatoTurno getStato() {
        return stato;
    }

    public void setStato(StatoTurno stato) {
        this.stato = stato;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public AreaServizio getAreaServizio() {
        return areaServizio;
    }

    public void setAreaServizio(AreaServizio areaServizio) {
        this.areaServizio = areaServizio;
    }

    public Mezzo getMezzo() {
        return mezzo;
    }

    public void setMezzo(Mezzo mezzo) {
        this.mezzo = mezzo;
    }

    public List<PosizioneTurno> getPosizioni() {
        return posizioni;
    }

    public void setPosizioni(List<PosizioneTurno> posizioni) {
        this.posizioni = posizioni;
    }
}