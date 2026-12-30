package it.unibg.smartrescue.model;

import java.util.*;

/**
 * # Classe Dotazione
 * 
 * Rappresenta tutti gli strumenti utili presenti in un mezzo usato da CRI (bombole di ossigeno, DAE ecc..)
 * 
 * I suoi metodi sono: 
 * 
 * - **isConforme()**: restituisce true se il valore è sopra la soglia minima e stato OK.
 * - **simulaParametro()**: aggiorna su richiesta il valore telemtrico simulato dal dispositivo e ricalcola
 * lo stato
 */
public class Dotazione {

    private static final Random RANDOM = new Random();

    private int idDotazione;
    private String nome;
    private String unitaMisura;
    private double sogliaMinima;
    private StatoDotazione stato;
    private double valoreAttuale;
	
    /**
     * Default constructor
     */
	public Dotazione() {
	}
	
	/** 
	 *costruttore con parametri
	 */
    public Dotazione(String n, String um, double s, StatoDotazione st, double va) {
    	this.nome=n;
    	this.unitaMisura=um;
    	this.stato=st;
    	this.sogliaMinima=s;
    	this.valoreAttuale=va;
    }
    
    /**
     * il metodo isConforme controlla se il valore supera la soglia minima e il suo stato è OK
     */
    public boolean isConforme() {
        if(this.valoreAttuale> this.sogliaMinima && this.stato== StatoDotazione.OK) {
        	return true;
        }
        return false;
    }

    /**
     * Aggiorna su richiesta il valore telemetrico simulato (FUN.34 / #87)
     * e ricalcola automaticamente lo stato della dotazione.
     */
    public void simulaParametro() {
// Simula una lettura realistica attorno alla soglia (tra 50% e 150% della soglia minima, o 0..100 se soglia 0)
        double base = (this.sogliaMinima > 0) ? this.sogliaMinima : 50.0;
        double valoreSimulato = Math.round((base * (0.5 + RANDOM.nextDouble())) * 10.0) / 10.0;
        aggiornaValoreEStato(valoreSimulato);
    }

	public int getIdDotazione() {
		return idDotazione;
	}

	public void setIdDotazione(int idDotazione) {
		this.idDotazione = idDotazione;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getUnitaMisura() {
		return unitaMisura;
	}

	public void setUnitaMisura(String unitaMisura) {
		this.unitaMisura = unitaMisura;
	}
	
	
	
	/**
     * Imposta un valore specifico rilevato e aggiorna automaticamente lo stato (OK, CARENTE, NON_OPERATIVA).
     */
    public void aggiornaValoreEStato(double nuovoValore) {
        this.valoreAttuale = nuovoValore;
        if (nuovoValore <= 0) {
            this.stato = StatoDotazione.NON_OPERATIVA;
        } else if (nuovoValore <= this.sogliaMinima) {
            this.stato = StatoDotazione.CARENTE;
        } else {
            this.stato = StatoDotazione.OK;
        }
    }
    
    public double getSogliaMinima() {
        return sogliaMinima;
    }

    public void setSogliaMinima(double sogliaMinima) {
        this.sogliaMinima = sogliaMinima;
    }

    public StatoDotazione getStato() {
        return stato;
    }

    public void setStato(StatoDotazione stato) {
        this.stato = stato;
    }

    public double getValoreAttuale() {
        return valoreAttuale;
    }

    public void setValoreAttuale(double valoreAttuale) {
        this.valoreAttuale = valoreAttuale;
    }
}