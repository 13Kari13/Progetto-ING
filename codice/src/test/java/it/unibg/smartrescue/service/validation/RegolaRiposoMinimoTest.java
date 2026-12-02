package it.unibg.smartrescue.service.validation;

import it.unibg.smartrescue.model.Turno;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegolaRiposoMinimoTest {

    @Test
    void testRiposoSufficiente_PiuDi8Ore() {
        // Ultimo turno finito alle 08:00
        LocalDateTime fineUltimo = LocalDateTime.of(2026, 12, 1, 8, 0);
        
        // Nuovo turno inizia alle 20:00 dello stesso giorno (12 ore di riposo)
        Turno nuovoTurno = new Turno();
        nuovoTurno.setData(LocalDate.of(2026, 12, 1));
        nuovoTurno.setOraInizio(LocalTime.of(20, 0));

        RegolaRiposoMinimo regola = new RegolaRiposoMinimo(fineUltimo);
        EsitoValidazione esito = regola.valida(null, null, nuovoTurno);

        assertTrue(esito.isValido(), "Il turno deve essere valido se sono passate più di 8 ore");
    }

    @Test
    void testRiposoInsufficiente_MenoDi8Ore() {
        // Ultimo turno finito alle 14:00
        LocalDateTime fineUltimo = LocalDateTime.of(2026, 12, 1, 14, 0);
        
        // Nuovo turno inizia alle 18:00 dello stesso giorno (solo 4 ore di riposo)
        Turno nuovoTurno = new Turno();
        nuovoTurno.setData(LocalDate.of(2026, 12, 1));
        nuovoTurno.setOraInizio(LocalTime.of(18, 0));

        RegolaRiposoMinimo regola = new RegolaRiposoMinimo(fineUltimo);
        EsitoValidazione esito = regola.valida(null, null, nuovoTurno);

        assertFalse(esito.isValido(), "Il turno deve essere bloccato se sono passate meno di 8 ore");
        assertNotNull(esito.getMessaggio(), "Deve essere presente il messaggio di spiegazione del blocco (FUN.12)");
        assertTrue(esito.getMessaggio().contains("Riposo minimo insufficiente"));
    }
}