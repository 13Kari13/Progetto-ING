package it.unibg.smartrescue.service;

import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import it.unibg.smartrescue.service.validazione.RegolaRiposoMinimo;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class RegolaRiposoMinimoTest {

    @Test
    void testRiposoSufficiente_Standard8Ore() {
        LocalDateTime fineUltimo = LocalDateTime.of(2026, 12, 1, 8, 0);
        
        Turno nuovoTurno = new Turno();
        nuovoTurno.setData(LocalDate.of(2026, 12, 1));
        nuovoTurno.setOraInizio(LocalTime.of(20, 0)); // 12 ore di riposo

        RegolaRiposoMinimo regola = new RegolaRiposoMinimo(fineUltimo);
        EsitoValidazione esito = regola.valida(null, null, nuovoTurno);

        assertTrue(esito.isValido());
    }

    @Test
    void testRiposoInsufficiente_Standard8Ore() {
        LocalDateTime fineUltimo = LocalDateTime.of(2026, 12, 1, 14, 0);
        
        Turno nuovoTurno = new Turno();
        nuovoTurno.setData(LocalDate.of(2026, 12, 1));
        nuovoTurno.setOraInizio(LocalTime.of(18, 0)); // 4 ore di riposo

        RegolaRiposoMinimo regola = new RegolaRiposoMinimo(fineUltimo);
        EsitoValidazione esito = regola.valida(null, null, nuovoTurno);

        assertFalse(esito.isValido());
        assertNotNull(esito.getMessaggio());
        assertTrue(esito.getMessaggio().contains("Riposo minimo insufficiente"));
    }

    @Test
    void testSogliaConfigurabile_FlessibilitaDOM7() {
        LocalDateTime fineUltimo = LocalDateTime.of(2026, 12, 1, 8, 0);
        
        Turno nuovoTurno = new Turno();
        nuovoTurno.setData(LocalDate.of(2026, 12, 1));
        nuovoTurno.setOraInizio(LocalTime.of(17, 0)); // 9 ore di riposo

        // Con soglia standard da 8h sarebbe valido:
        assertTrue(new RegolaRiposoMinimo(fineUltimo, 8).valida(null, null, nuovoTurno).isValido());

        // Ma se la soglia viene alzata a 10h (DOM.7 configurabile), deve essere bloccato:
        RegolaRiposoMinimo regola10Ore = new RegolaRiposoMinimo(fineUltimo, 10);
        EsitoValidazione esito = regola10Ore.valida(null, null, nuovoTurno);

        assertFalse(esito.isValido());
        assertTrue(esito.getMessaggio().contains("almeno 10 ore"));
    }
}