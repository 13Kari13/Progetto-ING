
# Modelling 

## Use Case Diagram

Il diagramma dei casi d’uso definisce le funzionalità esposte dal sistema **Smart Rescue System** ai tre attori principali della sede operativa, raggruppate per livello di responsabilità: 

* **Volontario:** gestisce il proprio profilo e lo stato delle proprie qualifiche/brevetti, consulta il calendario dei turni, si iscrive alle posizioni disponibili nel rispetto dei vincoli di riposo e requisiti, e visualizza le notifiche operative. 
* **Capoturno:** monitora la copertura dei turni e la disponibilità dei mezzi e delle dotazioni di bordo, gestisce le assenze dell’ultimo minuto e utilizza la funzione di sostituzione rapida (*Smart Dispatch*) per assegnare volontari idonei alle posizioni scoperte. 
* **Amministratore:** eredita le capacità operative di gestione e amministra le anagrafiche di sistema (utenti, qualifiche, aree di servizio, flotta mezzi e parametri configurabili).

![[UserCase_Diagram_v4_pdf.pdf]]

## Class Diagram

![[diagramma_classi.svg]]
### Classi generate automaticamente da StarUML v5 e classi manuali

Dal Diagramma delle Classi (documenti/UML/Diagramma delle classi/diagramma_classi.mdj) sono state generate automaticamente da StarUML v5 le seguenti 19 entità Java nel package it.unibg.smartrescue.model (integrate con piccoli adattamenti manuali per gli import e i commenti Javadoc):

* **Classi di dominio generate (11):**
  AreaServizio, Configurazione, Dotazione, Mezzo, Notifica, PosizioneRequisito, PosizioneTurno, Qualifica, Turno, Utente, UtenteQualifica.
* **Enumerazioni generate (8):**
  CategoriaServizio, LivelloCopertura, RuoloUtente, StatoDotazione, StatoMezzo, StatoTurno, TipoMezzo, TipoNotifica.

#### Problemi emersi
Le classi generate contenevano però dei problemi:
* Generazione metodi void con return che davano errori nella compilazione (nell’immagine l’esempio del metodo simulaParametro() della classe Dotazione)
  ![[Metodi void.png]]
* Mancanza di importazione librerie per attributi: non sono state importate le librerie java.time.* per gli attributi LocalTime generando così errori nella compilazione (nell’immagine l’esempio della classe Mezzo)
  ![[Librerie time.png]]

Abbiamo risolto semplicemente togliendo i return null nei metodi void generati e importando, nelle classi che ne avevano bisogno, le librerie java.time.*.

#### Allineamento con il database SQLite (schema.sql)
Le 11 classi di dominio corrispondono 1-a-1 alle 11 tabelle definite in codice/src/main/resources/schema.sql, mantenendo gli stessi identificativi e nomi degli attributi in camelCase.

#### Classi sviluppate manualmente (non generate da StarUML)
* it.unibg.smartrescue.database.DatabaseManager: implementata manualmente per gestire la connessione Singleton al database SQLite embedded in modalità WAL e il logging tramite Log4j 2.
* Classi applicative di persistenza (DAO), logica di business/validazione (Service / Strategy), interfaccia grafica (Controller JavaFX) e suite di test (JUnit 5), i cui corpi dei metodi e le query SQL richiedono sviluppo manuale.

---

### State Machine Diagram

#### 1. Diagramma di Stato: Turno

Il ciclo di vita dell’entità Turno è modellato tramite una macchina a stati finiti (automa di Mealy) basata sull’enumerazione StatoTurno (INCOMPLETO, CONFERMATO, OPERATIVO, CONCLUSO, ANNULLATO). Le transizioni di stato sono governate da eventi applicativi o temporali, guardie di validazione sul dominio (Turno, PosizioneTurno, Utente, Mezzo) e invocazioni dei relativi metodi di business.

![[diagramma_stati_turno.svg]]
##### Stati del Ciclo di Vita (StatoTurno)

| Stato | Tipo | Descrizione e Invarianti |
| :--- | :--- | :--- |
| **INCOMPLETO** | Iniziale / Operativo | Stato assunto alla creazione del turno. Almeno una posizione obbligatoria dell’equipaggio è scoperta oppure non sono ancora soddisfatti i requisiti minimi (isEquipaggioConforme() == false). Contribuisce a segnalare criticità nel calcolo di LivelloCopertura (GIALLO o ROSSO). |
| **CONFERMATO** | Operativo | Raggiunto tramite Turno.conferma() quando tutte le posizioni obbligatorie sono coperte da volontari idonei e la composizione dell’equipaggio risulta conforme (isEquipaggioConforme() == true). Il turno contribuisce positivamente alla copertura (LivelloCopertura.VERDE). |
| **OPERATIVO** | Attivo | Stato assunto all’orario di inizio del servizio tramite Turno.avvia(). Il turno è in corso di svolgimento: equipaggio e mezzo sono impegnati e non sono più ammesse defezioni o annullamenti. |
| **CONCLUSO** | Finale | Stato terminale raggiunto al termine regolare della fascia oraria tramite Turno.chiudi(). Consolida lo storico del servizio svolto e termina il ciclo di vita dell’istanza (Final State). |
| **ANNULLATO** | Finale | Stato terminale raggiunto tramite Turno.annulla() in caso di cancellazione del servizio prima dell’avvio (da INCOMPLETO o da CONFERMATO). Eventuali posizioni già assegnate vengono liberate (liberaPosizione()). |
##### Transizioni, Guardie e Azioni

* **Inizializzazione (Initial $\rightarrow$ INCOMPLETO):** all'evento creaTurno, l'attributo stato viene inizializzato a INCOMPLETO.
* **Assegnazione parziale (INCOMPLETO $\rightarrow$ INCOMPLETO):** all'evento assegnaVolontario, verificati posizione libera (isLibera), qualifiche valide (verificaRequisiti) e riposo minimo di 8 ore (rispettaRiposoMinimo), se l'equipaggio non è ancora completo (NOT isEquipaggioConforme) viene eseguita l'azione assegnaVolontario lasciando il turno incompleto.
* **Completamento equipaggio (INCOMPLETO $\rightarrow$ CONFERMATO):** al soddisfacimento delle stesse guardie di idoneità e al raggiungimento dell'equipaggio minimo (isEquipaggioConforme), esegue assegnaVolontario e conferma().
* **Gestione assenze (CONFERMATO $\rightarrow$ INCOMPLETO):** all'evento segnalaAssenza, se viene meno la conformità dell'equipaggio (NOT isEquipaggioConforme), invoca liberaPosizione() e riporta il turno allo stato INCOMPLETO.
* **Avvio del servizio (CONFERMATO $\rightarrow$ OPERATIVO):** allo scattare di raggiuntaOraInizio, verificati equipaggio conforme (isEquipaggioConforme), disponibilità del mezzo (isDisponibile) e integrità delle dotazioni (verificaDotazione), avvia il servizio tramite avvia().
* **Chiusura del servizio (OPERATIVO $\rightarrow$ CONCLUSO):** all'evento raggiuntaOraFine, chiude il turno tramite chiudi() conducendolo allo stato finale.
* **Annullamento (INCOMPLETO / CONFERMATO $\rightarrow$ ANNULLATO):** all'evento annullaTurno prima dell'avvio, cancella il servizio tramite annulla() e, se il turno era già confermato, esegue anche liberaPosizione().

#### 2. Diagramma di Stato: Mezzo

Il ciclo di vita dell’entità Mezzo è modellato tramite una macchina a stati finiti basata sull’enumerazione StatoMezzo (DISPONIBILE, IN_SERVIZIO, IN_MANUTENZIONE, FUORI_SERVIZIO), che governa l’impiego operativo e lo stato manutentivo dei veicoli della flotta.
![[diagramma_stati_turno.svg]]

##### Stati del Ciclo di Vita (StatoMezzo)

| Stato               | Tipo                 | Descrizione e Invarianti                                                                                                                                                 |
| :------------------ | :------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **DISPONIBILE**     | Iniziale / Operativo | Stato assunto alla registrazione del veicolo o al termine di un servizio/manutenzione. Il mezzo è idoneo, libero e con dotazioni conformi (verificaDotazione() == true). |
| **IN_SERVIZIO**     | Attivo               | Stato assunto all’avvio di un turno operativo assegnato al veicolo. Il mezzo non può essere prenotato su altri turni sovrapposti (isDisponibile() == false).             |
| **IN_MANUTENZIONE** | Temporaneo           | Stato di fermo tecnico per manutenzione ordinaria, guasto o dotazioni non conformi. Il veicolo è escluso dalla pianificazione operativa.                                 |
| **FUORI_SERVIZIO**  | Finale               | Stato terminale assunto in caso di dismissione definitiva del mezzo (Final State).                                                                                       |

##### Transizioni, Guardie e Azioni

* **Inizializzazione (Initial $\rightarrow$ DISPONIBILE):** all’evento registraMezzo, l’attributo stato viene inizializzato a DISPONIBILE.
* **Assegnazione a turno attivo (DISPONIBILE $\rightarrow$ IN_SERVIZIO):** all’evento avviaTurno, verificata la disponibilità del mezzo (isDisponibile) e la conformità delle dotazioni (verificaDotazione), aggiorna lo stato tramite cambiaStato(IN_SERVIZIO).
* **Rientro dal servizio (IN_SERVIZIO $\rightarrow$ DISPONIBILE):** all’evento chiudiTurno, al termine regolare del servizio, riporta il mezzo disponibile tramite cambiaStato(DISPONIBILE).
* **Invio in manutenzione (DISPONIBILE / IN_SERVIZIO $\rightarrow$ IN_MANUTENZIONE):** all’evento segnalaManutenzione o segnalaGuasto, sospende l’operatività del veicolo tramite cambiaStato(IN_MANUTENZIONE).
* **Ripristino operatività (IN_MANUTENZIONE $\rightarrow$ DISPONIBILE):** all’evento completaManutenzione, verificata nuovamente l’integrità delle dotazioni (verificaDotazione), riammette il mezzo in flotta tramite cambiaStato(DISPONIBILE).
* **Dismissione (DISPONIBILE / IN_MANUTENZIONE $\rightarrow$ FUORI_SERVIZIO):** all’evento dismettiMezzo, imposta definitivamente cambiaStato(FUORI_SERVIZIO) conducendo allo stato finale.

#### 3. Diagramma di Stato: Dotazione

Il ciclo di vita dell’entità Dotazione è modellato tramite una macchina a stati finiti basata sull’enumerazione StatoDotazione (CONFORME, IN_SCADENZA, SCADUTA, DA_SOSTITUIRE), che monitora la validità temporale e l’integrità dei presidi sanitari installati a bordo dei mezzi.
![[diagramma_stati_dotazione.svg]]
##### Stati del Ciclo di Vita (StatoDotazione)

| Stato | Tipo | Descrizione e Invarianti |
| :--- | :--- | :--- |
| **CONFORME** | Iniziale / Operativo | Stato assunto alla registrazione o al rinnovo del presidio. La dotazione è integra, presente nella quantità richiesta e non scaduta (isConforme() == true). |
| **IN_SCADENZA** | Allerta | Stato di preavviso attivato quando la data di scadenza rientra nella soglia di attenzione configurata, pur restando temporaneamente utilizzabile (isScaduta() == false). |
| **SCADUTA** | Critico | Stato assunto al superamento della data di validità (isScaduta() == true). Rende non conforme la dotazione complessiva del mezzo (verificaDotazione() == false). |
| **DA_SOSTITUIRE** | Critico / Finale | Stato assunto in caso di guasto, consumo o quantità insufficiente (isConforme() == false). Richiede reintegro o dismissione definitiva (Final State). |

##### Transizioni, Guardie e Azioni

* **Inizializzazione (Initial $\rightarrow$ CONFORME):** all’evento registraDotazione, l’attributo stato viene inizializzato a CONFORME.
* **Avviso di prossima scadenza (CONFORME $\rightarrow$ IN_SCADENZA):** all’evento controlloScadenza, se il presidio non è ancora scaduto (NOT isScaduta) ma entra nella soglia di preavviso, aggiorna stato a IN_SCADENZA.
* **Superamento scadenza (CONFORME / IN_SCADENZA $\rightarrow$ SCADUTA):** all’evento controlloScadenza, al verificarsi della condizione isScaduta(), imposta stato = SCADUTA bloccando l’idoneità operativa del presidio.
* **Rilevazione anomalia o simulazione (CONFORME / IN_SCADENZA $\rightarrow$ DA_SOSTITUIRE):** all’evento segnalaAnomalia (o simulaParametro), se viene meno la conformità fisica o quantitativa (NOT isConforme), imposta stato = DA_SOSTITUIRE.
* **Rinnovo o reintegro (IN_SCADENZA / SCADUTA / DA_SOSTITUIRE $\rightarrow$ CONFORME):** agli eventi rinnovaDotazione o sostituisciDotazione, verificata nuovamente la conformità (isConforme), ripristina stato = CONFORME.


---
## Sequence Diagram

Il diagramma di sequenza **IscrizioneTurno_UC5** descrive l’interazione tra i layer architetturali durante il caso d’uso di iscrizione di un volontario a un turno operativo (UC5): 

* **Caricamento turno:** CalendarioView inoltra la selezione a IscrizioneController, che tramite TurnoService e PosizioneTurnoDAO interroga DatabaseManager per recuperare e mostrare le posizioni disponibili del turno. 
* **Validazione requisiti:** alla richiesta di iscrizione, TurnoService verifica l’idoneità del volontario (verificaRequisiti). Se i vincoli non sono rispettati, IscrizioneController mostra un messaggio di errore dettagliato sulla vista. 
* **Assegnazione atomica (alt salvataggioDB):** se i requisiti sono validi, PosizioneTurnoDAO esegue un aggiornamento condizionale su SQLite (UPDATE ... WHERE idVolontario IS NULL) per evitare conflitti concorrenti. Se la riga viene aggiornata (righeModificate == 1), l’iscrizione viene confermata e lo stato del turno aggiornato; in caso contrario, viene notificato che la posizione è già stata occupata.

![[IscrizioneTurno_UC5.pdf]]

---
## Activity Diagram

Il diagramma di attività descrive il flusso decisionale e i controlli di validazione eseguiti durante l’iscrizione di un volontario a un turno, suddiviso nelle tre partizioni **Volontario (UI)**, **Validazione Service** e **Database / DAO Layer**_

* **Controlli sequenziali di idoneità:** alla richiesta inoltrata dalla UI, il service verifica in cascata il rispetto del riposo minimo di 8 ore (DOM.1), il possesso delle qualifiche richieste da PosizioneTurno (DOM.2) e la loro validità alla data del turno (FUN.12)
* **Gestione esiti:** al primo vincolo non soddisfatto il flusso termina notificando alla UI la specifica causa di blocco; se tutti i controlli hanno esito positivo, il volontario viene assegnato, il layer DAO aggiorna copertura e stato del turno (INCOMPLETO / CONFERMATO) e viene inviata la notifica di conferma

![[ActivityDiagram.svg]]

---
## Component Diagram 

Il diagramma dei componenti rappresenta l’architettura **Component-based a 3 Layer** del sistema **Smart Rescue System**, basata sul disaccoppiamento tramite interfacce esplicite:

* **Presentation e IoT:** JavaFX Desktop GUI interagisce con la logica applicativa esclusivamente tramite l’interfaccia IService, mentre il Simulatore Telemetria IoT alimenta il sistema tramite ITelemetria
* **Business Logic e Persistenza:** il Service Layer orchestra le regole di dominio e delega l’accesso ai dati attraverso IDAO al DAO Persistence Layer, che comunica con SQLite Database (smart_rescue.db) tramite driver JDBC / SQL
* **Logging trasversale:** Log4j Framework viene utilizzato sia dal Service Layer sia dal DAO Persistence Layer per il tracciamento e l’audit di sistema

![[ComponentDiagram.svg.pdf]]

## Package Diagram

Il diagramma dei package mostra la suddivisione modulare del codice sorgente nel namespace *it.unibg.smartrescue* :
* **Separazione dei layer:** view si collega a controller, che delega a service; quest’ultimo gestisce le entità passive di model e interroga dao, il quale si appoggia a database (SQLite JDBC)
* **Assenza di cicli:** le dipendenze seguono un flusso rigorosamente unidirezionale (DAG) nel rispetto del principio ADP (*Acyclic Dependencies Principle*), garantendo isolamento tra interfaccia utente e persistenza e tracciamento centralizzato tramite org.apache.logging.log4j

![[PackageDiagram.svg.pdf]]

---
# Comunication Diagram

Il diagramma di comunicazione **CommunicationDiagram_SmartDispatch** illustra la collaborazione tra gli oggetti coinvolti nella ricerca e assegnazione rapida di un sostituto da parte del Capoturno:

* **Ricerca candidati idonei (messaggi 1–5):** alla selezione di una posizione scoperta su CapoturnoUI, TurnoController delega a SmartDispatchService il recupero dei requisiti da Turno e l’estrazione dei volontari compatibili tramite UtenteDAO, restituendo alla vista la lista dei candidati
* **Conferma e notifica (messaggi 6–8):** una volta confermato il sostituto, TurnoController finalizza l’assegnazione su Turno e attiva NotificaService per inviare l’avviso al volontario selezionato
![[CommunicationDiagram.svg]]
# Software Architecture

L'architettura di **Smart Rescue System** è progettata secondo uno stile **Component-based a 3 Layer** (Presentation, Business Logic, Data Access) integrato con il pattern architetturale **MVC**, al fine di garantire separazione delle responsabilità, manutenibilità e testabilità isolata dei moduli. 
### Architectural Views 

Per rappresentare il sistema da differenti punti di vista architetturali sono state adottate due viste complementari: 
* **Vista Logica / di Sviluppo (Package Diagram):** mostra l'organizzazione statica del codice sorgente nel namespace `it.unibg.smartrescue` (`view`, `controller`, `service`, `model`, `dao`, `database`). Le dipendenze seguono un grafo aciclico diretto (DAG) rigorosamente unidirezionale dall'alto verso il basso nel rispetto dell'*Acyclic Dependencies Principle (ADP)*, isolando completamente la GUI dalla persistenza. 
* **Vista a Componenti e Connettori (Component Diagram):** evidenzia i moduli eseguibili a runtime e i relativi connettori. La `JavaFX Desktop GUI` interagisce con il `Service Layer` esclusivamente tramite l'interfaccia `IService`, mentre il `Simulatore Telemetria IoT` comunica tramite `ITelemetria`. Il `Service Layer` delega l'accesso ai dati attraverso l'interfaccia `IDAO` al `DAO Persistence Layer`, il quale si connette a `SQLite Database (smart_rescue.db)` tramite driver `JDBC / SQL`. 
### Gestione delle Dipendenze Esterne (Maven) 

Il progetto utilizza **Apache Maven** per la gestione del ciclo di vita di build e delle librerie esterne: 

* **Apache Log4j 2 (`org.apache.logging.log4j`):** componente trasversale (*cross-cutting*) utilizzato nei layer `service`, `dao` e `database` per il tracciamento degli eventi operativi, degli errori SQL e dell'audit di sicurezza. 
* **SQLite JDBC (`org.xerial:sqlite-jdbc`):** driver relazionale per la persistenza su database locale embedded. * **JavaFX:** framework per la realizzazione dell'interfaccia grafica desktop. * **JUnit 5:** framework per i test unitari e di integrazione. ---
# Software Design pattern 



La progettazione dettagliata del sistema è documentata attraverso i diagrammi UML illustrati nelle sezioni precedenti (*Class Diagram*, *State Machine Diagram*, *Sequence Diagram*, *Communication Diagram* e *Activity Diagram*). 
### Design Pattern Applicati 

* **Singleton (`DatabaseManager`):** assicura che esista una sola istanza della classe preposta alla gestione della connessione verso il database SQLite embedded, centralizzando l'inizializzazione dello schema e prevenendo conflitti di accesso concorrente al file `.db`. 
* **Data Access Object — DAO (`it.unibg.smartrescue.dao`):** astrae e incapsula tutte le operazioni di accesso ai dati dietro interfacce dedicate (`IDAO`). I DAO traducono i record relazionali estratti tramite JDBC in oggetti del package `model`, mantenendo la logica di business indipendente dal DBMS sottostante. 
* **Model-View-Controller — MVC (con Service Layer):** disaccoppia la rappresentazione dei dati (`model`) dalla presentazione grafica (`view` FXML) e dalla gestione degli eventi utente (`controller`), delegando l'orchestrazione delle regole di dominio al livello `service`.
### Pattern Singleton: Gestione centralizzata della connessione (`DatabaseManager`)

Per l'accesso al database embedded **SQLite 3** è stato applicato il **Pattern Singleton** (GoF, creazionale) sulla classe `it.unibg.smartrescue.database.DatabaseManager`.

**Motivazione architetturale e mitigazione del rischio (R1):**  
A differenza dei DBMS client-server tradizionali, SQLite opera su un singolo file locale (`smart_rescue.db`). L'apertura di molteplici connessioni indipendenti in scrittura simultanea (ad esempio durante iscrizioni concorrenti o aggiornamenti dei parametri simulati dei mezzi) può generare errori di blocco del database (`SQLITE_BUSY`). Centralizzando l'oggetto `Connection` in un'unica istanza condivisa e sincronizzata si previene la creazione incontrollata di connessioni e si riducono i conflitti di accesso.

**Implementazione adottata in `DatabaseManager`:**
- **Costruttore privato (`private DatabaseManager()`):** impedisce a qualsiasi altra classe di istanziare direttamente nuovi gestori di connessione tramite `new`.
- **Istanza statica unica (`private static Connection connection = null`):** mantiene il riferimento condiviso alla connessione attiva verso il percorso relativo `jdbc:sqlite:smart_rescue.db`, garantendo la portabilità multipiattaforma (Windows, Linux, macOS).
- **Punto di accesso globale thread-safe (`public static synchronized Connection getConnection()`):** restituisce sempre la medesima connessione attiva (creandola solo al primo avvio o se risulta chiusa). La parola chiave `synchronized` assicura l'accesso mutuamente esclusivo tra thread diversi (es. thread JavaFX in background e thread applicativi).
- **Inizializzazione automatica e modalità WAL:** alla creazione della connessione, il Singleton esegue automaticamente `PRAGMA journal_mode=WAL;` (*Write-Ahead Logging*) per consentire letture e scritture concorrenti più fluide e richiama `initDatabase(connection)` per eseguire lo script `/schema.sql` all'avvio, tracciando ogni operazione tramite **Log4j 2**.

**Vantaggi ottenuti:** le implementazioni del layer DAO (`UtenteDAOImpl`, `QualificaDAOImpl`, `MezzoDAOImpl`, ecc.) non gestiscono credenziali o percorsi del file `.db`, ma si limitano a richiedere la connessione tramite `DatabaseManager.getConnection()`, rafforzando la separazione delle responsabilità prevista dall'architettura MVC. 
### Analisi della Complessità e Metriche del Codice *(da completare al termine dello sviluppo)* 

 **Analisi delle dipendenze tra package (`jdeps`):**
 
  L'analisi statica è stata eseguita sul bytecode compilato (`target/classes`) tramite lo strumento ufficiale del JDK 21 `jdeps`  (STAN IDE non funzionava) e poi convertito in immagine tramite lo strumento Graphviz Online: 
  
  ```bash
  jdeps -verbose:package -filter:none -dotoutput target/deps target/classes
  ```

Di seguito le metriche di accoppiamento e instabilità di Martin calcolate sulle dipendenze interne al namespace `it.unibg.smartrescue.*`:

|**Package**|**Dipendenze entranti (Ca)**|**Dipendenze uscenti (Ce)**|**Instabilità (I=Ca+CeCe​)**|**Ruolo / Note**|
|---|---|---|---|---|
|**`model`**|4 (`controller`, `service`, `service.validazione`, `dao`)|0|0.00|**Totalmente stabile:** entità di dominio prive di dipendenze verso gli altri layer.|
|**`database`**|2 (`controller`, `dao`)|1 (`service`)|0.33|Bassa instabilità; l'unica uscita verso `service` genera il ciclo.|
|**`dao`**|3 (`controller`, `service`, `service.validazione`)|2 (`database`, `model`)|0.40|Layer di persistenza intermedio e bilanciato.|
|**`service.validazione`**|2 (`controller`, `service`)|2 (`dao`, `model`)|0.50|Regole _Strategy_ isolate e riutilizzabili.|
|**`service`**|2 (`controller`, `database`)|3 (`dao`, `model`, `service.validazione`)|0.60|Logica applicativa; la freccia entrante da `database` è dovuta a `DemoDataSeeder`.|
|**`controller`**|0|5 (`service`, `service.validazione`, `dao`, `database`, `model`)|1.00|**Totalmente instabile:** punto d'ingresso GUI che orchestra i layer sottostanti.|

- **Coerenza architetturale:** il package `model` è completamente indipendente dagli altri strati ($Ce = 0$, $I = 0$), mentre `controller` è il livello più instabile ($Ca = 0$, $I = 1$) coerentemente con il modello MVC/a strati.
- **Nota sulla dipendenza circolare:** l'analisi ha rilevato un ciclo indiretto `service → dao → database → service`, causato da `DemoDataSeeder` (`database`) che richiama `AuthService` (`service`) per l'hashing SHA-256 delle password demo. Tale ciclo è stato poi risolto tramite il refactoring documentato in 6-Maintenance.md, spostando l'hashing nella classe indipendente PasswordUtil (package it.unibg.smartrescue.util).

**Complessità Ciclomatica di McCabe:**

  È stata calcolata la complessità ciclomatica $CV = e - n + p + 1$ (con $p = 1$ per un singolo metodo) sul metodo `RegolaRiposoMinimo.valida(...)` (`DOM.1`/`DOM.7`), costruendone il grafo di flusso di controllo (CFG):
  <img src="immagini/grafo_RegolaRiposoMinimo.png"alt="Grafo di controllo McCabe di RegolaRiposoMinimo.valida" width="140" >
  
  * **Calcolo strutturale (grafo ad alto livello, con condizioni composte come singolo nodo decisionale):**
    * **Nodi ($n$):** 7 (nodi 1, 2, 3, 4, 5, 6 e `FINE`)
    * **Archi ($e$):** 8
    * **Componenti connesse ($p$):** 1
    * **$CV = e - n + p + 1 = 8 - 7 + 1 + 1 = 3$** *(verifica: 2 `if` + 1 = 3 cammini linearmente indipendenti).*
  * *(Nota: scomponendo in corto circuito gli operatori `||` presenti nei due `if` — 4 condizioni nel primo `if` e 2 nel secondo — il numero di predicati atomici sale a 6, portando $CV_{atomica} = 6 + 1 = 7$, valore comunque inferiore alla soglia critica di McCabe $CV \le 10$.)*

  Di seguito un riepilogo della complessità strutturale (numero di istruzioni decisionali `if`/`for` + 1) dei principali metodi della logica di business:

| Classe.Metodo | Istruzioni decisionali (`if` / `for`) | CV strutturale | Soglia (<= 10) | Suite JUnit collegata |
| :--- | :---: | :---: | :---: | :--- |
| **`RegolaRiposoMinimo.valida(...)`** | 2 (`if`, `if`) | **3** | OK | `RegolaRiposoMinimoTest` |
| **`TurnoService.iscriviVolontario(...)`** | 5 (`if`, `if`, `for`, `if`, `if`) | **6** | OK | `TurnoServiceTest` / `SeriveCoperturaRamiTest` |
| **`SmartDispatchService.cercaSostitutiIdonei(...)`** | 4 (`if`, `if`, `for`, `if`) | **5** | OK | `SmartDispatchServiceTest` |
| **`RegolaAssegnabilitaMezzo.valida(...)`** | 7 (`if`, `if`, `if`, `if`, `if`, `if`, `if`) | **8** | OK | `TurnoServiceTest` / `SeriveCoperturaRamiTest` |

Tutti i metodi analizzati rientrano ampiamente nella soglia consigliata da McCabe (CV <= 10), confermando buona leggibilità, facilità di test e bassa propensione ai difetti.

* **Analisi di `SmartDispatchService.cercaSostitutiIdonei(...)` (`FUN.24`):**

<img src="immagini/grafo_cercaSostitutiIdonei.png" alt="Grafo di controllo McCabe di cercaSostitutiIdonei" width="350">

* **Nodi (n):** 9 (nodi 1, 2, 3, 4, 5, 6, 7, 8 e `FINE`)
* **Archi (e):** 12
* **Componenti connesse (p):** 1
* **CV = e - n + p + 1 = 12 - 9 + 1 + 1 = 5** *(verifica: 3 `if` + 1 `for` + 1 = 5 cammini linearmente indipendenti, coperti da `SmartDispatchServiceTest`).*

#### Complessità Ciclomatica aggregata per package (JaCoCo)

A completamento del calcolo strutturale sui singoli metodi critici, il report JaCoCo (`codice/target/site/jacoco/index.html`, conteggio atomico delle condizioni) mostra una complessità complessiva di **962** su **432 metodi** (media di **2,23** per metodo sull'intero progetto):

| Package | Classi | Metodi | Righe eseguibili (LOC) | Complessità atomica (`Cxty`) | Media `Cxty` / metodo |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `it.unibg.smartrescue.service.validazione` | 4 | 16 | 86 | 52 | 3,25 |
| `it.unibg.smartrescue.service` | 7 | 49 | 283 | 184 | 3,76 |
| `it.unibg.smartrescue.model` | 19 | 193 | 499 | 288 | 1,49 |
| `it.unibg.smartrescue.dao` | 7 | 44 | 575 | 112 | 2,55 |
| `it.unibg.smartrescue.database` | 2 | 11 | 163 | 44 | 4,00 |
| `it.unibg.smartrescue.util` | 1 | 1 | 13 | 4 | 4,00 |
| `it.unibg.smartrescue.controller` | 18 | 118 | 1.110 | 278 | 2,36 |
| **Totale progetto** | **58** | **432** | **2.729** | **962** | **2,23** |

#### Analisi Statica del Codice con PMD (`target/pmd.xml`)

L'analisi statica del codice sorgente (`src/main/java`) è stata eseguita tramite **PMD 7.7.0** (`maven-pmd-plugin 3.26.0`, target Java 21, `mvn pmd:pmd`). Lo strumento ha rilevato **0 violazioni critiche o bloccanti** (Priority 1 e 2), **0 anomalie di sicurezza o multithreading** e **23 violazioni minori** su 14 dei 39 file analizzati:

| Priorità PMD | Categoria (Ruleset) | Regola violata | Occorrenze | File coinvolti |
| :---: | :--- | :--- | :---: | :--- |
| **3 (Media)** | Best Practices | `UnusedPrivateMethod` | 3 | `LoginController` (1), `MainController` (2) |
| **3 (Media)** | Design | `CollapsibleIfStatements` | 3 | `PosizioneTurno` (1), `Utente` (1), `SmartDispatchService` (1) |
| **3 (Media)** | Error Prone | `EmptyCatchBlock` | 2 | `TurnoDAOImpl.aggiorna` (2) |
| **4 (Bassa)** | Code Style | `UnnecessaryImport` | 10 | `App` (3), `PosizioneRequisito` (2), `AreaServizio` (1), `Configurazione` (1), `Notifica` (1), `Qualifica` (1), `UtenteQualifica` (1) |
| **4 (Bassa)** | Code Style | `UselessParentheses` | 5 | `MainController` (4), `Dotazione` (1) |
| **Totale** | | | **23** | **14 file su 39 analizzati** |

**Valutazione delle segnalazioni rilevate:**
* **Falsi positivi JavaFX (`UnusedPrivateMethod`):** i 3 metodi privati segnalati (`LoginController.eseguiLogin`, `MainController.mostraAdminVolontari`, `MainController.eseguiLogout`) sono in realtà handler invocati dinamicamente tramite file `.fxml` (`@FXML`).
* **Artefatti generati da StarUML (`UnnecessaryImport`):** gli import `java.util.*` e `java.time.*` inutilizzati nelle classi di `model` derivano dal forward engineering iniziale e non influiscono sulla logica applicativa.
* **Miglioramenti per il refactoring (`#103`):** gli unici spunti tecnici reali riguardano l'accorpamento dei 3 `if` annidati (`CollapsibleIfStatements`) e la sostituzione dei 2 `EmptyCatchBlock` in `TurnoDAOImpl.aggiorna` con log dedicati tramite Log4j 2.
