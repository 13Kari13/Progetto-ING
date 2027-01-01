# Smart Rescue System – Documento di testing

|          |                                                |
|:---------|:-----------------------------------------------|
| Titolo   | Smart Rescue System – Documento di testing     |
| Autori   | Derouich Sukaina, Frimane Karima, Laklaa Marwa |
| Data     | 1 gennaio 2027                                 |
| Versione | 0.2 (stato finale della Milestone MS4)         |

------------------------------------------------------------------------

## 1. Introduzione

Questo documento descrive i test automatici scritti per Smart Rescue System: cosa controlla ogni test, con quali dati e che esito ha avuto. Riporta anche la copertura del codice misurata con JaCoCo.

Lo stato è quello finale della Milestone MS4 (chiusura del pacchetto WP12). Oltre alle regole di validazione dei turni (compresi i casi limite), all'avvio del database e alla persistenza di utenti e qualifiche, sono ora coperti dai test anche i servizi applicativi (autenticazione, iscrizione e conferma turni, gestione mezzi e assenze, Smart Dispatch), il ciclo di vita di `Turno`, la persistenza di turni e aree di servizio e la modalità WAL di SQLite.

Come scritto nel Project Plan (sezione 2.1), lavoriamo con un modello iterativo e incrementale: ogni parte viene testata con JUnit subito dopo averla scritta, senza aspettare la fine del progetto.

### 1.1 Obiettivi dei test

1.  Verificare le regole di dominio, in particolare il riposo minimo di 8 ore (DOM.1) e la validità delle qualifiche alla data del turno (DOM.2), così che il sistema non permetta equipaggi non a norma.
2.  Controllare che il database SQLite si apra con un percorso relativo e crei da solo le tabelle all'avvio (rischio R5 del Project Plan).
3.  Arrivare ad almeno l'80% di copertura sulla logica di business (requisito NFR.5).

### 1.2 Documenti collegati

-   [Project Plan](1-ProjectPlan.md): sezione 4.5 (procedure di testing), 6.1 (rischi), 8.3 (ambiente di prova), 9.2 (test con JUnit 5).
-   [Documento dei requisiti](2-Requisiti.md): requisiti FUN.11, FUN.12, regole DOM.1, DOM.2, DOM.7 e requisiti non funzionali NFR.1, NFR.2, NFR.3, NFR.5.
-   [Design](4-Design.md): pattern Strategy, Singleton e DAO.
-   [schema.sql](../codice/src/main/resources/schema.sql): le 11 tabelle del database.

------------------------------------------------------------------------

## 2. Tipi di test

Seguiamo quanto scritto nel Project Plan (sezione 4.5):

-   **Test unitari** con JUnit 5 sulla logica di business, per esempio il controllo delle 8 ore di riposo e il ciclo di vita del turno.
-   **Test di integrazione** tra i DAO e il database SQLite.
-   **Test di sistema e di accettazione**, fatti a mano da noi con l'interfaccia JavaFX (WP14), perché i controller grafici non sono coperti da test automatici unitari.

In totale abbiamo dodici suite per 47 casi di test automatici: avvio e modalità WAL del database (4.1), persistenza di utenti e qualifiche (4.2), regola del riposo minimo (4.3), casi limite della validazione (4.4), autenticazione, password e permessi di ruolo (4.5), simulazione mezzi e segnalazione assenza (4.6), conferma equipaggio del Capoturno (4.7), iscrizione e conferma turno con controllo del mezzo (4.8), ricerca e assegnazione sostituti con Smart Dispatch (4.9), ciclo di vita di `Turno` ed entità di dominio (4.10), persistenza DAO di turni e aree di servizio (4.11) e copertura delle diramazioni secondarie nei servizi (4.12).

Con il completamento di tutte le suite della Fase 3 e Fase 4, i package `service` e `service.validazione` superano il 97% delle istruzioni e l'82% dei rami, `model` raggiunge il 95% e `dao` il 76% (91% dei metodi), come riportato nella sezione 6.

![Esecuzione completa della suite JUnit 5](../Immagini/test_suite_completa_47_verde.png)

*Figura 1: esecuzione completa in Eclipse di tutte le 12 suite JUnit 5, 47 test su 47 superati in 3.619 secondi.*

------------------------------------------------------------------------

## 3. Ambiente di prova

Come previsto dalla sezione 8.3 del Project Plan, i test girano sui nostri computer, quindi su Windows, Linux e macOS. Gli strumenti sono quelli del `pom.xml`:

-   Java 21
-   JUnit 5 (versione 5.10.2)
-   JaCoCo (versione 0.8.11) per la copertura
-   Log4j 2 (versione 2.23.1) per i log
-   SQLite 3 locale con il driver `sqlite-jdbc` (versione 3.45.2.0)
-   Maven (plugin Surefire 3.2.5) per lanciare i test

Per eseguirli, dalla cartella `codice`:

``` bash
mvn clean test
```

Nel `pom.xml` il report di JaCoCo viene generato nella fase `test`, quindi lo stesso comando crea anche la pagina `codice/target/site/jacoco/index.html`.

------------------------------------------------------------------------

## 4. Test eseguiti

### 4.1 Avvio del database (`AppTest.java`)

Questa suite è stata scritta durante il WP3 (setup di repository, Maven e logging), prima delle classi di business, ed è stata poi completata in WP12 con il controllo sulla modalità WAL. Controlla quattro cose:

1.  Maven e Java 21 eseguono correttamente i test JUnit 5 in Eclipse.
2.  Il database non usa percorsi assoluti scritti nel codice (come `C:\Users\...` o `/home/...`), ma un percorso relativo (`jdbc:sqlite:smart_rescue.db`). Questo riduce il rischio R5 (build diverse sui vari computer).
3.  Alla prima connessione `DatabaseManager` esegue `schema.sql` e crea le tabelle.
4.  La modalità WAL di SQLite (`PRAGMA journal_mode=WAL`) è effettivamente attiva alla connessione per ridurre il rischio R1 (database bloccato da accessi concorrenti).

| ID | Metodo | Cosa verifica | Risultato atteso | Esito |
|:-------------:|:--------------|:--------------|:--------------|:-------------:|
| TC-SAN-01 | `testSanityCheck()` | Che l'ambiente di test funzioni | `assertTrue(true)` | PASS |
| TC-DB-01 | `testDatabaseConnectionEmbedded()` | Connessione al database | `DatabaseManager.getConnection()` restituisce una connessione non nulla e aperta | PASS |
| TC-DB-02 | `testConnessioneEInizializzazioneTabelle()` | Creazione delle tabelle all'avvio | La tabella `area_servizio` esiste in `sqlite_master` | PASS |
| TC-DB-03 | `testModalitaWALAttiva()` | Attivazione modalità WAL (`NFR.3` / `R1`) | `PRAGMA journal_mode;` restituisce `"wal"` | PASS |

![Esecuzione di AppTest](../Immagini/test_database_apptest_verde.png)

*Figura 2: AppTest eseguito in Eclipse, 4 test su 4 superati, nessun errore.*

### 4.2 Persistenza di utenti e qualifiche (`UtenteQualificaDAOTest.java`)

Questa suite è del WP7 (dominio e persistenza). È un test di integrazione: usa i DAO veri e il database SQLite vero. Controlla che:

1.  `UtenteDAOImpl` e `QualificaDAOImpl` salvino e leggano i dati con `PreparedStatement`, senza mettere SQL nelle classi del model (sub-issue #48).
2.  La tabella `utente_qualifica`, che collega utenti e qualifiche, salvi le chiavi esterne insieme alle date di rilascio e di scadenza.

Prima e dopo il test l'utente di prova viene cancellato dal database, così il test si può ripetere.

| ID | Metodo | Dati di input | Risultato atteso | Esito |
|:-------------:|:--------------|:--------------|:--------------|:-------------:|
| TC-DAO-01 | `testRegistrazioneUtenteEAssociazioneBLSD()` | Volontario Mario Rossi (`mario.rossi.test@cri.it`), qualifica BLSD rilasciata il 15/01/2026, quindi con scadenza il 15/01/2028 (24 mesi) | Id utente generato maggiore di 0. L'utente si ritrova per email con nome e ruolo corretti. Il volontario ha 1 qualifica, BLSD, con la data di scadenza giusta. BLSD risulta valida al 01/12/2026 | PASS |

![Esecuzione di UtenteQualificaDAOTest](../Immagini/test_dao_utente_qualifica_verde.png)

*Figura 3: test sui DAO superato in 3.21 secondi. Nei log si vedono la registrazione dell'utente e l'associazione del brevetto BLSD.*

### 4.3 Regola del riposo minimo (`RegolaRiposoMinimoTest.java`)

Questa suite è del WP8 (validazione dei turni e test, sub-issue #50 e #52). L'abbiamo scritta prima di collegare la regola all'interfaccia grafica, per provare l'algoritmo da solo.

Le regole di validazione seguono il pattern Strategy. Tutte implementano l'interfaccia `RegolaValidazioneStrategy` e restituiscono un oggetto `EsitoValidazione`, che dice se il controllo è andato bene e, se no, scrive il motivo del blocco. Le classi stanno nel package `it.unibg.smartrescue.service.validazione`, insieme alla regola sulle qualifiche (`RegolaQualificheScadenzeStrategy`).

Abbiamo scelto un unico package e un'unica interfaccia dopo la revisione del codice sulla PR #125, che ha rilevato come la PR #122 avesse già creato `service.validazione` con la sua interfaccia. Con un solo punto di accesso, qualsiasi nuova regola si aggiunge implementando la stessa interfaccia, e ogni regola può spiegare il motivo del blocco (FUN.12).

I test coprono:

1.  **DOM.1 e FUN.11**: tra la fine di un turno e l'inizio del successivo dello stesso volontario devono passare almeno 8 ore.
2.  **FUN.12**: se la regola non è rispettata, l'esito contiene il messaggio che spiega il blocco.
3.  **Soglia configurabile**: `RegolaRiposoMinimo` riceve le ore di riposo dal costruttore (di default 8), quindi la soglia non è fissa nel codice e si può cambiare, per esempio a 10 ore.

| ID | Metodo | Scenario | Orari di input | Risultato atteso | Esito |
|:----------:|:-----------|:-----------|:-----------|:-----------|:----------:|
| TC-RIP-01 | `testRiposoSufficiente_Standard8Ore()` | Riposo di 12 ore | Fine turno precedente 08:00, inizio nuovo turno 20:00 | `esito.isValido()` è true, nessun messaggio di errore | PASS |
| TC-RIP-02 | `testRiposoInsufficiente_Standard8Ore()` | Riposo di 4 ore | Fine 14:00, inizio 18:00 | `esito.isValido()` è false, il messaggio contiene "Riposo minimo insufficiente" | PASS |
| TC-RIP-03 | `testSogliaConfigurabile_FlessibilitaDOM7()` | Riposo di 9 ore con soglia standard di 8 ore | Fine 08:00, inizio 17:00 | `esito.isValido()` è true | PASS |
| TC-RIP-04 | `testSogliaConfigurabile_FlessibilitaDOM7()` | Stesso riposo di 9 ore con soglia portata a 10 ore | Fine 08:00, inizio 17:00 | `esito.isValido()` è false, il messaggio parla delle 10 ore richieste | PASS |

TC-RIP-03 e TC-RIP-04 sono nello stesso metodo, per questo i test eseguiti sono 3 anche se gli scenari sono 4.

![Esecuzione di RegolaRiposoMinimoTest](../Immagini/test_riposo_minimo_verde.png)

*Figura 4: test sulla regola del riposo minimo, 3 test su 3 superati in 0.475 secondi.*

### 4.4 Casi limite della validazione (`CasiLimiteValidazioneTest.java`)

Questa suite è stata scritta da Sukaina a chiusura del WP8 (sub-issue #51), dopo che le regole di validazione erano pronte.

I test della sezione 4.3 usano valori lontani dal limite (12 ore, 4 ore, 9 ore). Qui invece si prova esattamente sul limite e subito accanto, perché è lì che si sbaglia più spesso. L'errore tipico è scrivere `<` al posto di `<=` e fare un errore di uno. Per esempio, un riposo di 8 ore esatte deve essere valido, mentre uno di 7 ore e 59 minuti no. Questa tecnica si chiama analisi dei valori limite.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---------:|---------------|:-------------|:-------------|:------------------|:-------:|
| TC-LIM-01 | `testScadenzaQualificaCasiLimite()` | Qualifica permanente o che scade attorno alla data del turno | Turno il 10/12/2026: qualifica permanente (`null`), scadenza `+1 giorno`, stesso giorno, `-1 giorno` e input `null` | Valida se permanente o scade il giorno dopo; bloccata il giorno stesso, il giorno prima o con input nullo (DOM.2) | PASS |
| TC-LIM-02 | `testPreavvisoInScadenzaSogliaEsatta()` | Soglia di preavviso scadenza (`isInScadenza(30)`) | Scadenza tra 30 giorni, 31 giorni e qualifica permanente | `true` esattamente a 30 giorni, `false` a 31 giorni e per qualifiche permanenti | PASS |
| TC-LIM-03 | `testParametriNullEUtenteDisattivato()` | Parametri mancanti e account disattivato | `valida()` con utente/turno/posizione `null`; utente con `attivo = false` vs `true` su posizione senza requisiti | Nessuna `NullPointerException`; utente disattivato bloccato, utente attivo senza requisiti accettato | PASS |
| TC-LIM-04 | `testRequisitiObbligatoriEAlternativiOR()` | Requisiti misti obbligatori (`AND`) e alternativi (`OR`) | Posizione che richiede `TS` (gruppo 0) `AND` (`SA` `OR` `TSSA`, gruppo 1); poi posizione già occupata | Accettato solo chi ha `TS + TSSA`; una posizione già occupata non viene sovrascritta | PASS |
| TC-LIM-05 | `testRiposoMinimoOttoOreCasiLimiteETurnoNotturno()` | Limite 8 ore esatte vs 7h 59m e turno notturno oltre la mezzanotte | Turno diurno `08:00–13:00` e turno notturno `20:00–02:00` | Sovrapposizione e 7h 59m dopo la fine (`20:59` / `09:59`) bloccate; 8h esatte (`21:00` / `10:00`) valide | PASS |

![Esecuzione dei test sui casi limite](../Immagini/test_casi_limite_verde.png)

*Figura 5: test sui casi limite superati, 5 su 5.*

### 4.5 Autenticazione, sicurezza e permessi per ruolo (`AuthServiceTest.java`)

Questa suite è stata scritta nel pacchetto **WP9** (sub-issue #81 e #82) per collaudare l'intero flusso di accesso al sistema collegato al database SQLite reale (`UtenteDAOImpl`).

I test verificano tre requisiti fondamentali:
1. **FUN.1 (Autenticazione e stati):** il login riesce solo con credenziali valide e se l'account è attivo (`isAttivo() == true`).
2. **NFR.8 (Sicurezza password):** durante la registrazione `AuthService` cifra la password con algoritmo SHA-256, garantendo che nel database non venga mai salvata la password in chiaro.
3. **FUN.2 (Gerarchia dei permessi):** verifica dell'ereditarietà dei permessi: il `VOLONTARIO` accede alle funzioni base, il `CAPOTURNO` eredita le funzioni del volontario più quelle di gestione equipaggio, mentre l'`AMMINISTRATORE` ha accesso solo alle funzioni amministrative e non a quelle operative da volontario.

Prima e dopo ogni test, gli utenti fittizi di prova vengono rimossi dal database per mantenere l'ambiente pulito e ripetibile.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-AUTH-01** | `testRegistrazionePasswordCifrataELoginValido()` | Registrazione sicura, login e logout | Email: `vol.test@cri.it`, pass: `segreta123` | La password salvata su DB è un hash SHA-256 diverso da `segreta123`. Il login apre la sessione e il logout la chiude | PASS |
| **TC-AUTH-02** | `testLoginFallitoPasswordErrataOEmailInesistente()` | Credenziali errate | Password sbagliata o email non presente sul DB | `login()` restituisce `false` e la sessione resta chiusa | PASS |
| **TC-AUTH-03** | `testLoginBloccatoSeUtenteDisattivato()` | Account disattivato | Utente con `attivo = false` e password corretta | `login()` restituisce `false` bloccando l'accesso | PASS |
| **TC-AUTH-04** | `testPermessiPerRuolo_FUN2()` | Verifica gerarchia ruoli | 3 utenti di prova: `VOLONTARIO`, `CAPOTURNO`, `AMMINISTRATORE` | Capoturno eredita `puoOperareComeVolontario() == true`; Amministratore ha `puoOperareComeVolontario() == false` | PASS |

![Esecuzione di AuthServiceTest](../Immagini/test_auth_service_verde.png)

*Figura 6: test di autenticazione e permessi eseguito in Eclipse con esito 4/4 positivo su database SQLite reale.*

### 4.6 Simulazione mezzi, persistenza flotta e segnalazione assenza (`MezzoAssenzaTest.java`)

Questa suite è stata scritta nel pacchetto **WP10** (sub-issue #87 e #89) per collaudare sia la logica di business in memoria sia la persistenza reale su database SQLite (`MezzoDAOImpl` e `UtenteDAO`):
1. **FUN.30 e FUN.34 (Mezzi, stato e parametri simulati su richiesta):** verifica che `Dotazione.simulaParametro()` e `MezzoService.simulaEVerificaDotazioni()` aggiornino il valore simulato ricalcolando automaticamente lo stato (`OK`, `CARENTE`, `NON_OPERATIVA`), e che `MezzoDAOImpl` persista correttamente su SQLite l'ambulanza, le sue dotazioni e i cambi di stato (`NFR.2`).
2. **FUN.13, FUN.14 e DOM.7 (Segnalazione assenza):** verifica che il volontario possa annullare l'iscrizione solo prima dell'inizio del turno, che un turno `CONFERMATO` torni `INCOMPLETO` se perde un componente, e che entro la soglia configurabile di 48 ore venga segnalato l'annullamento ravvicinato per avviare lo Smart Dispatch.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-MEZ-01** | `testSimulazioneParametriDotazioneSuRichiesta()` | Simulazione ossigeno e controllo carenza | Bombola O2 con soglia `50.0 bar`, prima simulazione casuale e poi valore forzato a `30.0 bar` | Lo stato si allinea al valore simulato; a `30.0 bar` passa a `CARENTE`, `isConforme()` e `verificaDotazioni()` restituiscono `false` | PASS |
| **TC-MEZ-02** | `testPersistenzaMezzoEDotazioniSuSQLite()` | Salvataggio reale su SQLite e cambio stato | Ambulanza `TEST_CRI_01` con dotazione Ossigeno (`110.0 bar`), salvata con `MezzoDAOImpl` e messa `IN_MANUTENZIONE` via `MezzoService` | ID generato > 0, mezzo e dotazione riletti da SQLite, stato aggiornato sul DB a `IN_MANUTENZIONE` | PASS |
| **TC-ASS-01** | `testSegnalazioneAssenzaNormaleERavvicinata()` | Annullamento ravvicinato (entro 48h) da turno confermato | Turno `CONFERMATO` il 25/12/2026 h 08:00; assenza segnalata 24 ore prima (24/12 h 08:00) | Annullamento riuscito, `isAnnullamentoRavvicinato() == true`, posizione liberata e turno tornato `INCOMPLETO` | PASS |
| **TC-ASS-02** | `testSegnalazioneAssenzaConLargoAnticipo_NonRavvicinata()` | Annullamento con largo anticipo (> 48h) | Turno il 25/12/2026 h 08:00; assenza segnalata 72 ore prima (22/12 h 08:00) | Annullamento riuscito, `isAnnullamentoRavvicinato() == false`, posizione liberata | PASS |
| **TC-ASS-03** | `testSegnalazioneAssenzaBloccataSeTurnoIniziato()` | Tentativo annullamento su turno già in corso | Turno in stato `OPERATIVO` alle 09:00 (iniziato alle 08:00) | `isAnnullamentoRiuscito() == false`, posizione non liberata | PASS |

![Esecuzione di MezzoAssenzaTest](../Immagini/test_mezzo_assenza_verde.png)

*Figura 7: suite di test WP10 su simulazione dotazioni, persistenza SQLite dei mezzi e segnalazione assenza eseguita in Eclipse, 5 test su 5 superati in 2.817 secondi.*

### 4.7 Conferma equipaggio da parte del Capoturno (`ConfermaCapoturnoTest.java`)

Questa suite chiude il pacchetto **WP9** (sub-issue #84 e #86) verificando il metodo in overload `TurnoService.confermaTurno(Utente capoturno, Turno turno)` prima della sua integrazione nella vista Capoturno. Controlla che solo un utente attivo con ruolo `CAPOTURNO` possa confermare il turno (`FUN.2`) e che la conferma venga bloccata se l'equipaggio ha posizioni obbligatorie scoperte (`FUN.19`, `FUN.20`, `FUN.21`).

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-CONF-01** | `testConfermaBloccataSeNonCapoturno()` | Volontario prova a confermare un turno completo | Utente `VOLONTARIO`, turno con equipaggio coperto | `esito.isValido() == false`, stato turno resta `INCOMPLETO` | PASS |
| **TC-CONF-02** | `testConfermaBloccataSeEquipaggioIncompleto()` | Capoturno prova a confermare un turno con posto scoperto | Utente `CAPOTURNO`, turno con 1 posizione vuota | `esito.isValido() == false`, messaggio indica equipaggio incompleto, stato resta `INCOMPLETO` | PASS |
| **TC-CONF-03** | `testConfermaRiuscitaDaCapoturnoConEquipaggioConforme()` | Capoturno conferma un turno a norma | Utente `CAPOTURNO`, turno `INCOMPLETO` con tutte le posizioni coperte | `esito.isValido() == true`, stato turno passa a `CONFERMATO` | PASS |

![Esecuzione di ConfermaCapoturnoTest](../Immagini/test_conferma_capoturno_verde.png)

*Figura 8: suite JUnit 5 sulla conferma equipaggio del Capoturno eseguita in Eclipse, 3 test su 3 superati in 0.743 secondi.*

### 4.8 Iscrizione ai turni e assegnabilità del mezzo (`TurnoServiceTest.java`)

Questa suite del pacchetto **WP9** verifica in isolamento (mediante uno stub `InMemoryTurnoDAO`) i due flussi principali di `TurnoService`: l'iscrizione di un volontario a una posizione (`FUN.10`, `FUN.11`, `FUN.12`) e la conferma del turno con controllo di stato, dotazioni e non sovrapposizione oraria del mezzo tramite `RegolaAssegnabilitaMezzo` (`FUN.31`).

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-TUR-01** | `testIscrizioneAccettata_QualificheValideERiposoRispettato()` | Iscrizione valida con riposo > 8h | Turno precedente terminato alle 22:00 del giorno prima; nuovo alle 08:00 (10h) | `esito.isValido() == true`, volontario assegnato e `aggiorna()` invocato | PASS |
| **TC-TUR-02** | `testIscrizioneBloccata_QualificheNonValideOScadute()` | Qualifiche non soddisfatte | Posizione con `verificaRequisiti == false` | `esito.isValido() == false`, nessun salvataggio sul DAO | PASS |
| **TC-TUR-03** | `testIscrizioneBloccata_RiposoMinimoInsufficiente()` | Riposo insufficiente dopo turno notturno | Turno notturno `20:00–03:00`; nuovo turno alle 08:00 (5h < 8h) | `esito.isValido() == false`, posizione resta vuota | PASS |
| **TC-TUR-04** | `testIscrizioneBloccata_PosizioneGiaOccupata()` | Posizione già coperta | Posizione già assegnata al volontario 4 | `esito.isValido() == false`, resta assegnato il primo volontario | PASS |
| **TC-TUR-05** | `testConfermaTurnoAccettata_MezzoDisponibileEDotazioniOk()` | Conferma con mezzo idoneo | Mezzo `DISPONIBILE` con dotazioni conformi | `esito.isValido() == true`, stato passa a `CONFERMATO` | PASS |
| **TC-TUR-06** | `testConfermaBloccata_MezzoInManutenzione()` | Mezzo non disponibile | Mezzo `IN_MANUTENZIONE` | `esito.isValido() == false`, stato resta `INCOMPLETO` | PASS |
| **TC-TUR-07** | `testConfermaBloccata_DotazioniCarenti()` | Dotazioni di bordo carenti | Mezzo `DISPONIBILE` con `verificaDotazioni() == false` | `esito.isValido() == false`, nessun salvataggio sul DAO | PASS |
| **TC-TUR-08** | `testConfermaBloccata_MezzoGiaOccupatoInAltroTurnoSovrapposto()` | Mezzo già impegnato in fascia sovrapposta | Turno esistente `08:00–14:00`, nuovo `12:00–18:00` sullo stesso mezzo | `esito.isValido() == false`, conferma bloccata (`FUN.31`) | PASS |

![Esecuzione di TurnoServiceTest](../Immagini/test_turno_service_verde.png)

*Figura 9: `TurnoServiceTest` eseguito in Eclipse, 8 test su 8 superati in 0.669 secondi.*

### 4.9 Ricerca e assegnazione sostituti con Smart Dispatch (`SmartDispatchServiceTest.java`)

Questa suite di integrazione del pacchetto **WP10** (sub-issue #90, #91, #92) collauda `SmartDispatchService` e `NotificaDAOImpl` su database SQLite reale. Verifica il filtraggio automatico dei candidati idonei (`FUN.24`), l'assegnazione riservata al Capoturno (`FUN.25`) e il salvataggio della notifica di sostituzione sul database (`FUN.26`).

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-DSP-01** | `testRicercaSostitutiFiltraRiposoScadenzeSovrapposizioniERuolo()` | Filtro sostituti su posizione `BLSD` | 5 utenti su DB: idoneo, `BLSD` scaduto, riposo 5h, turno sovrapposto, `AMMINISTRATORE` | Proposto solo il volontario idoneo; esclusi gli altri 4 | PASS |
| **TC-DSP-02** | `testTurnoAnnullatoNonBloccaRiposoEPosizioneOccupataRestituisceVuoto()` | Turno precedente `ANNULLATO` e posizione già coperta | Turno `ANNULLATO` `10:00–14:00` prima di `15:00–20:00`; poi posizione occupata | Il turno annullato non blocca il riposo; su posizione occupata restituisce lista vuota | PASS |
| **TC-DSP-03** | `testAssegnazioneSostitutoDaCapoturnoAggiornaDBENotifica()` | Assegnazione da `VOLONTARIO` vs `CAPOTURNO` | Posizione `Autista` scoperta su SQLite | Bloccata per `VOLONTARIO`; riuscita per `CAPOTURNO` con aggiornamento DB e notifica `SOSTITUZIONE` salvata e marcabile come letta | PASS |

![Esecuzione di SmartDispatchServiceTest](../Immagini/test_smart_dispatch_verde.png)

*Figura 10: `SmartDispatchServiceTest` eseguito in Eclipse, 3 test su 3 superati in 2.268 secondi.*

### 4.10 Ciclo di vita del turno ed entità di dominio (`DominioEConfigurazioneTest.java`)

Questa suite del **WP12** completa la verifica delle classi del package `model`: transizioni di stato di `Turno` (`DOM.5`), calcolo dei livelli di copertura a semaforo (`FUN.8`), `AreaServizio`, `Configurazione` (`DOM.7`), `Notifica.segnaComeLetta()`, `Qualifica`, `PosizioneRequisito`, `Dotazione` e `Mezzo`.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-DOM-01** | `testAreaServizioEPianificaTurno()` | Creazione turno da `AreaServizio` e controllo `necessitaMezzo()` | Area mensa senza mezzo e area emergenza con mezzo | `pianificaTurno()` restituisce un turno `INCOMPLETO` collegato all'area | PASS |
| **TC-DOM-02** | `testTurnoCicloDiVitaECoperturaSemafori()` | Transizioni `INCOMPLETO → CONFERMATO → OPERATIVO → CONCLUSO` e semafori | Turno con 0, 1 e 2 posizioni coperte e mezzo prima in manutenzione poi disponibile | Copertura `ROSSO`, `GIALLO`, `VERDE`; transizioni fuori stato bloccate e mezzo rimesso `DISPONIBILE` a chiusura | PASS |
| **TC-DOM-03** | `testTurnoAnnullamentoLiberaPosizioniEMezzo()` | Annullamento da `INCOMPLETO` e `CONFERMATO` | Turno con posizione assegnata e mezzo `IN_SERVIZIO` | Stato passa ad `ANNULLATO`, posizione liberata e mezzo ripristinato a `DISPONIBILE` | PASS |
| **TC-DOM-04** | `testConfigurazioneNotificaQualificaDotazioneEMezzo()` | Parsing `Configurazione` (`DOM.7`), `Notifica`, `Qualifica.isPatente()` e soglie `Dotazione` | Valori `" 8 "`, `"50.5"`, `null`; dotazione a `0.0`, `50.0`, `75.0` | Conversioni `int`/`double` corrette; stati `NON_OPERATIVA`, `CARENTE`, `OK` coerenti | PASS |

![Esecuzione di DominioEConfigurazioneTest](../Immagini/test_dominio_configurazione_verde.png)

*Figura 11: `DominioEConfigurazioneTest` eseguito in Eclipse, 4 test su 4 superati in 0.436 secondi.*

### 4.11 Persistenza SQLite di turni e aree di servizio (`TurnoEAreaDAOTest.java`)

Test di integrazione aggiunto nel **WP12** per verificare su database SQLite reale `AreaServizioDAOImpl` e `TurnoDAOImpl` (`findByData`, `findByVolontario`, `findByMeseConDettagli` con join su area, mezzo, posizioni e requisiti, e `aggiorna` in transazione).

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-TDAO-01** | `testAreaServizioDAO_TrovaTutteLe16AreeECategorie()` | Lettura catalogo aree CRI da `schema.sql` | Query su `area_servizio` | Almeno 16 aree restituite e tutte e 5 le categorie (`DOM.3`) mappate correttamente | PASS |
| **TC-TDAO-02** | `testTurnoDAO_FindByDataVolontarioMeseEAggiorna()` | Ricerca e aggiornamento transazionale turni/posizioni | 3 turni di prova (con mezzo, senza mezzo, con requisiti `BLSD`) | Turni e dettagli caricati correttamente da SQLite; `aggiorna()` persiste stato `CONFERMATO`, rimozione mezzo e liberazione posizione | PASS |

### 4.12 Diramazioni e casi limite dei servizi (`ServiceCoperturaRamiTest.java`)

Suite unitaria aggiunta nel **WP12** per verificare i rami secondari (`null`, eccezioni `IllegalArgumentException`, turni notturni e controlli di guardia) in `RegolaRiposoMinimo`, `RegolaAssegnabilitaMezzo`, `TurnoService`, `AssenzaService`, `AuthService`, `MezzoService`, `SmartDispatchService` e `PasswordUtil`.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-RAM-01** | `testRegolaRiposoMinimoRamiSecondari()` | Costruttore vuoto, soglia negativa e intervallo negativo | Turno che inizia prima della fine del precedente | Fallback alla soglia di 8h; intervallo negativo bloccato con messaggio esplicito | PASS |
| **TC-RAM-02** | `testRegolaAssegnabilitaMezzoRamiNotturniENull()` | Turno `null`, senza mezzo, turno notturno `22:00–04:00` e senza DAO | Turni diurni/annullati/senza orario sullo stesso o su altro mezzo | Errori espliciti su parametri mancanti; nessuna falsa sovrapposizione su turno notturno | PASS |
| **TC-RAM-03** | `testTurnoServiceRamiNullSenzaMezzoEConfermaCapoturno()` | Parametri `null`, turno di sede senza mezzo, capoturno disattivo e mezzo guasto | Turno senza mezzo (`confermaTurno`) e turno con mezzo `FUORI_SERVIZIO` | Blocco su parametri nulli/disattivi/guasti; conferma riuscita per turno senza mezzo | PASS |
| **TC-RAM-04** | `testAssenzaServiceAuthMezzoServiceEPasswordUtil()` | Input null/vuoti su `PasswordUtil`, `AuthService`, `MezzoService` e `AssenzaService` con stub DAO | Email/password vuote, turni `CONCLUSO`/`ANNULLATO`, posizione altrui | Lancio `IllegalArgumentException` su parametri obbligatori; invocazione di `aggiornaAssegnazionePosizione` su annullamento valido | PASS |
| **TC-RAM-05** | `testSmartDispatchServiceCasiLimiteInMemoria()` | Utente disattivo, turno successivo a `< 8h` dopo turno notturno, parametri `null` | Turno notturno `22:00–04:00` seguito da turno alle 08:00 (4h di riposo) | Esclusione di utenti disattivi e con turno successivo ravvicinato; `false` su assegnazioni non valide | PASS |

![Esecuzione di ServiceCoperturaRamiTest](../Immagini/test_service_copertura_rami_verde.png)

*Figura 12: `ServiceCoperturaRamiTest` eseguito in Eclipse, 5 test su 5 superati in 2.324 secondi.*

------------------------------------------------------------------------

## 5. Tracciabilità tra requisiti e test

La tabella dice quali requisiti sono controllati dai test automatici e il relativo stato finale.

| Requisito | Descrizione | Test collegati | Stato |
|:----------------|:----------------|:----------------|:------------------:|
| DOM.1 | Almeno 8 ore di riposo tra due turni dello stesso volontario | TC-RIP-01..03, TC-LIM-05, TC-TUR-01, TC-TUR-03, TC-DSP-01, TC-RAM-01, TC-RAM-05 | Verificato |
| DOM.2 | Una qualifica è valida se non scade prima della data del turno | TC-DAO-01, TC-LIM-01, TC-LIM-04, TC-CONF-01, TC-TUR-02, TC-DSP-01 | Verificato |
| DOM.3 | 16 aree di servizio CRI raggruppate nelle 5 categorie | TC-TDAO-01, TC-DOM-01 | Verificato |
| DOM.5 | Stati del turno (Incompleto, Confermato, Operativo, Concluso, Annullato) | TC-DOM-02, TC-DOM-03 | Verificato |
| DOM.7 | Soglie configurabili (annullamento, scadenza qualifiche, parametri di bordo) | TC-RIP-03, TC-LIM-02, TC-DOM-04, TC-RAM-04 (parsing e uso parametrico; tabella DB in `schema.sql`) | Verificato |
| FUN.1 | Richiesta di autenticazione prima di accedere alle funzioni | TC-AUTH-01, TC-AUTH-02, TC-AUTH-03, TC-RAM-04 | Verificato |
| FUN.2 | Permessi per ruolo (Capoturno eredita il Volontario, Admin separato) | TC-AUTH-04, TC-CONF-01, TC-DSP-03 | Verificato |
| FUN.8 | Indicazione della copertura con tre livelli visivi (verde, giallo, rosso) | TC-DOM-02 | Verificato |
| FUN.10 | Permettere al volontario di iscriversi a una posizione libera | TC-TUR-01, TC-TUR-04 | Verificato |
| FUN.11 | Controllo di qualifiche e riposo prima dell'iscrizione | TC-RIP-01..03, TC-LIM-01..05, TC-TUR-01..03 | Verificato |
| FUN.12 | Messaggio che spiega quale requisito manca | TC-RIP-02, TC-RIP-04, TC-LIM-02, TC-TUR-02, TC-TUR-03, TC-RAM-01 | Verificato |
| FUN.13 | Permettere al volontario di annullare l'iscrizione a un turno non iniziato | TC-ASS-01, TC-ASS-02, TC-ASS-03, TC-RAM-04 | Verificato |
| FUN.14 | Ricerca sostituti se annullamento avviene entro la soglia (48 ore) | TC-ASS-01, TC-ASS-02, TC-DSP-01..03 | Verificato |
| FUN.19 | Verifica che l'equipaggio copra le posizioni obbligatorie con volontari idonei | TC-CONF-02, TC-CONF-03, TC-DOM-02 | Verificato |
| FUN.20 | Conferma del turno consentita solo con equipaggio conforme e mezzo disponibile | TC-CONF-01..03, TC-TUR-05..08, TC-RAM-03 | Verificato |
| FUN.21 | Mostra le carenze del turno se la conferma è bloccata | TC-CONF-02, TC-TUR-06..08 | Verificato |
| FUN.24 | Ricerca automatica dei volontari sostitutivi idonei (Smart Dispatch) | TC-DSP-01, TC-DSP-02, TC-RAM-05 | Verificato |
| FUN.25 | Assegnazione del sostituto proposto da parte del Capoturno | TC-DSP-03, TC-RAM-05 | Verificato |
| FUN.26 | Notifica agli utenti interessati in caso di assegnazione/sostituzione | TC-DSP-03 | Verificato |
| FUN.30 | Impostare stato di un mezzo (disponibile, manutenzione, fuori servizio) | TC-MEZ-02, TC-RAM-04 | Verificato |
| FUN.31 | Mezzo non disponibile se in manutenzione, fuori servizio o già impegnato | TC-TUR-05..08, TC-RAM-02 | Verificato |
| FUN.34 | Simulazione su richiesta dei parametri di bordo e segnalazione carenze | TC-MEZ-01, TC-DOM-04 | Verificato |
| NFR.1 | Funzionamento con Java 21 su Windows, Ubuntu e macOS | TC-DB-01 (percorso relativo del database). Il resto è provato a mano sui nostri PC | Parziale (GUI verificata manualmente in WP14) |
| NFR.2 | I dati restano salvati nel database locale | TC-DB-02, TC-DAO-01, TC-MEZ-02, TC-DSP-03, TC-TDAO-01, TC-TDAO-02 | Verificato |
| NFR.3 (rischio R1) | Nessun errore per accessi concorrenti al database | TC-DB-03 (`PRAGMA journal_mode` verificato `"wal"`) | Verificato |
| NFR.5 | Regole di dominio testate con JUnit, copertura della logica di business di almeno l'80% | Report JaCoCo, sezione 6 (`97%` istruzioni, `82–83%` rami, `96–100%` metodi) | Verificato |
| NFR.8 | Nessuna password memorizzata in chiaro nel database (SHA-256) | TC-AUTH-01, TC-RAM-04 | Verificato |

------------------------------------------------------------------------

## 6. Copertura del codice (JaCoCo)

La copertura finale si ottiene con `mvn clean test` (vedi sezione 3). I numeri riportati di seguito sono quelli misurati a chiusura del pacchetto WP12 sull'intera suite di 47 test.

| Package | Istruzioni | Rami | Linee coperte / totali | Metodi coperti / totali |
|:--------------|:-------------:|:-------------:|:-------------:|:-------------:|
| `it.unibg.smartrescue.service.validazione` | **97%** | **83%** | 83 / 86 | 16 / 16 |
| `it.unibg.smartrescue.service` | **97%** | **82%** | 274 / 283 | 47 / 49 |
| `it.unibg.smartrescue.model` | **95%** | **84%** | 467 / 499 | 177 / 193 |
| `it.unibg.smartrescue.util` | **89%** | **100%** | 11 / 13 | 1 / 1 |
| `it.unibg.smartrescue.dao` | **76%** | **65%** | 446 / 575 | 40 / 44 |
| `it.unibg.smartrescue.database` | **10%** | **10%** | 21 / 163 | 3 / 11 |
| `it.unibg.smartrescue.controller` | **0%** | **0%** | 0 / 1110 | 0 / 118 |
| **Totale progetto** | **41%** | **51%** | **1302 / 2729** | **284 / 432** |

![Report JaCoCo finale](../Immagini/report_jacoco_coverage_finale.png)

*Figura 13: report JaCoCo finale generato in `target/site/jacoco/index.html`.*

### 6.1 Commento ai risultati

-   **Logica di business (`service` e `service.validazione`).** Rispetto allo stato intermedio di MS2 (in cui `service.validazione` era al 96% delle istruzioni e al 75% dei rami), la Business Logic raggiunge il **97% delle istruzioni** su entrambi i package, **16 metodi su 16** (100%) su `service.validazione` e **47 su 49** (96%) su `service`, superando la soglia dell'80% prevista da NFR.5 anche sui rami (**83%** e **82%**).
-   **Model e util.** Il package `model` sale dal 42% al **95%** delle istruzioni e all'**84%** dei rami grazie ai test sul ciclo di vita di `Turno`, su `AreaServizio`, `Configurazione`, `Notifica` e `Dotazione`. `PasswordUtil` (`util`) è all'89% delle istruzioni e al 100% di rami e metodi.
-   **DAO.** Sale dal 52% al **76%** delle istruzioni (40 metodi coperti su 44, **91%**), coprendo tutti i DAO su SQLite (`UtenteDAOImpl`, `QualificaDAOImpl`, `NotificaDAOImpl`, `MezzoDAOImpl`, `TurnoDAOImpl`, `AreaServizioDAOImpl`); le parti non coperte corrispondono principalmente ai blocchi `catch (SQLException)` difensivi.
-   **Database e controller.** Su `DatabaseManager` la copertura è dell'85% delle istruzioni (i rami mancanti riguardano il caso limite di `schema.sql` non trovato); il 10% del package `database` è dovuto a `DemoDataSeeder`, che popola i dati dimostrativi per la GUI. Il package `controller` (0%) gestisce l'interfaccia grafica JavaFX ed è verificato tramite i test manuali di sistema e accettazione.

------------------------------------------------------------------------

## 7. Stato finale e collaudo

**Completati (MS2 – WP12)**

-   Tutte le 12 suite JUnit 5 (47 test) risultano verdi senza errori.
-   Copertura della Business Logic superiore all'80% su istruzioni, metodi e rami (`NFR.5`).
-   Verificati i DAO di turni, mezzi, utenti, qualifiche, notifiche e aree di servizio su SQLite.
-   Verificati i cambi di stato di `Turno`, `Configurazione` (`DOM.7`) e l'attivazione della modalità WAL in `AppTest`.

**Fase 4 (WP14 – Collaudo finale)**

-   Prove di sistema e accettazione a mano con l'interfaccia JavaFX sui tre sistemi operativi (Windows, Linux, macOS), seguendo gli scenari della sezione 8.4 del Project Plan: creazione/login degli account, composizione e conferma equipaggio di un'ambulanza, simulazione di un'assenza con Smart Dispatch e gestione flotta.
