package it.unibg.smartrescue.controller;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;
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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller principale della finestra JavaFX di Smart Rescue System.
 * Gestisce la navigazione dinamica per ruolo (FUN.2, GUI.2), la Home (GUI.1, GUI.3),
 * il Calendario turni interattivo (GUI.4, GUI.5, GUI.9), il Profilo a tab (GUI.7, GUI.8)
 * e i dialoghi di errore requisiti e conferma annullamento (GUI.6, GUI.13).
 *
 * @version 1.4
 * @since 2026-12-23
 */
public class MainController {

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

    private Utente utenteCorrente;
    private int giornoSelezionato = 10;
    private String areaSelezionata = "H12";
    private String tabProfiloSelezionato = "Qualifiche";

    /**
     * Imposta l'utente autenticato e configura le voci di menu in base al ruolo:
     * - Volontario: Home, Calendario turni, Profilo (GUI.2)
     * - Capoturno: funzioni Volontario + Stato del turno (FUN.2, GUI.2)
     * - Amministratore: Mezzi, Pianifica turni, Volontari e qualifiche
     *
     * @param utente utente autenticato
     */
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

        VBox box = new VBox(20);
        box.setStyle("-fx-padding: 4;");

        // Intestazione
        VBox header = new VBox(4);
        String nome = (utenteCorrente != null) ? utenteCorrente.getNome() : "Volontario";
        Label titolo = new Label("Ciao " + nome);
        titolo.getStyleClass().add("page-title");

        String dataOggi = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN));
        Label sottotitolo = new Label(dataOggi.substring(0, 1).toUpperCase() + dataOggi.substring(1) + " · Sede CRI di Bergamo");
        sottotitolo.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
        header.getChildren().addAll(titolo, sottotitolo);

        // Banner scadenze qualifiche (GUI.3 + GUI.9)
        HBox alertScadenze = new HBox(12);
        alertScadenze.setAlignment(Pos.CENTER_LEFT);
        alertScadenze.getStyleClass().add("alert-warning");

        Label lblAvviso = new Label("⚠ Hai 1 patente scaduta e 1 qualifica in scadenza. Senza la patente di servizio non puoi iscriverti come Autista.");
        lblAvviso.setStyle("-fx-text-fill: #92400E; -fx-font-weight: bold;");
        lblAvviso.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnVaiProfilo = new Button("Vai al profilo");
        btnVaiProfilo.getStyleClass().add("btn-secondary");
        btnVaiProfilo.setOnAction(e -> {
            tabProfiloSelezionato = "Patenti e scadenze";
            mostraProfilo();
        });
        alertScadenze.getChildren().addAll(lblAvviso, spacer, btnVaiProfilo);

        // Griglia a 2 colonne: Prossimi turni (sinistra) + Comunicazioni (destra)
        HBox rowSuperiore = new HBox(16);

        VBox cardTurni = new VBox(12);
        cardTurni.getStyleClass().add("card");
        HBox.setHgrow(cardTurni, Priority.ALWAYS);

        Label lblTurni = new Label("I miei prossimi turni");
        lblTurni.getStyleClass().add("section-title");

        cardTurni.getChildren().addAll(
                lblTurni,
                creaRigaTurnoHome("MAR", "10", "H12 · Soccorritore", "08:00–20:00 · Mezzo AMB-12", "✓ Confermato", "badge-green"),
                creaRigaTurnoHome("SAB", "21", "H12 · Soccorritore", "08:00–20:00 · Mezzo da assegnare", "● Iscritto", "badge-yellow"),
                creaRigaTurnoHome("GIO", "26", "Centralino · Volontario", "20:30–22:00 · Sede", "● Iscritto", "badge-yellow")
        );

        VBox cardComunicazioni = new VBox(12);
        cardComunicazioni.getStyleClass().add("card");
        cardComunicazioni.setPrefWidth(340);

        Label lblCom = new Label("Comunicazioni");
        lblCom.getStyleClass().add("section-title");
        cardComunicazioni.getChildren().addAll(
                lblCom,
                creaRigaComunicazione("Cercasi autista per H12 del 10 novembre", "Ieri, 18:45"),
                creaRigaComunicazione("La tua patente di servizio è scaduta il 12/09/2026", "12 settembre"),
                creaRigaComunicazione("Il turno del 21 novembre è stato confermato", "5 novembre")
        );

        rowSuperiore.getChildren().addAll(cardTurni, cardComunicazioni);

        // Card inferiore: Aree di servizio cliccabili (FUN.6)
        VBox cardAree = new VBox(12);
        cardAree.getStyleClass().add("card");
        Label lblAree = new Label("Aree di servizio");
        lblAree.getStyleClass().add("section-title");

        HBox chipAree = new HBox(10,
                creaBottoneArea("H12", "Emergenza"),
                creaBottoneArea("H24", "Emergenza"),
                creaBottoneArea("Centralino", "Emergenza"),
                creaBottoneArea("Bimbambulanza", "Eventi"),
                creaBottoneArea("Mensa", "Sociale"),
                creaBottoneArea("Sportello sociale", "Sociale")
        );
        cardAree.getChildren().addAll(lblAree, chipAree);

        box.getChildren().addAll(header, alertScadenze, rowSuperiore, cardAree);

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    @FXML
    private void mostraCalendario() {
        attivaBottone(btnCalendario);

        VBox box = new VBox(18);

        // Intestazione
        VBox header = new VBox(4);
        Label titolo = new Label("Calendario turni · " + areaSelezionata);
        titolo.getStyleClass().add("page-title");
        Label sub = new Label("Scegli area di servizio e giorno per consultare posizioni, requisiti, copertura e mezzo.");
        sub.setStyle("-fx-text-fill: #64748B;");
        header.getChildren().addAll(titolo, sub);

        // Filtro rapido aree cliccabile (GUI.4)
        HBox filtriAree = new HBox(8);
        String[] aree = {"H12", "H24", "Centralino", "Bimbambulanza", "Mensa", "Sportello sociale"};
        for (String area : aree) {
            Button b = new Button(area);
            b.getStyleClass().add(area.equals(areaSelezionata) ? "btn-primary" : "btn-secondary");
            b.setOnAction(e -> {
                areaSelezionata = area;
                mostraCalendario();
            });
            filtriAree.getChildren().add(b);
        }

        // Layout principale: Griglia calendario (sinistra) + Dettaglio turno (destra)
        HBox contenuto = new HBox(16);

        // --- CARD CALENDARIO MENSILE ---
        VBox cardCal = new VBox(12);
        cardCal.getStyleClass().add("card");
        cardCal.setPrefWidth(420);

        YearMonth meseCorrente = YearMonth.now();
        String nomeMese = meseCorrente.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN));
        Label lblMese = new Label(nomeMese.substring(0, 1).toUpperCase() + nomeMese.substring(1));
        lblMese.getStyleClass().add("section-title");

        GridPane griglia = new GridPane();
        griglia.setHgap(6);
        griglia.setVgap(6);

        String[] giorni = {"L", "M", "M", "G", "V", "S", "D"};
        for (int col = 0; col < 7; col++) {
            Label g = new Label(giorni[col]);
            g.setStyle("-fx-font-weight: bold; -fx-text-fill: #64748B; -fx-padding: 4 0 4 0;");
            g.setMinWidth(44);
            g.setAlignment(Pos.CENTER);
            griglia.add(g, col, 0);
        }

        LocalDate primo = meseCorrente.atDay(1);
        int offset = primo.getDayOfWeek().getValue() - 1;
        int giorniMese = meseCorrente.lengthOfMonth();

        // --- CARD DETTAGLIO TURNO ---
        VBox cardDettaglio = new VBox(14);
        cardDettaglio.getStyleClass().add("card");
        HBox.setHgrow(cardDettaglio, Priority.ALWAYS);

        Runnable aggiornaDettaglio = () -> {
            cardDettaglio.getChildren().clear();
            boolean richiedeMezzo = areaSelezionata.equals("H12")
                    || areaSelezionata.equals("H24")
                    || areaSelezionata.equals("Bimbambulanza");

            String orario = switch (areaSelezionata) {
                case "H12" -> "08:00–20:00";
                case "H24" -> "00:00–24:00";
                case "Centralino" -> "20:30–22:00";
                case "Mensa" -> "18:00–21:00";
                case "Sportello sociale" -> "09:00–13:00";
                default -> "09:00–17:00";
            };

            Label lblTurno = new Label("Giorno " + giornoSelezionato + " · " + areaSelezionata + " (" + orario + ")");
            lblTurno.getStyleClass().add("section-title");

            if (giornoSelezionato % 4 == 0) {
                Label lblInfo = new Label(richiedeMezzo
                        ? "Mezzo: AMB-12 (Disponibile) · Ossigeno OK · Defibrillatore OK"
                        : "Attività di sede (nessun mezzo richiesto)");
                lblInfo.setStyle("-fx-text-fill: #475569;");
                VBox posizioni = new VBox(10,
                        creaRigaPosizione(richiedeMezzo ? "Capo equipaggio" : "Referente",
                                richiedeMezzo ? "Qualifica capo equipaggio" : "Nessun requisito speciale",
                                "Giulia Ferri", false),
                        creaRigaPosizione(richiedeMezzo ? "Autista" : "Volontario",
                                richiedeMezzo ? "Patente di servizio + Autista soccorritore" : "Operatore sociale",
                                "Paolo Gentile", false)
                );
                cardDettaglio.getChildren().addAll(lblTurno, lblInfo, posizioni);
            } else if (giornoSelezionato % 3 == 0 || giornoSelezionato == 10) {
                Label lblInfo = new Label(richiedeMezzo
                        ? "Mezzo: AMB-12 (Disponibile) · Ossigeno OK · Defibrillatore OK"
                        : "Attività di sede (nessun mezzo richiesto)");
                lblInfo.setStyle("-fx-text-fill: #475569;");

                VBox posizioni = new VBox(10);
                if (richiedeMezzo) {
                    posizioni.getChildren().addAll(
                            creaRigaPosizione("Capo equipaggio", "Qualifica capo equipaggio", "Giulia Ferri", false),
                            creaRigaPosizione("Autista", "Patente di servizio + Autista soccorritore", "Posto libero", true),
                            creaRigaPosizione("Soccorritore", "Soccorritore base", "Marco Bellini", false),
                            creaRigaPosizione("Soccorritore", "Soccorritore base", "Posto libero", true)
                    );
                } else {
                    posizioni.getChildren().addAll(
                            creaRigaPosizione("Referente attività", "Operatore sociale", "Giulia Ferri", false),
                            creaRigaPosizione("Volontario", "Nessun requisito", "Posto libero", true),
                            creaRigaPosizione("Volontario", "Nessun requisito", "Posto libero", true)
                    );
                }
                cardDettaglio.getChildren().addAll(lblTurno, lblInfo, posizioni);
            } else {
                Label lblNessuno = new Label("Nessun turno attivo in questa data per " + areaSelezionata + ".");
                lblNessuno.setStyle("-fx-text-fill: #64748B;");
                cardDettaglio.getChildren().addAll(lblTurno, lblNessuno);
            }
        };

        for (int day = 1; day <= giorniMese; day++) {
            int idx = offset + day - 1;
            int col = idx % 7;
            int row = (idx / 7) + 1;
            final int giorno = day;

            Button btnGiorno = new Button(String.valueOf(day));
            btnGiorno.setMinSize(44, 38);
            btnGiorno.setCursor(Cursor.HAND);

            if (day == giornoSelezionato) {
                btnGiorno.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
            } else if (day % 4 == 0) {
                btnGiorno.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-background-radius: 8;");
            } else if (day % 3 == 0) {
                btnGiorno.setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-background-radius: 8;");
            } else {
                btnGiorno.setStyle("-fx-background-color: #F8FAFC; -fx-text-fill: #0F172A; -fx-background-radius: 8;");
            }

            btnGiorno.setOnAction(e -> {
                giornoSelezionato = giorno;
                mostraCalendario();
            });
            griglia.add(btnGiorno, col, row);
        }

        aggiornaDettaglio.run();

        // Legenda accessibile (GUI.9: colore + testo)
        HBox legenda = new HBox(12,
                creaBadge("● Coperto", "badge-green"),
                creaBadge("● Posti liberi", "badge-yellow"),
                creaBadge("● Scoperto", "badge-red")
        );

        cardCal.getChildren().addAll(lblMese, griglia, legenda);
        contenuto.getChildren().addAll(cardCal, cardDettaglio);
        box.getChildren().addAll(header, filtriAree, contenuto);

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        cambiaVista(scroll);
    }

    @FXML
    private void mostraStatoTurno() {
        attivaBottone(btnStatoTurno);
        cambiaVista(creaPlaceholder(
                "Stato del turno",
                "Gestione equipaggio, verifica dotazioni del mezzo, ricerca sostituti idonei e conferma turno."
        ));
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

        // Layout a 2 colonne come nell'anteprima (Card profilo a sinistra + Contenuto a tab a destra)
        HBox layout = new HBox(18);

        // --- COLONNA SINISTRA: Card Avatar ---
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

        // --- COLONNA DESTRA: Tab + Tabelle ---
        VBox colonnaDestra = new VBox(16);
        HBox.setHgrow(colonnaDestra, Priority.ALWAYS);

        // Barra Tab (GUI.7 / GUI.8)
        HBox tabBar = new HBox(8);
        String[] tabs = {"Anagrafica", "Qualifiche", "Patenti e scadenze", "Corsi frequentati"};
        for (String tab : tabs) {
            Button b = new Button(tab);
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
                        creaRigaQualifica("BLSD (uso del defibrillatore)", "Scade il 20/12/2026", "⚠ In scadenza", "badge-yellow"),
                        creaRigaQualifica("Idoneità sanitaria", "Scade il 09/2027", "✓ Valida", "badge-green")
                );
            }
            case "Corsi frequentati" -> {
                Label t = new Label("Corsi frequentati");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Corso Base Volontari CRI", "Completato nel 2024", "✓ Superato", "badge-green"),
                        creaRigaQualifica("Corso BLSD e Defibrillatore", "Completato il 20/12/2024", "✓ Superato", "badge-green"),
                        creaRigaQualifica("Operatore Sociale", "Completato il 05/10/2025", "✓ Superato", "badge-green")
                );
            }
            default -> {
                Label t = new Label("Qualifiche attive");
                t.getStyleClass().add("section-title");
                cardContenuto.getChildren().addAll(
                        t,
                        creaRigaQualifica("Soccorritore base", "Rilasciata il 12/03/2024 · Scade il 12/03/2027", "✓ Valida", "badge-green"),
                        creaRigaQualifica("BLSD (uso del defibrillatore)", "Rilasciata il 20/12/2024 · Scade il 20/12/2026", "⚠ In scadenza", "badge-yellow"),
                        creaRigaQualifica("Operatore sociale", "Rilasciata il 05/10/2025 · Nessuna scadenza", "✓ Valida", "badge-green"),
                        creaRigaQualifica("Patente di servizio", "Scaduta il 12/09/2026", "✖ Scaduta", "badge-red")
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
        cambiaVista(creaPlaceholder(
                "Gestione mezzi",
                "Elenco mezzi con tipo, stato operativo, dotazioni e prossima manutenzione."
        ));
    }

    @FXML
    private void mostraAdminTurni() {
        attivaBottone(btnAdminTurni);
        cambiaVista(creaPlaceholder(
                "Pianifica turni",
                "Creazione turni con area di servizio, orari, posizioni, requisiti e mezzo."
        ));
    }

    @FXML
    private void mostraAdminVolontari() {
        attivaBottone(btnAdminVolontari);
        cambiaVista(creaPlaceholder(
                "Volontari e qualifiche",
                "Gestione anagrafiche, ruoli, qualifiche e relative scadenze."
        ));
    }

    @FXML
    private void eseguiLogout() {
        System.out.println("Logout eseguito.");
    }

    /**
     * Mostra la finestra di blocco iscrizione indicando i requisiti mancanti o scaduti (FUN.12, GUI.6).
     *
     * @param nomePosizione  ruolo richiesto nel turno (es. "Autista")
     * @param dettaglioTurno data e fascia oraria del turno
     * @param errori         elenco dei motivi di blocco restituiti da TurnoService
     */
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

    /**
     * Chiede conferma all'utente prima di un'azione di annullamento (iscrizione o turno - GUI.13).
     *
     * @param titolo    titolo della finestra
     * @param messaggio descrizione dell'azione da confermare
     * @return true se l'utente conferma, false altrimenti
     */
    public boolean chiediConfermaAnnullamento(String titolo, String messaggio) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titolo);
        alert.setHeaderText(null);
        alert.setContentText(messaggio);
        Optional<ButtonType> esito = alert.showAndWait();
        return esito.isPresent() && esito.get() == ButtonType.OK;
    }

    // --- HELPER GRAFICI ---

    private HBox creaRigaTurnoHome(String giornoSett, String numero, String titolo, String dettaglio, String stato, String badgeClass) {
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
        Button btnAnnulla = new Button("Annulla");
        btnAnnulla.getStyleClass().add("btn-secondary");
        btnAnnulla.setOnAction(e -> chiediConfermaAnnullamento(
                "Annulla iscrizione",
                "Sei sicuro di voler annullare la tua iscrizione al turno " + titolo + "?"
        ));

        row.getChildren().addAll(dataBox, info, spacer, badge, btnAnnulla);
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

    private Button creaBottoneArea(String nome, String categoria) {
        Button b = new Button(nome + "\n" + categoria);
        b.getStyleClass().add("btn-secondary");
        b.setStyle("-fx-alignment: CENTER_LEFT; -fx-padding: 8 14;");
        b.setOnAction(e -> {
            areaSelezionata = nome;
            mostraCalendario();
        });
        return b;
    }

    private HBox creaRigaPosizione(String ruolo, String requisito, String assegnato, boolean libera) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-padding: 10 14;");

        VBox info = new VBox(2);
        Label lR = new Label(ruolo);
        lR.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lReq = new Label(requisito);
        lReq.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        info.getChildren().addAll(lR, lReq);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        if (libera) {
            Button btnIscriviti = new Button("Iscriviti");
            btnIscriviti.getStyleClass().add("btn-primary");
            btnIscriviti.setOnAction(e -> {
                if ("Autista".equals(ruolo)) {
                    mostraErroreRequisiti(
                            "Autista",
                            areaSelezionata + " · Giorno " + giornoSelezionato,
                            List.of("Patente di servizio mancante o scaduta il 12/09/2026")
                    );
                }
            });
            row.getChildren().addAll(info, spacer, creaBadge("Posto libero", "badge-yellow"), btnIscriviti);
        } else {
            row.getChildren().addAll(info, spacer, creaBadge("✓ " + assegnato, "badge-green"));
        }
        return row;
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
        if (ruolo == null) {
            return "";
        }
        return switch (ruolo) {
            case VOLONTARIO -> "Volontario";
            case CAPOTURNO -> "Capoturno";
            case AMMINISTRATORE -> "Amministratore";
        };
    }
}