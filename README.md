<div align="center">

![Smart Rescue System](https://img.shields.io/badge/%E2%9C%9A_SMART_RESCUE_SYSTEM-Croce_Rossa_Italiana-C62828?style=for-the-badge)

**Gestione operativa di turni, qualifiche salvavita e flotta mezzi per una sede CRI**

*Corso di Ingegneria del Software · A.A. 2026/2027 · Università degli Studi di Bergamo*

<br>

![Java](https://img.shields.io/badge/Java-21-C62828?style=flat-square&logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/GUI-JavaFX_21-37474F?style=flat-square)
![Maven](https://img.shields.io/badge/Build-Maven_3-C62828?style=flat-square&logo=apachemaven&logoColor=white)
![SQLite](https://img.shields.io/badge/DB-SQLite_3-37474F?style=flat-square&logo=sqlite&logoColor=white)
![JUnit5](https://img.shields.io/badge/Test-35%2F35_superati-2E7D32?style=flat-square&logo=junit5&logoColor=white)
![Log4j2](https://img.shields.io/badge/Log-Log4j_2-37474F?style=flat-square)

<br>

[Il progetto](#il-progetto) · [Ruoli utente](#ruoli-utente) · [Avvio rapido](#come-importare-e-avviare-il-progetto) · [Account di prova](#account-di-prova) · [Stack tecnologico](#stack-tecnologico) · [Team](#team-e-corso)

</div>

---

## Il progetto

**Smart Rescue System** è un'applicazione desktop nata dall'analisi dell'esperienza reale di volontariato in Croce Rossa per superare i quattro limiti principali del gestionale attualmente in uso (*Turnapp*):

| Limite riscontrato in *Turnapp* | Come lo risolve *Smart Rescue System* |
| :--- | :--- |
| **Blocco senza spiegazione** | Verifica patenti, brevetti e **8 ore minime di riposo** indicando esattamente quale requisito manca o è scaduto (con data) |
| **Assenze gestite a mano** | Cancellazione autonoma e ricerca automatica dei sostituti idonei (*Smart Dispatch*) per annullamenti ravvicinati |
| **Controllo limitato sui mezzi** | Blocca la conferma se il mezzo è indisponibile o in manutenzione e monitora le dotazioni (es. ossigeno) via telemetria simulata |
| **Servizi poco distinguibili** | Attività divise per macro-area (*Emergenza*, *Eventi e Ambulatori*, *Sociale*, *Logistica e Centralino*, *Mense*) con calendario a semafori |

<div align="center">

| Copertura del calendario a semafori | Significato operativo |
| :---: | :--- |
| **Verde** | Tutte le posizioni obbligatorie coperte e mezzo disponibile |
| **Giallo** | Turno parzialmente coperto (alcuni ruoli ancora scoperti) |
| **Rosso** | Turno scoperto o criticità su equipaggio / mezzo |

</div>

---

## Ruoli utente

| Volontario *(Operatore)* | Capoturno *(Referente di Servizio)* | Amministratore *(di Comitato)* |
| :--- | :--- | :--- |
| Consulta calendario per area e dettagli dei turni | **Eredita tutte le funzioni del Volontario** | Pianifica turni e posizioni richieste |
| Si iscrive ai ruoli compatibili con le proprie qualifiche | Supervisiona gli equipaggi e conferma i turni conformi | Gestisce anagrafiche, ruoli e scadenze |
| Verifica scadenze e annulla le proprie iscrizioni | Gestisce le assenze e assegna sostituti (*Smart Dispatch*) | Gestisce aree di servizio e stato della flotta |
| Riceve e consulta le comunicazioni operative | Verifica le dotazioni di bordo dei mezzi assegnati | Monitora la flotta con simulazione dei parametri |

---

## Come importare e avviare il progetto

> [!NOTE]
> **Prerequisiti:** Java **JDK 21**, **Eclipse IDE** (con supporto Maven) e **Git**.

### 1. Clona il repository
```bash
git clone https://github.com/13Kari13/Progetto-ING.git
```

### 2. Importa il progetto in Eclipse
1. Apri **Eclipse IDE** verificando che sia impostato **JDK 21**.
2. Vai su **`File → Import... → Maven → Existing Maven Projects → Next`**.
3. Seleziona la cartella **`Progetto-ING/codice`** *(quella con il `pom.xml`)* e clicca **`Finish`**.
4. Attendi il download delle dipendenze Maven *(se serve: tasto destro su `smart-rescue-system` → `Maven → Update Project... → OK`)*.

### 3. Avvia l'interfaccia grafica (JavaFX)
1. Nel *Package Explorer* espandi **`src/main/java → it.unibg.smartrescue.controller`**.
2. Fai tasto destro su **`Launcher.java`** → **`Run As → Java Application`**.

> [!TIP]
> Al primo avvio il database embedded **`smart_rescue.db`** viene creato e inizializzato automaticamente in locale con `schema.sql`, in modalità WAL e popolato con dati dimostrativi da `DemoDataSeeder`.

### 4. Esegui i test e controlla la copertura JaCoCo
1. Tasto destro su **`smart-rescue-system`** → **`Run As → Maven test`** *(oppure `mvn test` da terminale dentro `Progetto-ING/codice`)*.
2. Verifica in console **`BUILD SUCCESS`** *(35 test superati, 0 errori)*.
3. Per visualizzare il report di copertura JaCoCo, apri nel browser:
   ```text
   codice/target/site/jacoco/index.html
   ```

---

## Account di prova

Gli account dimostrativi vengono precaricati automaticamente al primo avvio (le password sono salvate tramite hash **SHA-256**, mai in chiaro):

| Ruolo | Email | Password |
| :--- | :--- | :--- |
| **Volontario** | `anna@cri.it` | `volontario123` |
| **Capoturno** | `paolo.gentile@cri.it` | `capoturno123` |
| **Amministratore** | `admin@cri.it` | `admin123` |

---

## Stack tecnologico

| Livello | Tecnologie e pattern adottati |
| :--- | :--- |
| **Linguaggio & Build** | Java 21 (JDK 21) · Apache Maven (`pom.xml`) · Eclipse IDE |
| **Interfaccia Grafica** | JavaFX 21 · Scene Builder (`.fxml` + `.css`) · Thread asincroni `javafx.concurrent.Task` |
| **Architettura & Pattern** | MVC con Service Layer · DAO · Singleton (`DatabaseManager`, `SessioneUtente`) · Strategy (`RegolaValidazioneStrategy`) |
| **Persistenza & Logging** | SQLite 3 (JDBC, modalità WAL, `schema.sql`) · Apache Log4j 2 |
| **Testing & Modellazione** | JUnit 5 · JaCoCo · StarUML v5 (`.mdj`, `.svg`, `.png`, `.pdf`) |

### Struttura del repository
```text
Progetto-ING/
├── codice/        # Progetto Maven importabile in Eclipse (pom.xml, .project, .classpath, src/)
├── documenti/     # Project Plan, Requisiti (IEEE 830), Design, Testing, Qualità, Manutenzione, Verbali e UML
├── .gitignore     # Esclude target/ preservando i file Eclipse
└── README.md      # Presentazione e guida all'avvio
```

---

## Team e corso

<div align="center">

| Studente | GitHub | Ambiente di collaudo |
| :--- | :---: | :---: |
| **Derouich Sukaina** | [@sukaina-deroo](https://github.com/sukaina-deroo) | macOS (Apple Silicon) |
| **Frimane Karima** | [@13Kari13](https://github.com/13Kari13) |Linux|
| **Laklaa Marwa** | [@mlaklaa](https://github.com/mlaklaa) | Windows|

<br>

**Università degli Studi di Bergamo** · Ingegneria del Software (A.A. 2026/2027)  
Docenti: *Prof. Angelo Gargantini · Dott.ssa Silvia Bonfanti*

</div>
