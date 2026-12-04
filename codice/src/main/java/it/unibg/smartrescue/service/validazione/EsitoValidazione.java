package it.unibg.smartrescue.service.validazione;

/**
 * Rappresenta l'esito della validazione di un requisito per un turno.
 * Rispetta il requisito FUN.12 fornendo un messaggio in caso di blocco.
 */
public class EsitoValidazione {

    private final boolean valido;
    private final String messaggio;

    private EsitoValidazione(boolean valido, String messaggio) {
        this.valido = valido;
        this.messaggio = messaggio;
    }

    /**
     * Crea un esito positivo (requisito soddisfatto).
     */
    public static EsitoValidazione ok() {
        return new EsitoValidazione(true, null);
    }

    /**
     * Crea un esito negativo con il motivo specifico del blocco.
     */
    public static EsitoValidazione errore(String messaggio) {
        return new EsitoValidazione(false, messaggio);
    }

    public boolean isValido() {
        return valido;
    }

    public String getMessaggio() {
        return messaggio;
    }
}