# Smart Rescue System – Documento di testing

|          |                                                |
|:---------|:-----------------------------------------------|
| Titolo   | Smart Rescue System – Documento di testing     |
| Autori   | Derouich Sukaina, Frimane Karima, Laklaa Marwa |
| Data     | 4 dicembre 2026                                |
| Versione | 0.1 (bozza, stato della Milestone MS2)         |

------------------------------------------------------------------------

## 1. Introduzione

Questo documento descrive i test automatici scritti finora per Smart Rescue System: cosa controlla ogni test, con quali dati e che esito ha avuto. Riporta anche la copertura del codice misurata con JaCoCo.

Lo stato è quello della Milestone MS2 (logica di controllo funzionante). Le regole di validazione dei turni (compresi i casi limite), l'avvio del database e la persistenza di utenti e qualifiche sono già testate. Il resto del codice verrà coperto nei prossimi sprint.

Come scritto nel Project Plan (sezione 2.1), lavoriamo con un modello iterativo e incrementale: ogni parte viene testata con JUnit subito dopo averla scritta, senza aspettare la fine del progetto.

### 1.1 Obiettivi dei test

1.  Verificare le regole di dominio, in particolare il riposo minimo di 8 ore (DOM.1) e la validità delle qualifiche alla data del turno (DOM.2), così che il sistema non permetta equipaggi non a norma.
2.  Controllare che il database SQLite si apra con un percorso relativo e crei da solo le tabelle all'avvio (rischio R5 del Project Plan).
3.  Arrivare ad almeno l'80% di copertura sulla logica di business (requisito NFR.5).

### 1.2 Documenti collegati

-   [Project Plan](1-ProjectPlan.md): sezione 4.5 (procedure di testing), 6.1 (rischi), 8.3 (ambiente di prova), 9.2 (test con JUnit 5).
-   [Documento dei requisiti](2-Requisiti.md): requisiti FUN.11, FUN.12, regole DOM.1, DOM.2, DOM.7 e requisiti non funzionali NFR.1, NFR.2, NFR.3, NFR.5.
-   [Design](BOZZE%20DOCUMENTI/4-Design.md): pattern Strategy, Singleton e DAO.
-   [schema.sql](../codice/src/main/resources/schema.sql): le 11 tabelle del database.

------------------------------------------------------------------------

## 2. Tipi di test

Seguiamo quanto scritto nel Project Plan (sezione 4.5):

-   **Test unitari** con JUnit 5 sulla logica di business, per esempio il controllo delle 8 ore di riposo.
-   **Test di integrazione** tra i DAO e il database SQLite.
-   **Test di sistema e di accettazione**, fatti a mano da noi con l'interfaccia JavaFX. Sono previsti in Fase 4, quindi non sono ancora stati eseguiti.

Per ora abbiamo cinque suite: un test sull'avvio del database (4.1), un test di integrazione sui DAO di utente e qualifiche (4.2), i test unitari sulla regola del riposo minimo (4.3), i test sui casi limite della validazione (4.4) e i test d'integrazione per autenticazione, password e permessi di ruolo (4.5).

I package `model` (42%) e `dao` (52%) hanno una copertura bassa perché le classi sono state generate e collegate al database da poco. Li copriremo con i test dei DAO di turni e mezzi, con test sulle classi del model (per esempio i cambi di stato di `Turno`) e con quelli della Fase 3, come spiegato nella sezione 7.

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

Questa suite è stata scritta durante il WP3 (setup di repository, Maven e logging), prima delle classi di business. Serviva per controllare tre cose:

1.  Maven e Java 21 eseguono correttamente i test JUnit 5 in Eclipse.
2.  Il database non usa percorsi assoluti scritti nel codice (come `C:\Users\...` o `/home/...`), ma un percorso relativo (`jdbc:sqlite:smart_rescue.db`). Questo riduce il rischio R5 (build diverse sui vari computer).
3.  Alla prima connessione `DatabaseManager` esegue `schema.sql` e crea le tabelle.

| ID | Metodo | Cosa verifica | Risultato atteso | Esito |
|:-------------:|:--------------|:--------------|:--------------|:-------------:|
| TC-SAN-01 | `testSanityCheck()` | Che l'ambiente di test funzioni | `assertTrue(true)` | PASS |
| TC-DB-01 | `testDatabaseConnectionEmbedded()` | Connessione al database | `DatabaseManager.getConnection()` restituisce una connessione non nulla e aperta | PASS |
| TC-DB-02 | `testConnessioneEInizializzazioneTabelle()` | Creazione delle tabelle all'avvio | La tabella `area_servizio` esiste in `sqlite_master` | PASS |

Nota: `DatabaseManager` attiva la modalità WAL di SQLite (`PRAGMA journal_mode=WAL`) alla prima connessione, per ridurre il rischio R1 (database bloccato da accessi concorrenti). Per ora nessun test controlla il risultato di questo comando. Va aggiunto.

![Esecuzione di AppTest](../Immagini/test_database_apptest_verde.png)

*Figura 1: AppTest eseguito in Eclipse, 3 test su 3 superati, nessun errore.*

### 4.2 Persistenza di utenti e qualifiche (`UtenteQualificaDAOTest.java`)

Questa suite è del WP7 (dominio e persistenza). È un test di integrazione: usa i DAO veri e il database SQLite vero. Controlla che:

1.  `UtenteDAOImpl` e `QualificaDAOImpl` salvino e leggano i dati con `PreparedStatement`, senza mettere SQL nelle classi del model (sub-issue #48).
2.  La tabella `utente_qualifica`, che collega utenti e qualifiche, salvi le chiavi esterne insieme alle date di rilascio e di scadenza.

Prima e dopo il test l'utente di prova viene cancellato dal database, così il test si può ripetere.

| ID | Metodo | Dati di input | Risultato atteso | Esito |
|:-------------:|:--------------|:--------------|:--------------|:-------------:|
| TC-DAO-01 | `testRegistrazioneUtenteEAssociazioneBLSD()` | Volontario Mario Rossi (`mario.rossi.test@cri.it`), qualifica BLSD rilasciata il 15/01/2026, quindi con scadenza il 15/01/2028 (24 mesi) | Id utente generato maggiore di 0. L'utente si ritrova per email con nome e ruolo corretti. Il volontario ha 1 qualifica, BLSD, con la data di scadenza giusta. BLSD risulta valida al 01/12/2026 | PASS |

![Esecuzione di UtenteQualificaDAOTest](../Immagini/test_dao_utente_qualifica_verde.png)

*Figura 2: test sui DAO superato in 3.21 secondi. Nei log si vedono la registrazione dell'utente e l'associazione del brevetto BLSD.*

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

*Figura 3: test sulla regola del riposo minimo, 3 test su 3 superati in 0.475 secondi.*

### 4.4 Casi limite della validazione (CasiLimiteValidazioneTest`.java`)

Questa suite è stata scritta da Sukaina a chiusura del WP8 (sub-issue #51), dopo che le regole di validazione erano pronte.

I test della sezione 4.3 usano valori lontani dal limite (12 ore, 4 ore, 9 ore). Qui invece si prova esattamente sul limite e subito accanto, perché è lì che si sbaglia più spesso. L'errore tipico è scrivere `<` al posto di `<=` e fare un errore di uno. Per esempio, un riposo di 8 ore esatte deve essere valido, mentre uno di 7 ore e 59 minuti no. Questa tecnica si chiama analisi dei valori limite.

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---------:|---------------|:-------------|:-------------|:------------------|:-------:|
| TC-LIM-01 |  | Riposo di 8 ore esatte | Fine turno precedente 06:00, inizio nuovo turno 14:00 | `esito.isValido()` è true: il limite delle 8 ore è incluso | PASS |
| TC-LIM-02 |  | Riposo di 7 ore e 59 minuti | Fine 06:00, inizio 13:59 (manca 1 minuto) | `esito.isValido()` è false, il messaggio riporta i minuti mancanti | PASS |
| TC-LIM-03 |  | Turno notturno a cavallo della mezzanotte | Fine alle 23:00 del giorno 1, inizio alle 06:30 del giorno 2 (7 ore e 30 minuti) | `esito.isValido()` è false | PASS |
| TC-LIM-04 |  | Qualifica che scade vicino alla data del turno | Qualifica scaduta il giorno prima del turno e qualifica che scade il giorno del turno | Nel primo caso il volontario è bloccato, nel secondo la qualifica vale ancora (DOM.2) | PASS |
| TC-LIM-05 |  | Dati mancanti | Primo turno in assoluto (`fineUltimoTurno` nullo) oppure lista di turni vuota | Nessuna `NullPointerException`: la regola risponde in modo controllato | PASS |

![Esecuzione dei test sui casi limite](../Immagini/test_casi_limite_verde.png)

*Figura 4: test sui casi limite superati, 5 su 5.*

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

*Figura 5: test di autenticazione e permessi eseguito in Eclipse con esito 4/4 positivo su database SQLite reale.*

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

*Figura 6: suite di test WP10 su simulazione dotazioni, persistenza SQLite dei mezzi e segnalazione assenza eseguita in Eclipse, 5 test su 5 superati in 2.817 secondi.*

### 4.7 Conferma equipaggio da parte del Capoturno (`ConfermaCapoturnoTest.java`)

Questa suite chiude il pacchetto **WP9** (sub-issue #84 e #86) verificando il metodo in overload `TurnoService.confermaTurno(Utente capoturno, Turno turno)` prima della sua integrazione nella vista Capoturno. Controlla che solo un utente attivo con ruolo `CAPOTURNO` possa confermare il turno (`FUN.2`) e che la conferma venga bloccata se l'equipaggio ha posizioni obbligatorie scoperte (`FUN.19`, `FUN.20`, `FUN.21`).

| ID | Metodo | Scenario | Dati di input | Risultato atteso | Esito |
|:---:|:---|:---|:---|:---|:---:|
| **TC-CONF-01** | `testConfermaBloccataSeNonCapoturno()` | Volontario prova a confermare un turno completo | Utente `VOLONTARIO`, turno con equipaggio coperto | `esito.isValido() == false`, stato turno resta `INCOMPLETO` | PASS |
| **TC-CONF-02** | `testConfermaBloccataSeEquipaggioIncompleto()` | Capoturno prova a confermare un turno con posto scoperto | Utente `CAPOTURNO`, turno con 1 posizione vuota | `esito.isValido() == false`, messaggio indica equipaggio incompleto, stato resta `INCOMPLETO` | PASS |
| **TC-CONF-03** | `testConfermaRiuscitaDaCapoturnoConEquipaggioConforme()` | Capoturno conferma un turno a norma | Utente `CAPOTURNO`, turno `INCOMPLETO` con tutte le posizioni coperte | `esito.isValido() == true`, stato turno passa a `CONFERMATO` | PASS |

![Esecuzione di ConfermaCapoturnoTest](../Immagini/test_conferma_capoturno_verde.png)

*Figura 7: suite JUnit 5 sulla conferma equipaggio del Capoturno eseguita in Eclipse, 3 test su 3 superati in 0.743 secondi.*

------------------------------------------------------------------------

## 5. Tracciabilità tra requisiti e test

La tabella dice quali requisiti sono già controllati da qualche test e quali no. Una riga è "verificata" solo se i test coprono tutto il requisito, altrimenti è "parziale".

| Requisito | Descrizione | Test collegati | Stato |
|:----------------|:----------------|:----------------|:------------------:|
| DOM.1 | Almeno 8 ore di riposo tra due turni dello stesso volontario | TC-RIP-01, TC-RIP-02, TC-RIP-03, TC-LIM-01, TC-LIM-02, TC-LIM-03 | Verificato |
| DOM.2 | Una qualifica è valida se non scade prima della data del turno | TC-DAO-01, TC-LIM-04 (manca il caso di qualifica senza scadenza), TC-CONF-01 | Parziale |
| FUN.1 | Richiesta di autenticazione prima di accedere alle funzioni | TC-AUTH-01, TC-AUTH-02, TC-AUTH-03 | Verificato |
| FUN.2 | Permessi per ruolo (Capoturno eredita il Volontario, Admin separato) | TC-AUTH-04 | Verificato |
| FUN.11 | Controllo di qualifiche e riposo prima dell'iscrizione | TC-RIP-01, TC-RIP-02, TC-LIM-01...04 (le regole sono testate, ma non ancora collegate all'iscrizione) | Parziale |
| FUN.12 | Messaggio che spiega quale requisito manca | TC-RIP-02, TC-RIP-04, TC-LIM-02 | Parziale |
| FUN.13 | Permettere al volontario di annullare l'iscrizione a un turno non iniziato | TC-ASS-01, TC-ASS-02, TC-ASS-03 | Verificato (collegamento opzionale a `UtenteDAO` per SQLite) |
| FUN.14 | Ricerca sostituti se annullamento avviene entro la soglia (48 ore) | TC-ASS-01, TC-ASS-02 | Parziale (rilevazione ravvicinata e non ravvicinata testate; da agganciare a `SmartDispatchService`) |
| FUN.19 | Verifica che l'equipaggio copra le posizioni obbligatorie con volontari idonei | TC-CONF-02, TC-CONF-03 | Verificato |
| FUN.20 | Conferma del turno consentita solo con equipaggio conforme e mezzo disponibile | TC-CONF-01, TC-CONF-02, TC-CONF-03 | Verificato |
| FUN.21 | Mostra le carenze del turno se la conferma è bloccata | TC-CONF-02 | Verificato |
| FUN.30 | Impostare stato di un mezzo (disponibile, manutenzione, fuori servizio) | TC-MEZ-02 | Verificato |
| FUN.34 | Simulazione su richiesta dei parametri di bordo e segnalazione carenze | TC-MEZ-01 | Verificato |
| DOM.7 | Soglie configurabili (annullamento, scadenza qualifiche, parametri di bordo) | Nessuno | Da fare |
| NFR.1 | Funzionamento con Java 21 su Windows, Ubuntu e macOS | TC-DB-01 (percorso relativo del database). Il resto è provato a mano sui nostri PC | Parziale |
| NFR.2 | I dati restano salvati nel database locale | TC-DB-02, TC-DAO-01, TC-MEZ-02 | Verificato |
| NFR.3 (rischio R1) | Nessun errore per accessi concorrenti al database | Nessuno (la modalità WAL è attiva ma non testata) | Da fare |
| NFR.5 | Regole di dominio testate con JUnit, copertura della logica di business di almeno l'80% | Report JaCoCo, sezione 6 | In corso |
| NFR.8 | Nessuna password memorizzata in chiaro nel database (SHA-256) | TC-AUTH-01 | Verificato |

Sul requisito DOM.7: la soglia del riposo è già configurabile dal costruttore (TC-RIP-04), ma tra le soglie elencate in DOM.7 non c'è il riposo minimo. Per questo DOM.7 resta da fare e lo completeremo con i servizi di Fase 3.

------------------------------------------------------------------------

## 6. Copertura del codice (JaCoCo)

La copertura si ottiene con `mvn clean test` (vedi sezione 3). I numeri qui sotto sono quelli dello stato intermedio di MS2, misurati prima di aggiungere i test sui casi limite della sezione 4.4.

| Package | Istruzioni | Rami | Linee coperte / totali | Metodi coperti / totali |
|:--------------|:-------------:|:-------------:|:-------------:|:-------------:|
| `it.unibg.smartrescue.service.validazione` | 96% | 75% | 33 / 35 | 11 / 12 |
| `it.unibg.smartrescue.database` | 85% | 58% | 21 / 25 | 3 / 3 |
| `it.unibg.smartrescue.dao` | 52% | 34% | 88 / 174 | 11 / 16 |
| `it.unibg.smartrescue.model` | 42% | 43% | 189 / 473 | 62 / 184 |
| **Totale progetto** | 50% | 45% | 331 / 707 | 87 / 215 |

![Report JaCoCo intermedio](../Immagini/report_jacoco_coverage_intermedio.png)

*Figura 5: report JaCoCo generato in `target/site/jacoco/`, con il 96% sul package di validazione e l'85% su quello del database.*

### 6.1 Commento ai risultati

-   **Validazione (`service.validazione`).** È la parte più importante e ha il 96% delle istruzioni e 11 metodi su 12 coperti. I rami però sono al 75%, sotto l'obiettivo dell'80% del Project Plan (sezione 4.5, che parla di metodi e rami). I test sui casi limite (limite delle 8 ore, mezzanotte, dati nulli) servono proprio a coprire i rami che mancavano, quindi ci aspettiamo che questo dato salga nel prossimo report.
-   **Database.** Ha l'85% delle istruzioni ma solo il 58% dei rami. I rami scoperti sono probabilmente quelli di gestione degli errori, come il file `schema.sql` non trovato.
-   **Model e DAO.** Sono al 42% e al 52%. Il model contiene metodi di dominio come `conferma`, `avvia`, `chiudi` e `verificaDotazioni` che non hanno ancora test. Li copriremo con i test di Fase 2 e Fase 3 indicati nella sezione 7.
-   **Totale al 50%.** È normale a questo punto, perché i servizi applicativi e l'interfaccia non esistono ancora. L'obiettivo dell'80% di NFR.5 riguarda la logica di business, non tutto il progetto.

Dopo l'unione dei package di validazione e l'aggiunta dei test sui casi limite il report va rigenerato: tabella e figura di questa sezione verranno aggiornate.

------------------------------------------------------------------------

## 7. Prossimi passi

**Fine della Fase 2 (chiusura di MS2)**

-   Rigenerare il report JaCoCo e aggiornare la sezione 6.
-   Test dei DAO per turni e mezzi (sub-issue #46).
-   Test sui cambi di stato di `Turno` (`conferma`, `avvia`, `chiudi`, `annulla`) e sul metodo `verificaDotazioni` di `Mezzo`.
-   Un test che controlla che la modalità WAL sia attiva.

**Fase 3 (MS3)**

-   Test della ricerca e assegnazione dei sostituti (Smart Dispatch).
-   Test sulle soglie configurabili di DOM.7.
-   Collegamento opzionale di `AssenzaService` con `SmartDispatchService` e `NotificaDAO` per inviare avvisi al Capoturno in caso di annullamento ravvicinato.

**Fase 4 (MS4)**

-   Prove di accettazione a mano con l'interfaccia JavaFX, seguendo gli scenari della sezione 8.4 del Project Plan: creazione di un account, composizione dell'equipaggio di un'ambulanza, simulazione di un'assenza con riassegnazione.
-   Report JaCoCo finale, con lo screenshot della copertura della logica di business (WP12).
