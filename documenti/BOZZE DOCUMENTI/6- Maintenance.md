
# Software Maintenance
# Smart Rescue System – Manutenzione e Refactoring

| | |
| :--- | :--- |
| **Titolo** | Smart Rescue System – Manutenzione e Refactoring |
| **Autori** | Derouich Sukaina, Frimane Karima, Laklaa Marwa |
| **Data** | 30 dicembre 2026 |
| **Versione** | 1.1 |

## 1. Analisi del sistema esistente (Reverse Engineering osservativo)

Il progetto è stato sviluppato *from scratch* in Java 21. Tuttavia, in fase iniziale è stata svolta un'attività di analisi funzionale e reverse engineering osservativo della piattaforma attualmente in uso presso la Croce Rossa Italiana (*Turnapp*), documentata in `1-ProjectPlan.md` (sez. 1.1), `2-Requisiti.md` (sez. 2.2) e `Qualifiche e regole turni.md`, per modellare fedelmente aree, qualifiche e regole reali superandone i limiti operativi.

## 2. Interventi di Manutenzione e Refactoring

In accordo con la classificazione di Lientz e Swanson, durante lo sviluppo iterativo e le revisioni delle Pull Request sono stati effettuati interventi di manutenzione **correttiva**, **adattiva** e **preventiva** (refactoring *white-box* senza alterare il comportamento esterno, verificato tramite la suite di 35 test unitari JUnit 5):

### 2.1 Unificazione dell'interfaccia di validazione – PR #125 *(Manutenzione preventiva / Refactoring)*
* **Cattivo odore:** potenziale *codice duplicato* dovuto allo sviluppo parallelo di WP8 (PR #122 e PR #125) con due package distinti (`validazione` e `validation`).
* **Intervento:** unificazione nel package `it.unibg.smartrescue.service.validazione` di un'unica interfaccia `RegolaValidazioneStrategy` che restituisce `EsitoValidazione` comprensivo del motivo esplicito del blocco (`FUN.12`).
* **Beneficio:** eliminazione di duplicazioni strutturali e pieno rispetto del pattern *Strategy* (estendibilità aperta a nuove regole senza modificare i chiamanti).

### 2.2 Esternalizzazione e configurabilità della soglia di riposo minimo – `DOM.1`, `DOM.7` *(Manutenzione adattiva / Refactoring)*
* **Problema:** la soglia di riposo minimo tra due turni consecutivi era inizialmente cablata come costante rigida (*magic number* a 8 ore).
* **Intervento:** refactoring di `RegolaRiposoMinimo` con introduzione di doppio costruttore (standard a 8 ore e parametrizzato per soglie personalizzate da configurazione).
* **Beneficio:** piena aderenza al vincolo di flessibilità `DOM.7` e totale testabilità dei casi limite su soglie configurabili in `RegolaRiposoMinimoTest`.

### 2.3 Adeguamento del codice generato da StarUML v5 *(Manutenzione correttiva e adattiva)*
* **Problema:** le 19 entità generate automaticamente dal Diagramma delle Classi presentavano metodi `void` con `return null;` improprio (es. `Dotazione.simulaParametro()`) e assenza degli import di `java.time.*` (es. `LocalTime` in `Mezzo`).
* **Intervento:** rimozione dei `return` impropri, inserimento degli import mancanti, pulizia delle classi ausiliarie delle *Association Class* e documentazione Javadoc uniforme.
* **Beneficio:** compilabilità completa e priva di warning del package `model`, garantendo coerenza 1-a-1 con `schema.sql`.

### 2.4 Allineamento SQLite e compatibilità dei DAO *(Manutenzione correttiva e preventiva)*
* **Problema:** discrepanze di nomenclatura delle colonne tra entità e query SQL in `TurnoDAO` / `RegolaAssegnabilitaMezzo`; rischio di regressione durante l'integrazione di metodi per la GUI come `findByMeseConDettagli`.
* **Intervento:** allineamento puntuale delle query SQL al file `schema.sql` e dichiarazione di metodi `default` nelle interfacce DAO.
* **Beneficio:** integrazione trasparente della GUI JavaFX senza alcuna regressione sulle suite di test JUnit 5.

### 2.5 Disaccoppiamento I/O su thread dedicato in JavaFX – #96 *(Manutenzione perfettiva / preventiva)*
* **Problema:** l'esecuzione di query SQLite e computazioni sul thread principale della GUI esponeva l'interfaccia a freeze temporanei (`R2`, `NFR.4`).
* **Intervento:** esecuzione asincrona delle operazioni di I/O e business logic su thread di background (`SmartRescue-DB-Worker`) mediante `javafx.concurrent.Task`, aggiornando la View tramite `Platform.runLater()`.
* **Beneficio:** interfaccia grafica fluida e reattiva, con netta separazione tra thread UI e layer di persistenza.

### 2.6 Persistenza e integrazione della flotta su SQLite – WP10 *(Manutenzione correttiva / Evolutiva)*
* **Problema:** i moduli della flotta e delle dotazioni operavano originariamente solo in memoria volatile, senza salvataggio persistente dello stato o della telemetria simulata.
* **Intervento:** implementazione di `MezzoDAOImpl` per la persistenza su file `smart_rescue.db` (tabelle `mezzo` e `dotazione`) e collaudo con test di integrazione in `MezzoAssenzaTest`.
* **Beneficio:** persistenza effettiva su database locale conforme al requisito `NFR.2`.

### 2.7 Risoluzione del ciclo tra package tramite estrazione di `PasswordUtil` *(Manutenzione preventiva / Architetturale)*
* **Cattivo odore:** dipendenza ciclica `database → service → dao → database` rilevata dall'analisi `jdeps`, causata da `DemoDataSeeder` (`database`) che invocava `AuthService` (`service`) per l'hashing delle password demo.
* **Intervento:** estrazione della funzione statica di hashing SHA-256 nella nuova classe `it.unibg.smartrescue.util.PasswordUtil` (package di utilità foglia senza dipendenze verso i layer applicativi). Sia `AuthService` che `DemoDataSeeder` ora fanno riferimento a `PasswordUtil`.
* **Beneficio:** eliminazione del ciclo architetturale e rispetto rigoroso dell'*Acyclic Dependencies Principle* (ADP).

### 2.8 Eliminazione della duplicazione temporale inizio/fine turno – WP12 (#103) *(Refactoring: Extract & Move Method)*
* **Cattivo odore:** *Duplicated Code* e violazione del principio di *Information Expert*. Il calcolo di `LocalDateTime` di inizio e fine turno (compresa la gestione del superamento della mezzanotte con `plusDays(1)`) era duplicato in tre classi differenti: `Utente.rispettaRiposoMinimo`, `SmartDispatchService.rispettaDisponibilitaERiposo` e `TurnoService`.
* **Intervento:** estrazione e centralizzazione della logica nei metodi `calcolaInizioDateTime()` e `calcolaFineDateTime()` direttamente all'interno della classe proprietaria dei dati `Turno.java`. Tutte le classi chiamanti sono state rifattorizzate per delegare il calcolo a `Turno`.
* **Beneficio:** eliminazione completa del codice duplicato, punto unico di manutenzione per le regole temporali dei turni e zero regressioni sui 35 test della suite.

## 3. Analisi delle dipendenze, debito tecnico e refactoring futuri

* **Ciclo tra package risolto:** il ciclo `database → service` originariamente rilevato da `jdeps` è stato neutralizzato con l'introduzione di `it.unibg.smartrescue.util.PasswordUtil`, rendendo il grafo delle dipendenze un DAG rigoroso.
* **Scomposizione futura di `MainController.java` (*Large Class*):** `MainController.java` coordina gran parte delle viste della dashboard. Una futura evoluzione prevede la scomposizione in controller dedicati (uno per tab/area funzionale: Calendario, Gestione Turno, Profilo, Flotta) per ridurre complessità ciclomatica (WMC/RFC) e massimizzare la coesione (LCOM).