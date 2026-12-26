# **Verbali delle riunioni del team**

**Smart Rescue System**

In questo documento sono raccolte le decisioni prese e le attività svolte durante gli incontri del gruppo di lavoro, formato da Karima Frimane, Sukaina Derouich e Marwa Laklaa.

## **Riepilogo degli incontri**

| N. | Data | Argomento principale |
| :---- | :---- | :---- |
| 1 | 9 ottobre 2026 | Avvio del progetto e definizione dell’ambito |
| 2 | 23 ottobre 2026 | Revisione delle bozze e pausa per gli esami |
| 3 | 7 novembre 2026 | Ripresa dopo gli esami, setup GitHub e consegna E1 |
| 4 | 18 novembre 2026 | Verifica ambiente Maven, chiusura WP1, WP2, WP3 e avvio WP4 |
| 5 | 27 novembre 2026 | Chiusura WP4, avvio WP5 e WP7 (database e model) |
| 6 | 4 dicembre 2026 | Revisione WP7/WP8, bozza testing e pausa progetti/esami |
| 7 | 26 dicembre 2026 | Ripresa post-pausa, integrazione WP9/WP10 e chiusura WP11 |

## **Riunione 1: Avvio del progetto e definizione dell’ambito**

| Data | 9 ottobre 2026, dalle 14:30 alle 16:00 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (Karima e Sukaina in presenza, Marwa da remoto) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Scelta del dominio:** è stato definito il progetto Smart Rescue System, un software gestionale per la Croce Rossa Italiana (CRI). L’idea parte dall’esperienza diretta di Marwa come volontaria.  
> * **Problemi dell’app attuale:** analisi dei limiti di Turnapp, l’applicativo usato oggi. Blocca le iscrizioni ai turni senza dare una motivazione, non gestisce in automatico i cambi turno, non controlla se i mezzi sono disponibili e non divide le attività per categoria.  
> * **Attori del sistema:** individuati i tre ruoli principali, cioè Volontario, Capoturno (che è una specializzazione del Volontario) e Amministratore.  
> * **Metodologia di sviluppo:** scelto un modello iterativo e incrementale, con Kanban board su GitHub e priorità dei requisiti decise con la tecnica MoSCoW. Lo abbiamo preferito all’approccio a cascata.  
> * **Tecnologie:** Java 21, IDE Eclipse, database SQLite embedded (con pattern DAO), interfaccia grafica JavaFX e JUnit 5 per i test.

### **Assegnazione compiti**

> * **Karima Frimane e Sukaina Derouich:** iniziare la bozza del Project Plan (struttura WBS, matrice dei rischi e stima dell’effort, circa 45-50 ore a testa).  
> * **Marwa Laklaa:** raccogliere i requisiti funzionali in modo dettagliato e scrivere il glossario del dominio CRI (patenti, qualifiche operative, riposo minimo di 8 ore).

## **Riunione 2: Revisione delle bozze e pausa per gli esami**

| Data | 23 ottobre 2026, dalle 15:00 alle 16:15 |
| :---- | :---- |
| **Luogo** | Aule studio universitarie (tutti in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Avanzamento dei lavori:** abbiamo riguardato insieme la struttura del Project Plan e la prima versione dei requisiti funzionali, tra cui Smart Dispatch (gestione delle assenze) e il calendario con gli indicatori a semaforo.  
> * **Strumenti di modellazione:** confermato l’uso di StarUML v5 per tutti i diagrammi UML richiesti dal corso.  
> * **Scadenze universitarie:** valutato il carico di studio per gli esami parziali e deciso di fermare per un po’ le attività del progetto.

### **Decisioni prese**

> * Pausa dal 25 ottobre al 5 novembre 2026 per preparare gli esami.  
> * Alla ripresa, la priorità è aggiornare il repository ufficiale su GitHub, aprire le issue e fare la prima versione del Diagramma dei Casi d’Uso.

## **Riunione 3: Ripresa dopo gli esami, setup GitHub e consegna E1**

| Data | 7 novembre 2026, dalle 14:00 alle 15:30 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Project Plan:** revisione finale e approvazione della versione 1.1, con il monte ore bilanciato, la divisione in 4 iterazioni da due settimane e le milestone allineate.  
> * **Repository e modellazione:** create su GitHub le 14 issue dei Work Package (da WP1 a WP14). Marwa ha caricato la prima versione del Diagramma dei Casi d’Uso (commit b257c5a).  
> * **Consegna Milestone E1:** aperta la issue \#15 per consegnare il Project Plan ai docenti (@garganti e @silviabonfanti).

### **Decisioni e assegnazione compiti**

> * **Workflow Git:** non si fanno commit direttamente sul ramo main. Si lavora con feature branch e Pull Request, che devono essere riviste (code review) prima del merge.  
> * **Karima Frimane:** configurare il progetto Maven in Eclipse nella cartella /codice (Java 21, SQLite, JUnit 5, Log4j, JaCoCo) e scrivere la classe per la connessione al database usando percorsi relativi.  
> * **Marwa Laklaa e Sukaina Derouich:** finire il documento dei requisiti (standard IEEE 830\) e sistemare il Diagramma dei Casi d’Uso, togliendo gli elementi duplicati e sistemando i margini.

## **Riunione 4: Verifica ambiente Maven, chiusura WP1, WP2, WP3 e avvio WP4**

| Data | 18 novembre 2026, dalle 10:00 alle 11:30 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Build e test:** abbiamo eseguito la suite AppTest con JUnit 5 in Eclipse. Il risultato è positivo: 2 test su 2 superati e nessun errore.  
> * **Persistenza:** controllata la classe DatabaseManager. Il database SQLite (smart\_rescue.db) viene creato e collegato in automatico con un percorso relativo, quindi funziona su qualsiasi computer.  
> * **Diagramma dei Casi d’Uso:** controllato l’albero del modello su StarUML e verificato che attori e casi d’uso siano nel posto giusto rispetto ai confini del sistema. Esportati i file definitivi senza watermark (.mdj, .png, .pdf).  
> * **Integrazione del codice:** la Pull Request \#16 è stata rivista, approvata e unita al ramo main.

### **Decisioni prese**

> * Chiuse su GitHub le prime tre issue, relative ai Work Package WP1, WP2 e WP3.  
> * Iniziate le attività del WP4 (Modellazione strutturale), che si trova sul percorso critico.

### **Assegnazione compiti (Sprint WP4)**

> * **Tutto il team:** progettare insieme il Diagramma delle Classi di dominio su StarUML (Volontario, Turno, Posizione, Mezzo, Dotazione, Qualifica, AreaServizio).  
> * **Karima Frimane:** Diagramma dei Package (senza cicli), Diagramma dei Componenti ed export in `/documenti/UML`.
> * **Sukaina Derouich:** Schema del database (`schema.sql` per SQLite 3 allineato alle classi) e sezione nella Relazione sulle classi generate da StarUML.
> * **Marwa Laklaa:** Rilevazione reale su Turnapp, Diagramma delle Classi e generazione codice Java da StarUML.

## **Riunione 5: Chiusura WP4, avvio WP5 e sviluppo base WP7**

| Data | 27 novembre 2026, dalle 14:30 alle 16:00 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Conclusione modellazione strutturale (WP4):** completati e approvati il Diagramma delle Classi con le 11 entità di dominio, lo `schema.sql` (11 tabelle SQLite), il Diagramma dei Package (senza cicli) e il Diagramma dei Componenti con interfacce Ball-and-Socket. Tutti i file `.mdj`, `.png` e `.pdf` sono stati caricati in `/documenti/UML`.  
> * **Avanzamento WP5:** Karima ha realizzato il Diagramma di Attività per la validazione delle qualifiche (con 3 swimlane) e il Diagramma di Comunicazione per lo Smart Dispatch.  
> * **Avanzamento WP7:** implementato `DatabaseManager` in modalità Singleton con `PRAGMA journal_mode=WAL` e creazione automatica delle tabelle all'avvio da `schema.sql` (test `AppTest` 3/3 verdi). Configurato `.gitignore` per escludere `*.db`, `*.db-wal` e `*.db-shm`.

### **Decisioni e assegnazione compiti**

> * **Sukaina Derouich:** completare i DAO (`UtenteDAO`, `QualificaDAO`) con i test di integrazione reali su SQLite.  
> * **Marwa Laklaa:** completare i metodi di business nelle classi generate del `model` (`Turno`, `PosizioneTurno`, `Utente`, `Mezzo`, `UtenteQualifica`).  
> * **Karima Frimane:** chiudere la struttura dei package senza cicli (`MezzoDAO` e incapsulamento di `Mezzo`).

---

## **Riunione 6: Revisione WP7/WP8, bozza testing e ripianificazione per pausa esami**

| Data | 4 dicembre 2026, dalle 15:00 alle 16:30 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Stato WP7 e WP8:** completata la persistenza di utenti e qualifiche (`UtenteQualificaDAOTest` verde) e la bozza del documento di architettura e design (WP6). In WP8 è stata unificata l'interfaccia `RegolaValidazioneStrategy` per restituire `EsitoValidazione` con messaggio esplicito del blocco (`FUN.12`) e la soglia di riposo è stata resa configurabile (`DOM.7`) a seguito della code review sulla PR \#125.  
> * **Testing e copertura:** Sukaina ha concluso i test sui casi limite (`CasiLimiteValidazioneTest`, 5/5 verdi). Karima ha preparato la bozza `5-Testing.md` con gli screenshot delle esecuzioni JUnit 5 e il report JaCoCo intermedio (96% su `service.validazione` e 85% su `database`).  
> * **Suddivisione WP9 e WP10:** assegnate le sub-issue su GitHub in modo bilanciato (Karima: login/permessi, simulazione parametri mezzo e assenze; Marwa: iscrizione turno e assegnabilità mezzo; Sukaina: conferma equipaggio e Smart Dispatch). La sub-issue \#93 (*Could-have*) è stata congelata per proteggere i tempi.  
> * **Altri esami e progetti:** valutato l'accumulo di scadenze universitarie di fine anno, il team concorda una pausa temporanea dal **10 al 23 dicembre 2026** e lo slittamento delle milestone.

### **Decisioni prese**

> * Pausa concordata dal **10 al 23 dicembre 2026** per esami e consegne di altri corsi.  
> * Aggiornate le scadenze delle milestone su GitHub: **MS3 spostata al 28 dicembre 2026** e **MS4 spostata al 2 gennaio 2027**.

---

## **Riunione 7: Ripresa post-pausa, integrazione WP9/WP10 e completamento WP11**

| Data | 26 dicembre 2026, dalle 10:30 alle 12:00 |
| :---- | :---- |
| **Luogo** | Aula studio universitaria (in presenza) |
| **Presenti** | Karima Frimane, Sukaina Derouich, Marwa Laklaa |

### **Punti discussi**

> * **Integrazione WP9 e WP10:** eseguite le code review e il merge su `main` delle PR di Sukaina (`NotificaDAO`, `SmartDispatchService`, estensione `UtenteDAO`), Marwa (`TurnoDAO`, `TurnoService`, `RegolaAssegnabilitaMezzo` con allineamento dei nomi delle colonne a `schema.sql`) e Karima (`AuthService`, `SessioneUtente`, `MezzoDAOImpl`, `MezzoService`, `AssenzaService` con `MezzoAssenzaTest` 5/5 verdi).  
> * **Interfaccia grafica (WP11):** Marwa ha realizzato la struttura base JavaFX (`Launcher`, `App`, `MainView.fxml`, `style.css`), la navigazione per ruolo (\#94) e i dialoghi di errore requisiti (\#97). Karima ha sostituito i dati provvisori collegando SQLite tramite `AreaServizioDAOImpl`, `TurnoDAOImpl.findByMeseConDettagli` (con metodo `default` per non rompere i test esistenti) e `DemoDataSeeder`.  
> * **Verifica funzionale GUI:** confermato l'avvio su JavaFX con rendering software (`-Dprism.order=sw` su Linux), il funzionamento del thread separato `SmartRescue-DB-Worker` (`Task` JavaFX, \#96), la separazione delle 16 aree nelle 5 categorie ufficiali (\#98) e il calendario a semafori reale con tutti e 3 i colori verde/giallo/rosso (\#95).

### **Prossimi passi (verso MS3 e MS4)**

> * **26–28 dicembre (chiusura MS3):** ultime verifiche sulla vista Stato del turno / Admin (\#99) e merge definitivo delle PR di WP11.  
> * **29 dicembre – 2 gennaio (MS4):** chiusura **WP12** (aggiornamento `5-Testing.md`, metriche codice e report JaCoCo finale), **WP13** (documenti di gestione/qualità/manutenzione con analisi differenze rispetto al piano) e **WP14** (scenari di collaudo sui 3 OS, presentazione, tag `v1.0`).

---

## **Breve riscontro sull'andamento del piano**

Rispetto alla pianificazione iniziale del Project Plan, il calendario ha subito uno slittamento complessivo dovuto a **due pause concordate** per gli impegni accademici (25 ottobre – 5 novembre per i parziali, e 10 – 23 dicembre per esami e altri progetti). Nonostante il ritardo sulle date intermedie, la qualità dell'architettura e il flusso collaborativo su GitHub (branch separati, Pull Request con code review reale, issue collegate e test JUnit 5) sono stati mantenuti con costanza; inoltre è stato applicato il **rischio R6** congelando la funzionalità opzionale *Could-have* (\#93) così da garantire la chiusura di tutti i requisiti essenziali nelle nuove scadenze (**MS3: 28 dicembre 2026**, **MS4: 2 gennaio 2027**).
