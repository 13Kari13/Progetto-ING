package it.unibg.smartrescue.controller;

import it.unibg.smartrescue.dao.AreaServizioDAO;
import it.unibg.smartrescue.dao.AreaServizioDAOImpl;
import it.unibg.smartrescue.dao.TurnoDAO;
import it.unibg.smartrescue.dao.TurnoDAOImpl;
import it.unibg.smartrescue.database.DemoDataSeeder;
import it.unibg.smartrescue.model.AreaServizio;
import it.unibg.smartrescue.model.CategoriaServizio;
import it.unibg.smartrescue.model.LivelloCopertura;
import it.unibg.smartrescue.model.PosizioneTurno;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Turno;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.AuthService;
import it.unibg.smartrescue.service.TurnoService;
import it.unibg.smartrescue.service.validazione.EsitoValidazione;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import it.unibg.smartrescue.dao.MezzoDAO;
import it.unibg.smartrescue.dao.MezzoDAOImpl;
import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.QualificaDAOImpl;
import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.model.Dotazione;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.StatoDotazione;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.UtenteQualifica;
import it.unibg.smartrescue.service.MezzoService;
import it.unibg.smartrescue.service.SmartDispatchService;
import it.unibg.smartrescue.dao.MezzoDAO;
import it.unibg.smartrescue.dao.MezzoDAOImpl;
import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.QualificaDAOImpl;
import it.unibg.smartrescue.dao.UtenteDAO;
import it.unibg.smartrescue.dao.UtenteDAOImpl;
import it.unibg.smartrescue.model.Dotazione;
import it.unibg.smartrescue.model.Mezzo;
import it.unibg.smartrescue.model.StatoDotazione;
import it.unibg.smartrescue.model.StatoMezzo;
import it.unibg.smartrescue.model.StatoTurno;
import it.unibg.smartrescue.model.UtenteQualifica;
import it.unibg.smartrescue.service.MezzoService;
import it.unibg.smartrescue.service.SmartDispatchService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Controller principale della finestra JavaFX di Smart Rescue System.
 * Integra navigazione per ruolo (#94), messaggi requisiti (#97), servizi separati per categoria (#98),
 * calendario reale a semafori verde/giallo/rosso (#95) e operazioni I/O su thread separato (#96).
 */
public class MainController {

    private static final Logger logger = LogManager.getLogger(MainController.class);

    @FXML private Button btnHome;
    @FXML private Button btnCalendario;
    @FXML private Button btnStatoTurno;
    @FXML private Button btnProfilo;
    @FXML private Button btnAdminMezzi;
    @FXML private Button btnAdminTurni;
    @FXML private Button btnAdminVolontari;
    @FXML private Label lblNomeUtente;
    @FXML private Label lblRuoloUtente;
    @FXML private StackPane contentArea;

    private final AreaServizioDAO areaDAO = new AreaServizioDAOImpl();
    private final TurnoDAO turnoDAO = new TurnoDAOImpl();
    private final TurnoService turnoService = new TurnoService(turnoDAO);
    private final AuthService authService = new AuthService();
    private final MezzoDAO mezzoDAO = new MezzoDAOImpl();
    private final MezzoService mezzoService = new MezzoService(mezzoDAO);
    private final UtenteDAO utenteDAO = new UtenteDAOImpl();
    private final QualificaDAO qualificaDAO = new QualificaDAOImpl();
    private final SmartDispatchService smartDispatchService = new SmartDispatchService(utenteDAO, qualificaDAO, new it.unibg.smartrescue.dao.NotificaDAOImpl());

    private Utente utenteCorrente;
    private int giornoSelezionato = LocalDate.now().getDayOfMonth();
    private CategoriaServizio categoriaSelezionata = null;
    private String areaSelezionata = "Tutte";
    private String tabProfiloSelezionato = "Qualifiche";

    private static class DatiCalendario {
        final List<AreaServizio> aree;
        final List<Turno> turniDelMese;

        DatiCalendario(List<AreaServizio> aree, List<Turno> turniDelMese) {
            this.aree = aree;
            this.turniDelMese = turniDelMese;
        }
    }

    public void impostaUtente(Utente utente) {
        this.utenteCorrente = utente;
        lblNomeUtente.setText(utente.getNome() + " " + utente.getCognome());
        lblRuoloUtente.setText(formattaRuolo(utente.getRuolo()));

        RuoloUtente ruolo = utente.getRuolo();
        boolean isVolontario = (ruolo == RuoloUtente.VOLONTARIO);
        boolean isCapoturno = (ruolo == RuoloUtente.CAPOTURNO);
        boolean isAdmin = (ruolo == RuoloUtente.AMMINISTRATORE);

        impostaVisibilita(btnHome, isVolontario || isCapoturno);
        impostaVisibilita(btnCalendario, isVolontario || isCapoturno);
        impostaVisibilita(btnProfilo, isVolontario || isCapoturno);
        impostaVisibilita(btnStatoTurno, isCapoturno);
        impostaVisibilita(btnAdminMezzi, isAdmin);
        impostaVisibilita(btnAdminTurni, isAdmin);
        impostaVisibilita(btnAdminVolontari, isAdmin);

        if (isAdmin) {
            mostraAdminMezzi();
        } else {
            mostraHome();
        }
    }

    @FXML
    private void mostraHome() {
        attivaBottone(btnHome);
        cambiaVista(creaIndicatoreCaricamento("Caricamento bacheca e servizi da SQLite..."));

        Task<DatiCalendario> task = new Task<>() {
            @Override
            protected DatiCalendario call() {
                logger.info("Caricamento Home su thread separato: {}", Thread.currentThread().getName());
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                return new DatiCalendario(areaDAO.trovaTutte(), turnoDAO.findByMeseConDettagli(YearMonth.now()));
            }
        };

        task.setOnSucceeded(e -> costruisciVistaHome(task.getValue()));
        task.setOnFailed(e -> {
            logger.error("Errore durante il caricamento della Home", task.getException());
            mostraErroreGenerico("Impossibile caricare i dati dal database.");
        });
        avviaTaskInBackground(task);
    }

    private void costruisciVistaHome(DatiCalendario dati) {
        VBox box = new VBox(20);
        box.setStyle("-fx-padding: 4;");

        VBox header = new VBox(4);
        String nome = (utenteCorrente != null) ? utenteCorrente.getNome() : "Volontario";
        Label titolo = new Label("Ciao " + nome);
        titolo.getStyleClass().add("page-title");
        String dataOggi = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN));
        Label sottotitolo = new Label(dataOggi.substring(0, 1).toUpperCase() + dataOggi.substring(1) + " · Sede CRI di Bergamo");
        sottotitolo.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
        header.getChildren().addAll(titolo, sottotitolo);

        HBox alertScadenze = new HBox(12);
        alertScadenze.setAlignment(Pos.CENTER_LEFT);
        alertScadenze.getStyleClass().add("alert-warning");
        Label lblAvviso = new Label("⚠ Verifica sempre le scadenze dei tuoi brevetti e della patente di servizio prima di candidarti.");
        lblAvviso.setStyle("-fx-text-fill: #92400E; -fx-font-weight: bold;");
        lblAvviso.setWrapText(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnVaiProfilo = new Button("Vai al profilo");
        btnVaiProfilo.setMinWidth(Region.USE_PREF_SIZE);
        btnVaiProfilo.getStyleClass().add("btn-secondary");
        btnVaiProfilo.setOnAction(e -> {
            tabProfiloSelezionato = "Patenti e scadenze";
            mostraProfilo();
        });
        alertScadenze.getChildren().addAll(lblAvviso, spacer, btnVaiProfilo);

        HBox rowSuperiore = new HBox(16);
        VBox cardTurni = new VBox(12);
        cardTurni.getStyleClass().add("card");
        HBox.setHgrow(cardTurni, Priority.ALWAYS);
        Label lblTurni = new Label("Prossimi turni in calendario");
        lblTurni.getStyleClass().add("section-title");
        cardTurni.getChildren().add(lblTurni);

        List<Turno> prossimi = dati.turniDelMese.stream().limit(3).toList();
        if (prossimi.isEmpty()) {
            cardTurni.getChildren().add(new Label("Nessun turno pianificato per questo mese."));
        } else {
            DateTimeFormatter fmtGiorno = DateTimeFormatter.ofPattern("EEE", Locale.ITALIAN);
            for (Turno t : prossimi) {
                String gSett = t.getData().format(fmtGiorno).toUpperCase();
                String num = String.valueOf(t.getData().getDayOfMonth());
                String areaNome = (t.getAreaServizio() != null) ? t.getAreaServizio().getNome() : "Turno";
                String mezzoInfo = (t.getMezzo() != null) ? " · Mezzo " + t.getMezzo().getModello() : " · Sede";
                String dettaglio = t.getOraInizio() + "–" + t.getOraFine() + mezzoInfo;

                LivelloCopertura cov = t.calcolaCopertura();
                String badgeText = switch (cov) {
                    case VERDE -> "✓ Coperto";
                    case GIALLO -> "● Posti liberi";
                    case ROSSO -> "! Scoperto";
                };
                String badgeCss = switch (cov) {
                    case VERDE -> "badge-green";
                    case GIALLO -> "badge-yellow";
                    case ROSSO -> "badge-red";
                };
                cardTurni.getChildren().add(creaRigaTurnoHome(gSett, num, areaNome, dettaglio, badgeText, badgeCss, t));
            }
        }

        VBox cardComunicazioni = new VBox(12);
        cardComunicazioni.getStyleClass().add("card");
        cardComunicazioni.setPrefWidth(320);
        Label lblCom = new Label("Comunicazioni");
        lblCom.getStyleClass().add("section-title");
        cardComunicazioni.getChildren().addAll(
                lblCom,
                creaRigaComunicazione("Dati caricati da SQLite su thread separato", "Adesso"),
                creaRigaComunicazione("Ricorda il riposo minimo di 8 ore tra due turni (DOM.1)", "Regolamento CRI")
        );
        rowSuperiore.getChildren().addAll(cardTurni, cardComunicazioni);

        VBox cardAree = new VBox(14);
        cardAree.getStyleClass().add("card");
        Label lblAree = new Label("Aree di servizio suddivise per categoria");
        lblAree.getStyleClass().add("section-title");
        cardAree.getChildren().add(lblAree);

        Map<CategoriaServizio, List<AreaServizio>> perCategoria = dati.aree.stream()
                .collect(Collectors.groupingBy(AreaServizio::getCategoria, LinkedHashMap::new, Collectors.toList()));

        for (Map.Entry<CategoriaServizio, List<AreaServizio>> entry : perCategoria.entrySet()) {
            VBox bloccoCat = new VBox(6);
            Label lblCat = new Label(formattaCategoria(entry.getKey()));
            lblCat.setStyle("-fx-font-weight: bold; -fx-text-fill: #0284C7; -fx-font-size: 12.5px;");

            FlowPane flow = new FlowPane(8, 8);
            for (AreaServizio area : entry.getValue()) {
                Button b = new Button(area.getNome());
                b.setMinWidth(Region.USE_PREF_SIZE);
                b.getStyleClass().add("btn-secondary");
                b.setTooltip(new Tooltip(area.getDescrizione()));
                b.setOnAction(e -> {
                    categoriaSelezionata = area.getCategoria();
                    areaSelezionata = area.getNome();
                    mostraCalendario();
                });
                flow.getChildren().add(b);
            }
            bloccoCat.getChildren().addAll(lblCat, flow);
            cardAree.getChildren().add(bloccoCat);
        }

        box.getChildren().addAll(header, alertScadenze, rowSuperiore, cardAree);
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    @FXML
    private void mostraCalendario() {
        attivaBottone(btnCalendario);
        cambiaVista(creaIndicatoreCaricamento("Caricamento calendario e turni in corso..."));

        YearMonth meseCorrente = YearMonth.now();

        Task<DatiCalendario> task = new Task<>() {
            @Override
            protected DatiCalendario call() {
                logger.info("Query calendario mese {} su thread: {}", meseCorrente, Thread.currentThread().getName());
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                return new DatiCalendario(areaDAO.trovaTutte(), turnoDAO.findByMeseConDettagli(meseCorrente));
            }
        };

        task.setOnSucceeded(e -> costruisciVistaCalendario(meseCorrente, task.getValue()));
        task.setOnFailed(e -> {
            logger.error("Errore durante il caricamento del calendario", task.getException());
            mostraErroreGenerico("Errore durante la lettura dei turni dal database.");
        });
        avviaTaskInBackground(task);
    }

    private void costruisciVistaCalendario(YearMonth meseCorrente, DatiCalendario dati) {
        VBox box = new VBox(14);

        VBox header = new VBox(4);
        String titoloFiltro = "Tutte".equals(areaSelezionata)
                ? (categoriaSelezionata == null ? "Tutte le attività" : formattaCategoria(categoriaSelezionata))
                : areaSelezionata;
        Label titolo = new Label("Calendario turni · " + titoloFiltro);
        titolo.getStyleClass().add("page-title");
        Label sub = new Label("Seleziona categoria, area e giorno per consultare la copertura a semafori (Verde/Giallo/Rosso).");
        sub.setStyle("-fx-text-fill: #64748B;");
        header.getChildren().addAll(titolo, sub);

        // FlowPane così nessun bottone viene mai tagliato con "..."
        FlowPane filtriCategorie = new FlowPane(8, 8);
        Button btnTutteCat = new Button("Tutte le categorie");
        btnTutteCat.setMinWidth(Region.USE_PREF_SIZE);
        btnTutteCat.getStyleClass().add(categoriaSelezionata == null ? "btn-primary" : "btn-secondary");
        btnTutteCat.setOnAction(e -> {
            categoriaSelezionata = null;
            areaSelezionata = "Tutte";
            mostraCalendario();
        });
        filtriCategorie.getChildren().add(btnTutteCat);

        for (CategoriaServizio cat : CategoriaServizio.values()) {
            Button bCat = new Button(formattaCategoria(cat));
            bCat.setMinWidth(Region.USE_PREF_SIZE);
            bCat.getStyleClass().add(cat == categoriaSelezionata ? "btn-primary" : "btn-secondary");
            bCat.setOnAction(e -> {
                categoriaSelezionata = cat;
                areaSelezionata = "Tutte";
                mostraCalendario();
            });
            filtriCategorie.getChildren().add(bCat);
        }

        FlowPane filtriAree = new FlowPane(8, 8);
        Button btnTutteAree = new Button("Tutte le aree");
        btnTutteAree.setMinWidth(Region.USE_PREF_SIZE);
        btnTutteAree.getStyleClass().add("Tutte".equals(areaSelezionata) ? "btn-primary" : "btn-secondary");
        btnTutteAree.setOnAction(e -> {
            areaSelezionata = "Tutte";
            mostraCalendario();
        });
        filtriAree.getChildren().add(btnTutteAree);

        List<AreaServizio> areeFiltrate = dati.aree.stream()
                .filter(a -> categoriaSelezionata == null || a.getCategoria() == categoriaSelezionata)
                .toList();

        for (AreaServizio area : areeFiltrate) {
            Button bArea = new Button(area.getNome());
            bArea.setMinWidth(Region.USE_PREF_SIZE);
            bArea.getStyleClass().add(area.getNome().equals(areaSelezionata) ? "btn-primary" : "btn-secondary");
            bArea.setOnAction(e -> {
                areaSelezionata = area.getNome();
                mostraCalendario();
            });
            filtriAree.getChildren().add(bArea);
        }

        List<Turno> turniVisibili = dati.turniDelMese.stream()
                .filter(t -> categoriaSelezionata == null
                        || (t.getAreaServizio() != null && t.getAreaServizio().getCategoria() == categoriaSelezionata))
                .filter(t -> "Tutte".equals(areaSelezionata)
                        || (t.getAreaServizio() != null && areaSelezionata.equals(t.getAreaServizio().getNome())))
                .toList();

        Map<Integer, List<Turno>> turniPerGiorno = turniVisibili.stream()
                .collect(Collectors.groupingBy(t -> t.getData().getDayOfMonth()));

        HBox contenuto = new HBox(16);

        VBox cardCal = new VBox(12);
        cardCal.getStyleClass().add("card");
        cardCal.setMinWidth(395);
        cardCal.setPrefWidth(395);

        String nomeMese = meseCorrente.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN));
        Label lblMese = new Label(nomeMese.substring(0, 1).toUpperCase() + nomeMese.substring(1));
        lblMese.getStyleClass().add("section-title");

        GridPane griglia = new GridPane();
        griglia.setHgap(5);
        griglia.setVgap(5);

        String[] giorni = {"L", "M", "M", "G", "V", "S", "D"};
        for (int col = 0; col < 7; col++) {
            Label g = new Label(giorni[col]);
            g.setStyle("-fx-font-weight: bold; -fx-text-fill: #64748B; -fx-padding: 4 0 4 0;");
            g.setMinWidth(46);
            g.setAlignment(Pos.CENTER);
            griglia.add(g, col, 0);
        }

        LocalDate primo = meseCorrente.atDay(1);
        int offset = primo.getDayOfWeek().getValue() - 1;
        int giorniMese = meseCorrente.lengthOfMonth();

        for (int day = 1; day <= giorniMese; day++) {
            int idx = offset + day - 1;
            int col = idx % 7;
            int row = (idx / 7) + 1;
            final int giorno = day;

            List<Turno> turniDelGiorno = turniPerGiorno.getOrDefault(day, List.of());
            LivelloCopertura coperturaGiorno = calcolaCoperturaGiorno(turniDelGiorno);

            String simbolo = "";
            String statoDesc = "Nessun turno pianificato";
            String styleBase;

            if (coperturaGiorno == null) {
                styleBase = "-fx-background-color: #F8FAFC; -fx-text-fill: #64748B;";
            } else {
                switch (coperturaGiorno) {
                    case VERDE -> {
                        simbolo = " ✓";
                        statoDesc = "Coperto al 100%";
                        styleBase = "-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-font-weight: bold;";
                    }
                    case GIALLO -> {
                        simbolo = " ●";
                        statoDesc = "Parzialmente coperto (posti liberi)";
                        styleBase = "-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-font-weight: bold;";
                    }
                    default -> {
                        simbolo = " !";
                        statoDesc = "Scoperto (0 volontari iscritti)";
                        styleBase = "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-font-weight: bold;";
                    }
                }
            }

            Button btnGiorno = new Button(day + simbolo);
            btnGiorno.setMinSize(46, 38);
            btnGiorno.setCursor(Cursor.HAND);
            btnGiorno.setTooltip(new Tooltip("Giorno " + day + ": " + statoDesc));

            if (day == giornoSelezionato) {
                btnGiorno.setStyle(styleBase + " -fx-border-color: #0284C7; -fx-border-width: 2; -fx-background-radius: 8; -fx-border-radius: 8;");
            } else {
                btnGiorno.setStyle(styleBase + " -fx-background-radius: 8;");
            }

            btnGiorno.setOnAction(e -> {
                giornoSelezionato = giorno;
                costruisciVistaCalendario(meseCorrente, dati);
            });
            griglia.add(btnGiorno, col, row);
        }

        HBox legenda = new HBox(8,
                creaBadge("✓ Coperto", "badge-green"),
                creaBadge("● Posti liberi", "badge-yellow"),
                creaBadge("! Scoperto", "badge-red")
        );
        cardCal.getChildren().addAll(lblMese, griglia, legenda);

        VBox cardDettaglio = new VBox(14);
        cardDettaglio.getStyleClass().add("card");
        cardDettaglio.setMinWidth(380);
        HBox.setHgrow(cardDettaglio, Priority.ALWAYS);

        List<Turno> turniGiorno = turniPerGiorno.getOrDefault(giornoSelezionato, List.of());
        Label lblDettaglioTitolo = new Label("Giorno " + giornoSelezionato + " " + nomeMese + " · " + turniGiorno.size() + " turni trovati");
        lblDettaglioTitolo.getStyleClass().add("section-title");
        lblDettaglioTitolo.setWrapText(true);
        cardDettaglio.getChildren().add(lblDettaglioTitolo);

        if (turniGiorno.isEmpty()) {
            Label lblVuoto = new Label("Nessun turno attivo in questa data per i filtri selezionati.");
            lblVuoto.setStyle("-fx-text-fill: #64748B;");
            cardDettaglio.getChildren().add(lblVuoto);
        } else {
            for (Turno t : turniGiorno) {
                VBox boxTurno = new VBox(8);
                boxTurno.setStyle("-fx-padding: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 10; -fx-background-radius: 10;");

                String areaNome = (t.getAreaServizio() != null) ? t.getAreaServizio().getNome() : "Turno";
                String catNome = (t.getAreaServizio() != null) ? formattaCategoria(t.getAreaServizio().getCategoria()) : "";
                Label lTitoloTurno = new Label(areaNome + " (" + catNome + ") · " + t.getOraInizio() + "–" + t.getOraFine());
                lTitoloTurno.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: #0F172A;");
                lTitoloTurno.setWrapText(true);

                String infoMezzo = (t.getMezzo() != null)
                        ? "Mezzo: " + t.getMezzo().getModello() + " [" + t.getMezzo().getTarga() + "] · Stato: " + t.getMezzo().getStato()
                        : "Attività di sede (nessun mezzo richiesto)";
                Label lMezzo = new Label(infoMezzo);
                lMezzo.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px;");
                lMezzo.setWrapText(true);

                boxTurno.getChildren().addAll(lTitoloTurno, lMezzo);

                if (t.getPosizioni() != null) {
                    for (PosizioneTurno p : t.getPosizioni()) {
                        String assegnato = p.isLibera()
                                ? "Posto libero"
                                : p.getUtenteAssegnato().getNome() + " " + p.getUtenteAssegnato().getCognome();
                        String descReq = (p.getDescrizioneAttivita() != null && !p.getDescrizioneAttivita().isBlank())
                                ? p.getDescrizioneAttivita()
                                : (p.isObbligatoria() ? "Posizione obbligatoria" : "Posizione facoltativa");
                        boxTurno.getChildren().add(creaRigaPosizioneReale(t, p, descReq, assegnato));
                    }
                }
                cardDettaglio.getChildren().add(boxTurno);
            }
        }

        contenuto.getChildren().addAll(cardCal, cardDettaglio);
        box.getChildren().addAll(header, filtriCategorie, filtriAree, contenuto);

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    private LivelloCopertura calcolaCoperturaGiorno(List<Turno> turni) {
        if (turni == null || turni.isEmpty()) {
            return null;
        }
        int verdi = 0;
        int rossi = 0;
        for (Turno t : turni) {
            LivelloCopertura cov = t.calcolaCopertura();
            if (cov == LivelloCopertura.VERDE) verdi++;
            else if (cov == LivelloCopertura.ROSSO) rossi++;
        }
        if (verdi == turni.size()) return LivelloCopertura.VERDE;
        if (rossi == turni.size()) return LivelloCopertura.ROSSO;
        return LivelloCopertura.GIALLO;
    }

    private HBox creaRigaPosizioneReale(Turno turno, PosizioneTurno pos, String requisito, String assegnato) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-padding: 10 12;");

        VBox info = new VBox(2);
        Label lR = new Label(pos.getNomeRuolo());
        lR.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lReq = new Label(requisito);
        lReq.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lReq.setWrapText(true);
        info.getChildren().addAll(lR, lReq);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        if (pos.isLibera()) {
            Button btnIscriviti = new Button("Iscriviti");
            btnIscriviti.setMinWidth(Region.USE_PREF_SIZE);
            btnIscriviti.getStyleClass().add("btn-primary");
            btnIscriviti.setOnAction(e -> eseguiIscrizioneAsincrona(turno, pos, btnIscriviti));
            row.getChildren().addAll(info, spacer, creaBadge("Posto libero", "badge-yellow"), btnIscriviti);
        } else {
            row.getChildren().addAll(info, spacer, creaBadge("✓ " + assegnato, "badge-green"));
        }
        return row;
    }

    private void eseguiIscrizioneAsincrona(Turno turno, PosizioneTurno pos, Button btn) {
        btn.setDisable(true);
        btn.setText("Verifica...");

        Task<EsitoValidazione> task = new Task<>() {
            @Override
            protected EsitoValidazione call() {
                logger.info("Iscrizione eseguita su thread background: {}", Thread.currentThread().getName());
                return turnoService.iscriviVolontario(utenteCorrente, turno, pos);
            }
        };

        task.setOnSucceeded(e -> {
            EsitoValidazione esito = task.getValue();
            if (esito.isValido()) {
                Alert ok = new Alert(Alert.AlertType.INFORMATION);
                ok.setTitle("Iscrizione confermata");
                ok.setHeaderText(null);
                ok.setContentText("Ti sei iscritto con successo alla posizione " + pos.getNomeRuolo() + ".");
                ok.showAndWait();
                mostraCalendario();
            } else {
                btn.setDisable(false);
                btn.setText("Iscriviti");
                String areaNome = (turno.getAreaServizio() != null) ? turno.getAreaServizio().getNome() : "Turno";
                mostraErroreRequisiti(
                        pos.getNomeRuolo(),
                        areaNome + " · " + turno.getData() + " (" + turno.getOraInizio() + "–" + turno.getOraFine() + ")",
                        List.of(esito.getMessaggio())
                );
            }
        });

        task.setOnFailed(e -> {
            btn.setDisable(false);
            btn.setText("Iscriviti");
            logger.error("Errore durante iscrizione su thread separato", task.getException());
            mostraErroreGenerico("Errore tecnico durante il salvataggio dell'iscrizione.");
            mostraCalendario();
        });

        avviaTaskInBackground(task);
    }

    @FXML
    private void mostraStatoTurno() {
        attivaBottone(btnStatoTurno);
        cambiaVista(creaIndicatoreCaricamento("Caricamento turni da supervisionare..."));

        Task<List<Turno>> task = new Task<>() {
            @Override
            protected List<Turno> call() {
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                return turnoDAO.findByMeseConDettagli(YearMonth.now());
            }
        };

        task.setOnSucceeded(e -> costruisciVistaStatoTurno(task.getValue()));
        task.setOnFailed(e -> {
            logger.error("Errore caricamento vista Stato del turno", task.getException());
            mostraErroreGenerico("Impossibile caricare i turni dal database.");
        });
        avviaTaskInBackground(task);
    }

    private void costruisciVistaStatoTurno(List<Turno> turni) {
        VBox box = new VBox(16);

        VBox header = new VBox(4);
        Label titolo = new Label("Stato dei turni · Supervisione Capoturno");
        titolo.getStyleClass().add("page-title");
        Label sub = new Label("Controlla equipaggi e mezzi, cerca sostituti idonei (Smart Dispatch), conferma o annulla i turni.");
        sub.setStyle("-fx-text-fill: #64748B;");
        header.getChildren().addAll(titolo, sub);
        box.getChildren().add(header);

        if (turni.isEmpty()) {
            box.getChildren().add(creaPlaceholder("Nessun turno presente", "Non ci sono turni pianificati per questo mese."));
        } else {
            for (Turno t : turni) {
                VBox card = new VBox(10);
                card.getStyleClass().add("card");

                String nomeArea = (t.getAreaServizio() != null) ? t.getAreaServizio().getNome() : "Turno";
                HBox topRow = new HBox(10);
                topRow.setAlignment(Pos.CENTER_LEFT);
                Label lTit = new Label(nomeArea + " · " + t.getData() + " (" + t.getOraInizio() + "–" + t.getOraFine() + ")");
                lTit.getStyleClass().add("section-title");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);

                String statoCss = switch (t.getStato()) {
                    case CONFERMATO -> "badge-green";
                    case ANNULLATO -> "badge-red";
                    default -> "badge-yellow";
                };
                topRow.getChildren().addAll(lTit, sp, creaBadge(t.getStato().name(), statoCss));

                String mezzoTxt = (t.getMezzo() != null)
                        ? "Mezzo: " + t.getMezzo().getModello() + " [" + t.getMezzo().getTarga() + "] · " + t.getMezzo().getStato()
                        : "Attività di sede (nessun mezzo richiesto)";
                Label lMezzo = new Label(mezzoTxt);
                lMezzo.setStyle("-fx-text-fill: #475569; -fx-font-size: 12.5px;");
                card.getChildren().addAll(topRow, lMezzo);

                // Elenco posizioni equipaggio con bottone Cerca sostituti
                if (t.getPosizioni() != null) {
                    for (PosizioneTurno p : t.getPosizioni()) {
                        HBox rowPos = new HBox(10);
                        rowPos.setAlignment(Pos.CENTER_LEFT);
                        rowPos.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 8; -fx-padding: 8 12;");

                        Label lRuolo = new Label(p.getNomeRuolo());
                        lRuolo.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
                        Region spPos = new Region();
                        HBox.setHgrow(spPos, Priority.ALWAYS);

                        if (p.isLibera()) {
                            Button btnSost = new Button("Cerca sostituti");
                            btnSost.setMinWidth(Region.USE_PREF_SIZE);
                            btnSost.getStyleClass().add("btn-secondary");
                            btnSost.setOnAction(ev -> eseguiRicercaSostituti(t, p));
                            rowPos.getChildren().addAll(lRuolo, spPos, creaBadge("! Scoperto", "badge-red"), btnSost);
                        } else {
                            String nomeVol = p.getUtenteAssegnato().getNome() + " " + p.getUtenteAssegnato().getCognome();
                            rowPos.getChildren().addAll(lRuolo, spPos, creaBadge("✓ " + nomeVol, "badge-green"));
                        }
                        card.getChildren().add(rowPos);
                    }
                }

                // Azioni Capoturno: Conferma e Annulla (GUI.10, GUI.11, GUI.13)
                HBox azioni = new HBox(10);
                azioni.setAlignment(Pos.CENTER_RIGHT);

                Button btnConferma = new Button("Conferma turno");
                btnConferma.setMinWidth(Region.USE_PREF_SIZE);
                btnConferma.getStyleClass().add("btn-primary");
                btnConferma.setDisable(t.getStato() != StatoTurno.INCOMPLETO);
                btnConferma.setOnAction(ev -> {
                    EsitoValidazione esito = turnoService.confermaTurno(utenteCorrente, t);
                    if (esito.isValido()) {
                        Alert ok = new Alert(Alert.AlertType.INFORMATION, "Turno confermato con successo!");
                        ok.setHeaderText(null);
                        ok.showAndWait();
                        mostraStatoTurno();
                    } else {
                        Alert err = new Alert(Alert.AlertType.WARNING, esito.getMessaggio());
                        err.setTitle("Conferma bloccata");
                        err.setHeaderText("Carenze del turno (FUN.21)");
                        err.showAndWait();
                    }
                });

                Button btnAnnulla = new Button("Annulla turno");
                btnAnnulla.setMinWidth(Region.USE_PREF_SIZE);
                btnAnnulla.getStyleClass().add("btn-secondary");
                btnAnnulla.setDisable(t.getStato() == StatoTurno.ANNULLATO || t.getStato() == StatoTurno.CONCLUSO);
                btnAnnulla.setOnAction(ev -> {
                    if (chiediConfermaAnnullamento("Annulla turno", "Sei sicuro di voler annullare il turno " + nomeArea + " del " + t.getData() + "?")) {
                        t.setStato(StatoTurno.ANNULLATO);
                        turnoDAO.aggiorna(t);
                        mostraStatoTurno();
                    }
                });

                azioni.getChildren().addAll(btnAnnulla, btnConferma);
                card.getChildren().add(azioni);
                box.getChildren().add(card);
            }
        }

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    private void eseguiRicercaSostituti(Turno turno, PosizioneTurno pos) {
        Task<List<Utente>> task = new Task<>() {
            @Override
            protected List<Utente> call() {
                return smartDispatchService.cercaSostitutiIdonei(turno, pos);
            }
        };
        task.setOnSucceeded(e -> {
            List<Utente> candidati = task.getValue();
            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Smart Dispatch · Sostituti idonei");
            info.setHeaderText("Posizione: " + pos.getNomeRuolo() + " (" + turno.getData() + ")");
            if (candidati.isEmpty()) {
                info.setContentText("Nessun volontario idoneo e disponibile trovato con i requisiti e il riposo di 8 ore.");
            } else {
                String elenco = candidati.stream()
                        .map(u -> "• " + u.getNome() + " " + u.getCognome() + " (" + u.getEmail() + ")")
                        .collect(Collectors.joining("\n"));
                info.setContentText("Volontari idonei trovati (" + candidati.size() + "):\n\n" + elenco);
            }
            info.showAndWait();
        });
        task.setOnFailed(e -> {
            logger.error("Errore ricerca sostituti Smart Dispatch", task.getException());
            mostraErroreGenerico("Errore durante la ricerca dei sostituti.");
        });
        avviaTaskInBackground(task);
    }

    @FXML
    private void mostraProfilo() {
        attivaBottone(btnProfilo);
        String nomeCompleto = (utenteCorrente != null)
                ? utenteCorrente.getNome() + " " + utenteCorrente.getCognome()
                : "Anna Rossi";
        String email = (utenteCorrente != null && utenteCorrente.getEmail() != null)
                ? utenteCorrente.getEmail()
                : "anna@cri.it";
        String iniziali = (utenteCorrente != null && utenteCorrente.getNome() != null && utenteCorrente.getCognome() != null)
                ? ("" + utenteCorrente.getNome().charAt(0) + utenteCorrente.getCognome().charAt(0)).toUpperCase()
                : "AR";

        VBox box = new VBox(18);
        HBox layout = new HBox(18);

        VBox cardAvatar = new VBox(10);
        cardAvatar.getStyleClass().add("card");
        cardAvatar.setAlignment(Pos.CENTER);
        cardAvatar.setPrefWidth(270);

        StackPane avatar = new StackPane();
        avatar.setMinSize(84, 84);
        avatar.setMaxSize(84, 84);
        avatar.setStyle("-fx-background-color: #E0F2FE; -fx-background-radius: 99;");
        Label lblIniziali = new Label(iniziali);
        lblIniziali.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #0284C7;");
        avatar.getChildren().add(lblIniziali);

        Label lblNome = new Label(nomeCompleto);
        lblNome.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lblSede = new Label(formattaRuolo(utenteCorrente != null ? utenteCorrente.getRuolo() : RuoloUtente.VOLONTARIO) + " · Sede di Bergamo");
        lblSede.setStyle("-fx-text-fill: #64748B;");
        Label lblMatricola = new Label("Matricola 1042");
        lblMatricola.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px;");
        Button btnModifica = new Button("Modifica dati");
        btnModifica.getStyleClass().add("btn-secondary");
        btnModifica.setMaxWidth(Double.MAX_VALUE);
        cardAvatar.getChildren().addAll(avatar, lblNome, lblSede, lblMatricola, btnModifica);

        VBox colonnaDestra = new VBox(16);
        HBox.setHgrow(colonnaDestra, Priority.ALWAYS);

        FlowPane tabBar = new FlowPane(8, 8);
        String[] tabs = {"Anagrafica", "Qualifiche", "Patenti e scadenze", "Corsi frequentati"};
        for (String tab : tabs) {
            Button b = new Button(tab);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add(tab.equals(tabProfiloSelezionato) ? "btn-primary" : "btn-secondary");
            b.setOnAction(e -> {
                tabProfiloSelezionato = tab;
                mostraProfilo();
            });
            tabBar.getChildren().add(b);
        }

        VBox cardContenuto = new VBox(12);
        cardContenuto.getStyleClass().add("card");

        switch (tabProfiloSelezionato) {
            case "Anagrafica" -> {
                Label t = new Label("Dati anagrafici");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Nome e Cognome", nomeCompleto, "Verificato", "badge-green"),
                        creaRigaQualifica("Email", email, "Attiva", "badge-green"),
                        creaRigaQualifica("Telefono", "+39 333 123 4567", "Attivo", "badge-green"),
                        creaRigaQualifica("Sede di appartenenza", "Comitato di Bergamo", "CRI", "badge-yellow")
                );
            }
            case "Patenti e scadenze" -> {
                Label t = new Label("Scadenze da tenere d'occhio");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Patente di servizio", "Scaduta il 12/09/2026", "✖ Scaduta", "badge-red"),
                        creaRigaQualifica("BLSD (uso del defibrillatore)", "Scade il 01/05/2027", "✓ Valida", "badge-green"),
                        creaRigaQualifica("Idoneità sanitaria", "Scade il 09/2027", "✓ Valida", "badge-green")
                );
            }
            case "Corsi frequentati" -> {
                Label t = new Label("Corsi frequentati");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Corso Base Volontari CRI", "Completato nel 2024", "✓ Superato", "badge-green"),
                        creaRigaQualifica("Corso BLSD e Defibrillatore", "Completato il 01/05/2025", "✓ Superato", "badge-green"),
                        creaRigaQualifica("Operatore Sociale", "Completato il 05/10/2025", "✓ Superato", "badge-green")
                );
            }
            default -> {
                Label t = new Label("Qualifiche attive");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Corso Base CRI", "Rilasciata il 10/01/2024 · Permanente", "✓ Valida", "badge-green"),
                        creaRigaQualifica("BLSD (uso del defibrillatore)", "Rilasciata il 01/05/2025 · Scade il 01/05/2027", "✓ Valida", "badge-green"),
                        creaRigaQualifica("Patente di servizio (Emergenza)", "Scaduta il 12/09/2026", "✖ Scaduta", "badge-red")
                );
            }
        }

        colonnaDestra.getChildren().addAll(tabBar, cardContenuto);
        layout.getChildren().addAll(cardAvatar, colonnaDestra);
        box.getChildren().add(layout);

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    @FXML
    private void mostraAdminMezzi() {
        attivaBottone(btnAdminMezzi);
        cambiaVista(creaIndicatoreCaricamento("Caricamento flotta mezzi da SQLite..."));

        Task<List<Mezzo>> task = new Task<>() {
            @Override
            protected List<Mezzo> call() {
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                return mezzoDAO.trovaTutti();
            }
        };
        task.setOnSucceeded(e -> costruisciVistaAdminMezzi(task.getValue()));
        task.setOnFailed(e -> {
            logger.error("Errore caricamento mezzi", task.getException());
            mostraErroreGenerico("Impossibile caricare la flotta mezzi.");
        });
        avviaTaskInBackground(task);
    }

    private void costruisciVistaAdminMezzi(List<Mezzo> mezzi) {
        VBox box = new VBox(16);

        VBox header = new VBox(4);
        Label titolo = new Label("Gestione mezzi e dotazioni");
        titolo.getStyleClass().add("page-title");
        Label sub = new Label("Monitora la flotta, aggiorna lo stato operativo e simula i parametri di bordo su richiesta.");
        sub.setStyle("-fx-text-fill: #64748B;");
        header.getChildren().addAll(titolo, sub);
        box.getChildren().add(header);

        if (mezzi.isEmpty()) {
            box.getChildren().add(creaPlaceholder("Nessun mezzo", "Nessun veicolo registrato nel database."));
        } else {
            for (Mezzo m : mezzi) {
                VBox card = new VBox(10);
                card.getStyleClass().add("card");

                HBox top = new HBox(10);
                top.setAlignment(Pos.CENTER_LEFT);
                Label lTit = new Label(m.getModello() + " · Targa " + m.getTarga() + " (" + m.getTipo() + ")");
                lTit.getStyleClass().add("section-title");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);

                String badgeCss = switch (m.getStato()) {
                    case DISPONIBILE -> "badge-green";
                    case IN_MANUTENZIONE -> "badge-yellow";
                    default -> "badge-red";
                };
                top.getChildren().addAll(lTit, sp, creaBadge(m.getStato().name(), badgeCss));

                String man = (m.getProssimaManutenzione() != null) ? m.getProssimaManutenzione().toString() : "Non programmata";
                Label lMan = new Label("Prossima manutenzione: " + man);
                lMan.setStyle("-fx-text-fill: #475569; -fx-font-size: 12.5px;");
                card.getChildren().addAll(top, lMan);

                // Dotazioni del mezzo
                if (m.getDotazioni() == null || m.getDotazioni().isEmpty()) {
                    Label lNoDot = new Label("Nessuna dotazione registrata su questo mezzo.");
                    lNoDot.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
                    card.getChildren().add(lNoDot);
                } else {
                    for (Dotazione d : m.getDotazioni()) {
                        String dotCss = d.getStato() == StatoDotazione.OK ? "badge-green"
                                : d.getStato() == StatoDotazione.CARENTE ? "badge-yellow" : "badge-red";
                        card.getChildren().add(creaRigaQualifica(
                                d.getNome(),
                                "Valore: " + d.getValoreAttuale() + " " + (d.getUnitaMisura() != null ? d.getUnitaMisura() : "")
                                        + " (soglia min: " + d.getSogliaMinima() + ")",
                                d.getStato().name(),
                                dotCss
                        ));
                    }
                }

                // Pulsanti cambio stato (FUN.30) e simulazione (FUN.34)
                FlowPane bottoni = new FlowPane(8, 8);
                Button bDisp = new Button("Disponibile");
                bDisp.getStyleClass().add("btn-secondary");
                bDisp.setOnAction(ev -> {
                    mezzoService.impostaStatoMezzo(m, StatoMezzo.DISPONIBILE);
                    mostraAdminMezzi();
                });

                Button bMan = new Button("In manutenzione");
                bMan.getStyleClass().add("btn-secondary");
                bMan.setOnAction(ev -> {
                    mezzoService.impostaStatoMezzo(m, StatoMezzo.IN_MANUTENZIONE);
                    mostraAdminMezzi();
                });

                Button bFs = new Button("Fuori servizio");
                bFs.getStyleClass().add("btn-secondary");
                bFs.setOnAction(ev -> {
                    mezzoService.impostaStatoMezzo(m, StatoMezzo.FUORI_SERVIZIO);
                    mostraAdminMezzi();
                });

                Button bSim = new Button("Simula parametri");
                bSim.getStyleClass().add("btn-primary");
                bSim.setOnAction(ev -> {
                    List<Dotazione> carenti = mezzoService.simulaEVerificaDotazioni(m);
                    Alert info = new Alert(carenti.isEmpty() ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
                    info.setTitle("Simulazione telemetria IoT");
                    info.setHeaderText("Mezzo " + m.getModello() + " [" + m.getTarga() + "]");
                    if (m.getDotazioni() == null || m.getDotazioni().isEmpty()) {
                        info.setContentText("Nessuna dotazione presente da simulare.");
                    } else if (carenti.isEmpty()) {
                        info.setContentText("Tutte le dotazioni risultano conformi (OK).");
                    } else {
                        String msg = carenti.stream()
                                .map(d -> "• " + d.getNome() + ": " + d.getValoreAttuale() + " (" + d.getStato() + ")")
                                .collect(Collectors.joining("\n"));
                        info.setContentText("Attenzione, rilevate dotazioni carenti:\n" + msg);
                    }
                    info.showAndWait();
                    costruisciVistaAdminMezzi(mezzi);
                });

                bottoni.getChildren().addAll(bDisp, bMan, bFs, bSim);
                card.getChildren().add(bottoni);
                box.getChildren().add(card);
            }
        }

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    @FXML
    private void mostraAdminTurni() {
        attivaBottone(btnAdminTurni);
        cambiaVista(creaIndicatoreCaricamento("Caricamento riepilogo turni del mese..."));

        Task<List<Turno>> task = new Task<>() {
            @Override
            protected List<Turno> call() {
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                return turnoDAO.findByMeseConDettagli(YearMonth.now());
            }
        };
        task.setOnSucceeded(e -> {
            List<Turno> turni = task.getValue();
            VBox box = new VBox(16);
            HBox header = new HBox(12);
            header.setAlignment(Pos.CENTER_LEFT);
            VBox titoli = new VBox(4);
            Label titolo = new Label("Pianificazione e riepilogo turni");
            titolo.getStyleClass().add("page-title");
            Label sub = new Label("Panoramica dei " + turni.size() + " turni registrati nel mese corrente su SQLite.");
            sub.setStyle("-fx-text-fill: #64748B;");
            titoli.getChildren().addAll(titolo, sub);
            
            Region spacer=new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Button btnNuovoTurno = new Button("+ Nuovo turno");
            btnNuovoTurno.setMinWidth(Region.USE_PREF_SIZE);
            btnNuovoTurno.getStyleClass().add("btn-primary");
            btnNuovoTurno.setOnAction(ev -> apriDialogNuovoTurno());
            
            header.getChildren().addAll(titoli, spacer, btnNuovoTurno);
            box.getChildren().add(header);

            if (turni.isEmpty()) {
                box.getChildren().add(creaPlaceholder("Nessun turno", "Nessun turno pianificato per questo mese."));
            } else {
            for (Turno t : turni) {
                String nomeArea = (t.getAreaServizio() != null) ? t.getAreaServizio().getNome() : "Turno";
                LivelloCopertura cov = t.calcolaCopertura();
                String badgeCss = switch (cov) {
                    case VERDE -> "badge-green";
                    case GIALLO -> "badge-yellow";
                    case ROSSO -> "badge-red";
                };
                String mezzo = (t.getMezzo() != null) ? " · " + t.getMezzo().getModello() : " · Sede";
                box.getChildren().add(creaRigaQualifica(
                        nomeArea + " — " + t.getData() + " (" + t.getOraInizio() + "–" + t.getOraFine() + ")",
                        "Stato: " + t.getStato() + mezzo,
                        cov.name(),
                        badgeCss
                ));
            }
            }
            ScrollPane scroll = new ScrollPane(box);
            scroll.setFitToWidth(true);
            scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
            cambiaVista(scroll);
        });
        task.setOnFailed(e -> {
            logger.error("Errore caricamento turni admin", task.getException());
            mostraErroreGenerico("Impossibile caricare i turni.");
        });
        avviaTaskInBackground(task);
    }
    
    private void apriDialogNuovoTurno() {
        List<AreaServizio> aree = areaDAO.trovaTutte();
        List<Mezzo> mezzi = mezzoDAO.trovaTutti();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Pianifica nuovo turno");
        dialog.setHeaderText("Inserisci i dettagli del turno (FUN.27)");

        javafx.scene.control.ComboBox<AreaServizio> cbArea = new javafx.scene.control.ComboBox<>();
        cbArea.getItems().addAll(aree);
        cbArea.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(AreaServizio item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getNome() + " (" + item.getCategoria() + ")");
            }
        });
        cbArea.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(AreaServizio item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getNome());
            }
        });
        if (!aree.isEmpty()) cbArea.getSelectionModel().selectFirst();

        javafx.scene.control.DatePicker dpData = new javafx.scene.control.DatePicker(LocalDate.now().plusDays(1));
        javafx.scene.control.TextField txtInizio = new javafx.scene.control.TextField("08:00");
        javafx.scene.control.TextField txtFine = new javafx.scene.control.TextField("14:00");

        javafx.scene.control.ComboBox<Mezzo> cbMezzo = new javafx.scene.control.ComboBox<>();
        cbMezzo.getItems().add(null); // Nessun mezzo (attività di sede)
        cbMezzo.getItems().addAll(mezzi);
        cbMezzo.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(Mezzo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setText(null);
                else if (item == null) setText("Nessuno (attività di sede)");
                else setText(item.getModello() + " [" + item.getTarga() + "] — " + item.getStato());
            }
        });
        cbMezzo.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(Mezzo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setText(null);
                else if (item == null) setText("Nessuno (attività di sede)");
                else setText(item.getModello() + " [" + item.getTarga() + "]");
            }
        });

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setStyle("-fx-padding: 12;");
        grid.addRow(0, new Label("Area di servizio:"), cbArea);
        grid.addRow(1, new Label("Data:"), dpData);
        grid.addRow(2, new Label("Ora inizio (HH:mm):"), txtInizio);
        grid.addRow(3, new Label("Ora fine (HH:mm):"), txtFine);
        grid.addRow(4, new Label("Mezzo (se richiesto):"), cbMezzo);

        dialog.getDialogPane().setContent(grid);
        ButtonType btnCrea = new ButtonType("Crea turno", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnCrea, ButtonType.CANCEL);

        Optional<ButtonType> scelta = dialog.showAndWait();
        if (scelta.isPresent() && scelta.get() == btnCrea) {
            AreaServizio area = cbArea.getValue();
            LocalDate data = dpData.getValue();
            Mezzo mezzo = cbMezzo.getValue();

            if (area == null || data == null) {
                mostraErroreGenerico("Seleziona area di servizio e data.");
                return;
            }
            if (mezzo != null && mezzo.getStato() != StatoMezzo.DISPONIBILE) {
                mostraErroreGenerico("Il mezzo selezionato non è disponibile (" + mezzo.getStato() + ").");
                return;
            }

            try {
                java.time.LocalTime inizio = java.time.LocalTime.parse(txtInizio.getText().trim());
                java.time.LocalTime fine = java.time.LocalTime.parse(txtFine.getText().trim());

                Turno nuovo = new Turno();
                nuovo.setAreaServizio(area);
                nuovo.setData(data);
                nuovo.setOraInizio(inizio);
                nuovo.setOraFine(fine);
                nuovo.setMezzo(mezzo);
                nuovo.setStato(StatoTurno.INCOMPLETO);

                turnoDAO.aggiorna(nuovo);
                logger.info("Nuovo turno pianificato dall'admin: {} {}", area.getNome(), data);
                mostraAdminTurni();
            } catch (Exception ex) {
                logger.error("Errore creazione nuovo turno", ex);
                mostraErroreGenerico("Formato orario non valido (usa HH:mm, es. 08:00) oppure errore di salvataggio.");
            }
        }
    }

    @FXML
    private void mostraAdminVolontari() {
        attivaBottone(btnAdminVolontari);
        cambiaVista(creaIndicatoreCaricamento("Caricamento anagrafica volontari e qualifiche..."));

        Task<List<Utente>> task = new Task<>() {
            @Override
            protected List<Utente> call() {
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                List<Utente> utenti = utenteDAO.trovaTutti();
                for (Utente u : utenti) {
                    u.setQualifiche(qualificaDAO.trovaQualifichePerUtente(u.getIdUtente()));
                }
                return utenti;
            }
        };
        task.setOnSucceeded(e -> {
            List<Utente> utenti = task.getValue();
            VBox box = new VBox(16);
            Label titolo = new Label("Volontari e qualifiche");
            titolo.getStyleClass().add("page-title");
            Label sub = new Label("Elenco di " + utenti.size() + " utenti registrati nel database con ruoli e brevetti.");
            sub.setStyle("-fx-text-fill: #64748B;");
            box.getChildren().addAll(titolo, sub);

            for (Utente u : utenti) {
                VBox card = new VBox(8);
                card.getStyleClass().add("card");
                String qualTxt;
                if (u.getQualifiche() == null || u.getQualifiche().isEmpty()) {
                    qualTxt = "Nessuna qualifica registrata.";
                } else {
                	LocalDate oggi = LocalDate.now();
                    qualTxt = u.getQualifiche().stream()
                    		.map(q -> {
                                String stato = "VALIDA";
                                if (q.getDataScadenza() != null) {
                                    if (q.getDataScadenza().isBefore(oggi)) {
                                        stato = "SCADUTA il " + q.getDataScadenza();
                                    } else if (!q.getDataScadenza().isAfter(oggi.plusDays(30))) {
                                        stato = "IN SCADENZA il " + q.getDataScadenza();
                                    } else {
                                        stato = "valida fino al " + q.getDataScadenza();
                                    }
                                } else {
                                    stato = "permanente";
                                }
                                return q.getQualifica().getCodice() + " (" + stato + ")";
                            })
                            .collect(Collectors.joining(" · "));
                }
                String ruoloCss = u.getRuolo() == RuoloUtente.AMMINISTRATORE ? "badge-red"
                        : u.getRuolo() == RuoloUtente.CAPOTURNO ? "badge-yellow" : "badge-green";
                card.getChildren().add(creaRigaQualifica(
                        u.getNome() + " " + u.getCognome() + " (" + u.getEmail() + ")",
                        "Qualifiche: " + qualTxt,
                        u.getRuolo().name(),
                        ruoloCss
                ));
                box.getChildren().add(card);
            }
            ScrollPane scroll = new ScrollPane(box);
            scroll.setFitToWidth(true);
            scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
            cambiaVista(scroll);
        });
        task.setOnFailed(e -> {
            logger.error("Errore caricamento volontari admin", task.getException());
            mostraErroreGenerico("Impossibile caricare i volontari.");
        });
        avviaTaskInBackground(task);
        
    }

    @FXML
    private void eseguiLogout() {
        authService.logout();
        logger.info("Sessione utente chiusa dall'interfaccia.");
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/it/unibg/smartrescue/view/LoginView.fxml")
            );
            javafx.scene.Parent root = loader.load();
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/it/unibg/smartrescue/view/style.css").toExternalForm()
            );
            javafx.stage.Stage stage = (javafx.stage.Stage) contentArea.getScene().getWindow();
            stage.setTitle("Smart Rescue System — Accesso");
            stage.setScene(scene);
        } catch (Exception ex) {
            logger.error("Errore durante il ritorno al Login", ex);
            mostraErroreGenerico("Errore durante il logout.");
        }
    }

    public void mostraErroreRequisiti(String nomePosizione, String dettaglioTurno, List<String> errori) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Iscrizione non consentita");

        VBox content = new VBox(12);
        content.setStyle("-fx-padding: 16; -fx-background-color: white; -fx-pref-width: 440;");

        Label titolo = new Label("✖ Non puoi iscriverti come " + nomePosizione);
        titolo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");

        Label sottotitolo = new Label(dettaglioTurno);
        sottotitolo.setStyle("-fx-text-fill: #475569;");

        VBox listaErrori = new VBox(6);
        listaErrori.getStyleClass().add("alert-error");
        for (String err : errori) {
            Label l = new Label("✖ " + err);
            l.setWrapText(true);
            listaErrori.getChildren().add(l);
        }

        content.getChildren().addAll(titolo, sottotitolo, listaErrori);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/it/unibg/smartrescue/view/style.css").toExternalForm()
        );

        ButtonType btnQualifiche = new ButtonType("Vedi le mie qualifiche", ButtonBar.ButtonData.OTHER);
        ButtonType btnChiudi = new ButtonType("Scegli un'altra posizione", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnQualifiche, btnChiudi);

        Optional<ButtonType> scelta = dialog.showAndWait();
        if (scelta.isPresent() && scelta.get() == btnQualifiche) {
            tabProfiloSelezionato = "Patenti e scadenze";
            mostraProfilo();
        }
    }

    public boolean chiediConfermaAnnullamento(String titolo, String messaggio) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titolo);
        alert.setHeaderText(null);
        alert.setContentText(messaggio);
        Optional<ButtonType> esito = alert.showAndWait();
        return esito.isPresent() && esito.get() == ButtonType.OK;
    }

    private void avviaTaskInBackground(Task<?> task) {
        Thread worker = new Thread(task, "SmartRescue-DB-Worker");
        worker.setDaemon(true);
        worker.start();
    }

    private VBox creaIndicatoreCaricamento(String messaggio) {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("card");
        Label lbl = new Label("⏳ " + messaggio);
        lbl.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0284C7;");
        box.getChildren().add(lbl);
        return box;
    }

    private void mostraErroreGenerico(String testo) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Errore di sistema");
        alert.setHeaderText(null);
        alert.setContentText(testo);
        alert.showAndWait();
    }

    private HBox creaRigaTurnoHome(String giornoSett, String numero, String titolo, String dettaglio, String stato, String badgeClass, Turno turno) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-padding: 10 12;");

        VBox dataBox = new VBox(0);
        dataBox.setAlignment(Pos.CENTER);
        dataBox.setMinWidth(46);
        dataBox.setStyle("-fx-background-color: #E0F2FE; -fx-background-radius: 8; -fx-padding: 6;");
        Label lG = new Label(giornoSett);
        lG.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0284C7;");
        Label lN = new Label(numero);
        lN.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        dataBox.getChildren().addAll(lG, lN);

        VBox info = new VBox(2);
        Label lT = new Label(titolo);
        lT.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lD = new Label(dettaglio);
        lD.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        info.getChildren().addAll(lT, lD);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = creaBadge(stato, badgeClass);
        Button btnApri = new Button("Dettagli");
        btnApri.setMinWidth(Region.USE_PREF_SIZE);
        btnApri.getStyleClass().add("btn-secondary");
        btnApri.setOnAction(e -> {
            giornoSelezionato = turno.getData().getDayOfMonth();
            areaSelezionata = (turno.getAreaServizio() != null) ? turno.getAreaServizio().getNome() : "Tutte";
            categoriaSelezionata = (turno.getAreaServizio() != null) ? turno.getAreaServizio().getCategoria() : null;
            mostraCalendario();
        });

        row.getChildren().addAll(dataBox, info, spacer, badge, btnApri);
        return row;
    }

    private VBox creaRigaComunicazione(String testo, String data) {
        VBox item = new VBox(2);
        item.setStyle("-fx-padding: 8 0; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0;");
        Label lT = new Label("• " + testo);
        lT.setWrapText(true);
        lT.setStyle("-fx-text-fill: #1E293B;");
        Label lD = new Label(data);
        lD.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8;");
        item.getChildren().addAll(lT, lD);
        return item;
    }

    private HBox creaRigaQualifica(String nome, String scadenza, String stato, String badgeClass) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-padding: 10 14;");
        VBox info = new VBox(2);
        Label lN = new Label(nome);
        lN.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lS = new Label(scadenza);
        lS.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        info.getChildren().addAll(lN, lS);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        row.getChildren().addAll(info, spacer, creaBadge(stato, badgeClass));
        return row;
    }

    private Label creaBadge(String testo, String styleClass) {
        Label l = new Label(testo);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.getStyleClass().add(styleClass);
        return l;
    }

    private void cambiaVista(Node nodo) {
        contentArea.getChildren().setAll(nodo);
    }

    private void impostaVisibilita(Button btn, boolean visibile) {
        btn.setVisible(visibile);
        btn.setManaged(visibile);
    }

    private void attivaBottone(Button attivo) {
        List<Button> tutti = List.of(
                btnHome, btnCalendario, btnStatoTurno, btnProfilo,
                btnAdminMezzi, btnAdminTurni, btnAdminVolontari
        );
        for (Button b : tutti) {
            b.getStyleClass().remove("nav-button-active");
        }
        if (!attivo.getStyleClass().contains("nav-button-active")) {
            attivo.getStyleClass().add("nav-button-active");
        }
    }

    private VBox creaPlaceholder(String titolo, String descrizione) {
        VBox box = new VBox(10);
        box.getStyleClass().add("card");
        Label t = new Label(titolo);
        t.getStyleClass().add("page-title");
        Label d = new Label(descrizione);
        d.setStyle("-fx-text-fill: #64748B;");
        box.getChildren().addAll(t, d);
        return box;
    }

    private String formattaRuolo(RuoloUtente ruolo) {
        if (ruolo == null) return "";
        return switch (ruolo) {
            case VOLONTARIO -> "Volontario";
            case CAPOTURNO -> "Capoturno";
            case AMMINISTRATORE -> "Amministratore";
        };
    }

    private String formattaCategoria(CategoriaServizio cat) {
        if (cat == null) return "";
        return switch (cat) {
            case EMERGENZA -> "🚑 Emergenza";
            case EVENTI_AMBULATORI -> "🏥 Eventi e Ambulatori";
            case SOCIALE -> "🤝 Sociale";
            case LOGISTICA_CENTRALINO -> "📦 Logistica & Centralino";
            case MENSE -> "🍽️ Mense";
        };
    }
}