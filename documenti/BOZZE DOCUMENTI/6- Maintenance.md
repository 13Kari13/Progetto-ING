
# Software Maintenance
# Smart Rescue System – Manutenzione e Refactoring

| | |
| :--- | :--- |
| **Titolo** | Smart Rescue System – Manutenzione e Refactoring |
| **Autori** | Derouich Sukaina, Frimane Karima, Laklaa Marwa |
| **Data** | 30 dicembre 2026 |
| **Versione** | 1.0 |

## 1. Analisi del sistema esistente (Reverse Engineering osservativo)

Il progetto è stato sviluppato *from scratch* in Java 21. Tuttavia, in fase iniziale è stata svolta un'attività di analisi funzionale e reverse engineering osservativo della piattaforma attualmente in uso presso la Croce Rossa Italiana (*Turnapp*), documentata in `1-ProjectPlan.md` (sez. 1.1), `2-Requisiti.md` (sez. 2.2) e `Qualifiche e regole turni.md`, per modellare fedelmente aree, qualifiche e regole reali superandone i limiti operativi.

## 2. Interventi di Manutenzione e Refactoring

In accordo con la classificazione di Lientz e Swanson, durante lo sviluppo iterativo e le revisioni delle Pull Request sono stati effettuati interventi di manutenzione **correttiva**, **adattiva** e **preventiva** (refactoring *white-box* senza alterare il comportamento esterno, verificato tramite i test JUnit 5):

### 2.1 Unificazione dell'interfaccia di validazione – PR #125 *(Manutenzione preventiva / Refactoring)*
* **Cattivo odore:** potenziale *codice duplicato* dovuto allo sviluppo parallelo di WP8 (PR #122 e PR #125).
* **Intervento:** unificazione nel package `it.unibg.smartrescue.service.validazione` di un'unica interfaccia `RegolaValidazioneStrategy` che restituisce `EsitoValidazione` comprensivo del motivo esplicito del blocco (`FUN.12`).
* **Beneficio:** eliminazione di duplicazioni e pieno rispetto del pattern *Strategy* (estendibilità senza modificare i chiamanti).

### 2.2 Esternalizzazione della soglia di riposo minimo – `DOM.7` *(Manutenzione preventiva / Refactoring)*
* **Problema:** la soglia di riposo minimo tra due turni (8 ore) era inizialmente cablata (*magic number*).
* **Intervento:** refactoring di `RegolaRiposoMinimo` per ricevere la soglia tramite costruttore (valore predefinito 8 ore).
* **Beneficio:** maggiore configurabilità e testabilità (verificata in `RegolaRiposoMinimoTest`).

### 2.3 Adeguamento del codice generato da StarUML v5 *(Manutenzione correttiva e adattiva)*
* **Problema:** le 19 entità generate automaticamente dal Diagramma delle Classi presentavano metodi `void` con `return null;` (es. `Dotazione.simulaParametro()`) e mancanza degli import `java.time.*` (es. `LocalTime` in `Mezzo`).
* **Intervento:** rimozione dei `return` impropri, inserimento degli import mancanti, pulizia delle classi ausiliarie delle *Association Class* e aggiunta dei Javadoc.
* **Beneficio:** compilabilità completa del package `model` e coerenza 1-a-1 con `schema.sql`.

### 2.4 Allineamento SQLite e compatibilità dei DAO *(Manutenzione correttiva e preventiva)*
* **Problema:** discrepanze tra i nomi di alcune colonne SQLite in `TurnoDAO` / `RegolaAssegnabilitaMezzo` e `schema.sql`; rischio di regressione sui test/implementazioni esistenti nell'aggiungere `findByMeseConDettagli` per la GUI.
* **Intervento:** allineamento puntuale delle query a `schema.sql` e dichiarazione di `findByMeseConDettagli` come metodo `default` nell'interfaccia DAO.
* **Beneficio:** integrazione della GUI senza regressioni sulle **9 suite JUnit 5** esistenti (`TurnoServiceTest` con `InMemoryTurnoDAO`, `SmartDispatchServiceTest`, ecc.).

### 2.5 Disaccoppiamento I/O su thread dedicato in JavaFX – #96 *(Manutenzione perfettiva / preventiva)*
* **Problema:** eseguire query SQLite sul thread grafico JavaFX esponeva l'interfaccia al rischio di freeze (`R2`, `NFR.4`).
* **Intervento:** spostamento delle operazioni DB sul thread asincrono `SmartRescue-DB-Worker` tramite `javafx.concurrent.Task`.
* **Beneficio:** maggiore reattività dell'interfaccia e separazione netta tra UI e accesso ai dati.

### 2.6 Configurabilità parametrica della regola di riposo minimo – `DOM.7` *(Manutenzione adattiva / Evolutiva)*
* **Problema:** La regola di riposo minimo tra i turni era inizialmente vincolata a una costante rigida (`final int ORE_RIPOSO_MINIMO = 8`), non conforme al requisito di flessibilità `DOM.7` e alle osservazioni emerse in sede di *code review*.
* **Intervento:** Refactoring di `RegolaRiposoMinimo` tramite l'introduzione del doppio costruttore (standard a 8 ore e parametrizzato per soglie personalizzate) e aggiornamento della suite di test unitari `RegolaRiposoMinimoTest`.
* **Beneficio:** Pieno rispetto del requisito non funzionale `DOM.7` e totale adattabilità del sistema a eventuali variazioni normative o disposizioni del comitato CRI.

### 2.7 Persistenza e integrazione dei mezzi su SQLite – WP10 *(Manutenzione correttiva / Evolutiva)*
* **Problema:** I moduli di gestione della flotta e delle dotazioni operavano inizialmente solo in memoria volatile (`RAM`), senza persistere le modifiche di stato o i parametri di bordo sul file di database `smart_rescue.db`.
* **Intervento:** Sviluppo della classe `MezzoDAOImpl` per la mappatura relazionale con le tabelle `mezzo` e `dotazione` definite nello `schema.sql`, con aggiunta del test di integrazione su SQLite reale in `MezzoAssenzaTest`.
* **Beneficio:** Salvataggio effettivo su file SQLite dei cambi di stato dei veicoli e della telemetria simulata, garantendo il rispetto del vincolo di persistenza `NFR.2` alla chiusura dell'applicazione.

## 3. Analisi delle dipendenze, debito tecnico e refactoring futuri

* **Rimozione della dipendenza circolare (`service → dao → database → service`):** l'analisi statica del bytecode con `jdeps` ha evidenziato un ciclo indiretto tra package (documentato in `4-Design.md`), dovuto al fatto che `DemoDataSeeder` (in `database`) richiama `AuthService` (in `service`) per l'hashing SHA-256. Come previsto dalla teoria del corso (Cap. 12), i cicli aumentano l'accoppiamento e complicano test isolati e riuso. Il debito tecnico può essere risolto spostando `DemoDataSeeder` in `service` oppure estraendo la funzione di hashing in una classe di utilità priva di dipendenze verso gli altri layer.
* **Scomposizione di `MainController.java` (*classe grande*):** allo stato attuale `MainController.java` (~71 KB) coordina gran parte delle viste della dashboard. Un futuro intervento di refactoring preventivo prevede di suddividerlo in controller più piccoli e coesi per singola vista (Calendario, Stato del turno, Profilo e Gestione Admin/Mezzi) per ridurre la complessità (WMC/RFC) e aumentare la coesione (LCOM)[cite: 24, 25].
