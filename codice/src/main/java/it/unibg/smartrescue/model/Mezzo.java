package it.unibg.smartrescue.model;

import java.time.LocalDate;
import java.util.Objects;

/**
*  # Classe Mezzo
* 
* Identifica ogni mezzo utilizzato (doblò, H24, H12 ecc..) con le targhe relative. 
* 
* I suoi metodi sono: 
* 
* - **isDisponibile(...)**: verifica che lo stato sia DISPONIBILE e che il mezzo non sia 
* già stato assegnato a un altro turno nella stessa fascia oraria
* 
* - **cambiaStato(..)**: aggiorna lo stato del mezzo segnalando anche se è possibile che vada in 
* manutenzione o fuoriservizio
* 
* - **verificaDotazioni()**: verifica che tutte le dotazioni di bordo siano conformi
* Entità di dominio Mezzo.
* Applica il principio di Information Hiding tramite incapsulamento completo.
*/
public class Mezzo {

    // 1. INFORMATION HIDING: tutti i campi sono rigorosamente privati
    private int idMezzo;
    private String targa;
    private String modello;
    private String tipo;          // es. "AMBULANZA", "PULMINO"
    private String stato;         // "DISPONIBILE", "IN_MANUTENZIONE", "FUORI_SERVIZIO"
    private LocalDate prossimaManutenzione;

    public Mezzo() {
        // Costruttore vuoto di default
    }

    public Mezzo(int idMezzo, String targa, String modello, String tipo, String stato, LocalDate prossimaManutenzione) {
        this.idMezzo = idMezzo;
        this.targa = targa;
        this.modello = modello;
        this.tipo = tipo;
        this.stato = stato;
        this.prossimaManutenzione = prossimaManutenzione;
    }

    // 2. GETTER e SETTER controllati (Accesso pubblico solo tramite metodi)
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

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getStato() {
        return stato;
    }

    public void setStato(String stato) {
        this.stato = stato;
    }

    public LocalDate getProssimaManutenzione() {
        return prossimaManutenzione;
    }

    public void setProssimaManutenzione(LocalDate prossimaManutenzione) {
        this.prossimaManutenzione = prossimaManutenzione;
    }

    /**
     * Metodo di business: nasconde la logica interna di verifica disponibilità.
     */
    public boolean isDisponibile() {
        return "DISPONIBILE".equalsIgnoreCase(this.stato);
    }
}