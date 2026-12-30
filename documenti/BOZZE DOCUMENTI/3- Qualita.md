# Software Quality

# Smart Rescue System – Obiettivi e Metriche di Qualità

| | |
| :--- | :--- |
| **Titolo** | Smart Rescue System – Documento delle Qualità Software |
| **Autori** | Derouich Sukaina, Frimane Karima, Laklaa Marwa |
| **Data** | 30 dicembre 2026 |
| **Versione** | 1.0 |
| **Riferimento Issue** | WP13 (#13) – Sub-issue #105 |

---

## 1. Modello di Qualità del Software (ISO/IEC 9126)

In accordo con la pianificazione del progetto (*Project Plan*, sez. 9.5) e con la specifica dei requisiti (*2-Requisiti.md*, sez. 7.1), il team ha adottato il modello di qualità **ISO/IEC 9126** come guida metodologica per lo sviluppo, la verifica e il collaudo di **Smart Rescue System**.

Il modello articola la qualità del software in sei caratteristiche principali, declinate ciascuna in metriche misurabili e strategie di verifica implementate nel sistema:

* **Funzionalità:** accuratezza delle regole di dominio, sicurezza d'accesso tramite credenziali cifrate e interoperabilità tra moduli.
* **Affidabilità:** tolleranza ai guasti, gestione della concorrenza su SQLite in modalità WAL e tracciabilità con Log4j 2.
* **Usabilità:** messaggi diagnostici dettagliati in caso di blocco, separazione per aree di servizio e calendario visivo a semafori.
* **Efficienza:** reattività dell'interfaccia JavaFX garantita dal disaccoppiamento I/O su thread asincrono dedicato e footprint ridotto.
* **Manutenibilità:** architettura modulare MVC a tre layer, pattern Strategy per le regole di validazione e copertura test automatizzata >80%.
* **Portabilità:** indipendenza dall'hardware e dal sistema operativo collaudata su Windows, Linux e macOS.

---

## 2. Dettaglio delle Caratteristiche di Qualità

### 2.1 Funzionalità (*Functionality*)

La capacità del software di fornire funzioni che soddisfano le esigenze operative esplicite e implicite della sede della Croce Rossa Italiana.

* **Accuratezza (*Accuracy*):**
  * *Obiettivo:* prevenire qualsiasi formazione non conforme o violazione dei regolamenti sanitari (`FUN.11`, `DOM.1`, `DOM.2`).
  * *Implementazione:* applicazione deterministica delle regole di validazione (possesso e validità temporale dei brevetti CRI/patenti, vincolo insuperabile di 8 ore di riposo tra turni consecutivi, controllo disponibilità del mezzo).
  * *Verifica:* 35 test unitari JUnit 5 automatizzati con esito positivo al 100% prima di ogni merge, inclusa la suite sui casi limite `CasiLimiteValidazioneTest` (es. riposo a 7h59m vs 8h00m, turni notturni oltre mezzanotte, brevetti scaduti il giorno stesso del turno).

* **Sicurezza d'accesso (*Security*):**
  * *Obiettivo:* protezione delle credenziali e segregazione dei ruoli operativi (`FUN.1`, `FUN.2`, `NFR.8`).
  * *Implementazione:* hashing crittografico unidirezionale SHA-256 gestito da `it.unibg.smartrescue.util.PasswordUtil` (nessuna password in chiaro su database né nei log). Controllo centralizzato dei permessi in `SessioneUtente` per i tre ruoli (*Volontario*, *Capoturno*, *Amministratore*).

* **Interoperabilità interna (*Interoperability*):**
  * *Obiettivo:* cooperazione fluida e disaccoppiata tra moduli eterogenei.
  * *Implementazione:* interazione tra GUI e logica applicativa mediata da contratti espliciti (`IService`), layer di persistenza incapsulato dietro `IDAO` e algoritmo *Smart Dispatch* che interroga sia i DAO sia le strategie di validazione.

---

### 2.2 Affidabilità (*Reliability*)

La capacità del software di mantenere un livello specificato di prestazioni in condizioni definite e in caso di accessi concorrenti o errori di I/O.

* **Maturità e tolleranza ai guasti (*Fault Tolerance*):**
  * *Obiettivo:* prevenire chiusure anomale dell'applicazione (*crash*) e blocchi del database (`R1`, `NFR.3`).
  * *Implementazione:*
    * Accesso a SQLite centralizzato tramite Pattern Singleton in `DatabaseManager`, con apertura dell'unica connessione in modalità **WAL** (*Write-Ahead Logging*) per consentire letture e scritture concorrenti senza generare `SQLITE_BUSY`.
    * Vincoli dichiarativi di integrità relazionale nello `schema.sql` (`PRAGMA foreign_keys = ON;`, vincoli `CHECK`, chiavi univoche) per garantire la coerenza atomica dei dati.

* **Recuperabilità e tracciabilità (*Recoverability / Auditability*):**
  * *Obiettivo:* persistenza sicura dei dati tra sessioni di utilizzo (`NFR.2`) e ricostruzione degli eventi operativi (`NFR.7`).
  * *Implementazione:* framework **Apache Log4j 2** integrato su tutti i layer (`service`, `dao`, `database`), con tracciamento strutturato dei login, iscrizioni, conferme turni, variazioni stato flotta e di ogni eccezione SQL intercettata.

---

### 2.3 Usabilità (*Usability*)

La comprensibilità, apprendibilità e facilità di utilizzo dell'interfaccia grafica da parte del personale volontario CRI.

* **Comprensibilità e messaggi diagnostici (*Understandability*):**
  * *Obiettivo:* eliminare la frustrazione del blocco opaco riscontrata nel gestionale preesistente *Turnapp* (`FUN.12`, `GUI.6`).
  * *Implementazione:* in caso di rifiuto dell'iscrizione o della conferma turno, l'oggetto `EsitoValidazione` fornisce all'interfaccia un messaggio in italiano chiaro e circostanziato (es. *"Requisiti non soddisfatti: qualifica PAT_CRI_EM mancante o scaduta in data..."* oppure *"Riposo minimo insufficiente: richiesto intervallo di almeno 8 ore. Mancano 2 ore e 15 minuti"*).

* **Operatività ed ergonomia visiva (*Operability*):**
  * *Obiettivo:* visione immediata dello stato della sede senza sovraccaricare l'utente (`FUN.6`, `FUN.8`, `GUI.4`).
  * *Implementazione:*
    * Separazione delle attività per aree di servizio dedicate (*Emergenza 118*, *Eventi e Ambulatori*, *Sociale*, *Logistica e Centralino*, *Mense*).
    * Calendario mensile a semafori con codifica visiva immediata: **Verde** (turno confermato con equipaggio completo), **Giallo** (turno con posizioni parzialmente coperte), **Rosso** (turno scoperto o con criticità di mezzo/qualifiche).
    * Navigazione contestualizzata: la barra laterale adatta automaticamente le sezioni disponibili al ruolo dell'utente autenticato (con caricamento dati demo per test immediato tramite `DemoDataSeeder`).

---

### 2.4 Efficienza (*Efficiency*)

Il rapporto tra il livello di prestazioni del software e la quantità di risorse impiegate.

* **Reattività dell'interfaccia utente (*Time Behavior*):**
  * *Obiettivo:* prevenire il blocco del thread grafico JavaFX durante operazioni onerose di I/O su database o calcoli di algoritmo (`R2`, `NFR.4`, `GUI.13`).
  * *Implementazione:* disaccoppiamento architetturale tramite thread asincrono dedicato `SmartRescue-DB-Worker` e classi `javafx.concurrent.Task`, aggiornando i nodi dell'interfaccia tramite `Platform.runLater()`.
  * *Risultato verificato:* apertura delle viste, filtri del calendario e ricerca dei sostituti con tempi di risposta immediati (< 0.2 secondi) nei collaudi manuali.

* **Utilizzo delle risorse (*Resource Utilization*):**
  * *Obiettivo:* garantire leggerezza e avvio rapido su postazioni hardware con risorse limitate.
  * *Implementazione:* database relazionale locale embedded **SQLite 3** privo di server database esterno residente in memoria, garbage collection ottimizzata e footprint ridotto della JVM Java 21.

---

### 2.5 Manutenibilità (*Maintainability*)

La facilità con cui il software può essere modificato, corretto, rifattorizzato o esteso in futuro.

* **Analizzabilità e modularità (*Analyzability / Modularity*):**
  * *Obiettivo:* eliminare l'accoppiamento tra i componenti e garantire un'architettura estendibile (`RNF-10`).
  * *Implementazione:*
    * Architettura **MVC a tre livelli** con layer di servizio intermedio (`service`).
    * Pattern **Strategy** per le regole di validazione (possibilità di aggiungere nuovi vincoli CRI implementando `RegolaValidazioneStrategy` senza toccare `TurnoService`).
    * Risoluzione preventiva del debito tecnico e delle dipendenze cicliche tra package (`jdeps`), estraendo le classi di utilità (`PasswordUtil`) e centralizzando le computazioni temporali in `Turno.java` (rif. `6- Maintenance.md`, sez. 2.8).

* **Testabilità e copertura del codice (*Testability*):**
  * *Obiettivo:* garantire una copertura minima superiore all'80% sulla Business Logic (`NFR.5`, Project Plan sez. 4.5).
  * *Risultato misurato con JaCoCo:*
    * Package `it.unibg.smartrescue.service`: **89%** instruction coverage, **100%** method coverage.
    * Package `it.unibg.smartrescue.service.validazione`: **88%** instruction coverage, **100%** method coverage.
    * Package `it.unibg.smartrescue.util`: **82%** instruction coverage, **100%** method coverage.
    * Totale di **35 test unitari e di integrazione** automatizzati (100% superati).

---

### 2.6 Portabilità (*Portability*)

La capacità del software di essere eseguito su differenti ambienti e sistemi operativi senza richiedere modifiche al codice.

* **Adattabilità multipiattaforma (*Adaptability*):**
  * *Obiettivo:* piena conformità con il vincolo del corso di indipendenza dal sistema operativo (`NFR.1`, `RNF-13`).
  * *Implementazione:* utilizzo esclusivo di percorsi relativi (`jdbc:sqlite:smart_rescue.db`), configurazione standard Maven con Java 21 e assenza di chiamate dipendenti dal sistema operativo.
  * *Collaudo multipiattaforma effettuato con successo sulle postazioni del team:*
    1. **Windows 10 / 11** (64-bit);
    2. **Ubuntu Linux** (22.04 / 24.04 LTS 64-bit);
    3. **macOS** (architettura Apple Silicon / ARM).

* **Installabilità ed esportabilità (*Installability*):**
  * *Obiettivo:* importazione diretta in Eclipse IDE senza configurazioni manuali da parte dei docenti (`RNF-14`).
  * *Implementazione:* inclusione dei file `.project` e `.classpath` nel repository e automazione completa delle dipendenze tramite `pom.xml`.

---

## 3. Matrice di Sintesi: Obiettivi, Requisiti e Verifica

| Caratteristica ISO 9126 | Requisiti di Riferimento | Meccanismo Tecnico Adottato | Metodo di Verifica |
| :--- | :--- | :--- | :--- |
| **Funzionalità** | `FUN.1`, `FUN.2`, `FUN.11`, `DOM.1`, `DOM.2` | Strategy Pattern (`RegolaValidazioneStrategy`), Hashing SHA-256 (`PasswordUtil`) | 35 test JUnit 5, `CasiLimiteValidazioneTest` |
| **Affidabilità** | `NFR.2`, `NFR.3`, `NFR.7`, `R1` | Singleton `DatabaseManager`, SQLite WAL, Log4j 2 | `AppTest`, `UtenteQualificaDAOTest`, `MezzoAssenzaTest` |
| **Usabilità** | `FUN.6`, `FUN.8`, `FUN.12`, `GUI.4`, `GUI.6` | `EsitoValidazione` diagnostico, calendario a semafori per area | Collaudo manuale GUI JavaFX su 3 scenari |
| **Efficienza** | `NFR.4`, `R2`, `GUI.13` | Thread asincrono `javafx.concurrent.Task` (`Platform.runLater`) | Profiling reattività GUI, test di carico locale |
| **Manutenibilità** | `NFR.5`, `NFR.9`, `DOM.7` | MVC, DAO, Strategy, Acyclic Dependencies (ADP), refactoring orari in `Turno` | JaCoCo coverage (>80% su service), `jdeps` |
| **Portabilità** | `NFR.1`, `RNF-13`, `RNF-14` | JDK 21, percorsi relativi, Maven standard | Collaudo cross-platform su Windows, Linux e macOS |
