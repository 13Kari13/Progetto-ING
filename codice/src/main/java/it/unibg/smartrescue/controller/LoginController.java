package it.unibg.smartrescue.controller;

import it.unibg.smartrescue.dao.QualificaDAO;
import it.unibg.smartrescue.dao.QualificaDAOImpl;
import it.unibg.smartrescue.database.DemoDataSeeder;
import it.unibg.smartrescue.model.Utente;
import it.unibg.smartrescue.service.AuthService;
import it.unibg.smartrescue.service.SessioneUtente;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Controller JavaFX per la schermata di autenticazione (FUN.1, GUI.1, NFR.4, NFR.8).
 */
public class LoginController {

    private static final Logger logger = LogManager.getLogger(LoginController.class);

    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnAccedi;
    @FXML private Label lblErrore;
    @FXML private Label lblStato;

    private final AuthService authService = new AuthService();
    private final QualificaDAO qualificaDAO = new QualificaDAOImpl();

    @FXML
    private void eseguiLogin() {
        String email = txtEmail.getText() != null ? txtEmail.getText().trim() : "";
        String password = txtPassword.getText() != null ? txtPassword.getText() : "";

        if (email.isEmpty() || password.isEmpty()) {
            mostraErrore("Inserisci sia email che password.");
            return;
        }

        nascondiErrore();
        btnAccedi.setDisable(true);
        lblStato.setText("⏳ Verifica credenziali in corso...");

        Task<Utente> task = new Task<>() {
            @Override
            protected Utente call() {
                DemoDataSeeder.inizializzaDatiDemoSeVuoto();
                boolean ok = authService.login(email, password);
                if (!ok) {
                    return null;
                }
                Utente loggato = SessioneUtente.getInstance().getUtenteCorrente();
                if (loggato != null) {
                    loggato.setQualifiche(qualificaDAO.trovaQualifichePerUtente(loggato.getIdUtente()));
                }
                return loggato;
            }
        };

        task.setOnSucceeded(e -> {
            btnAccedi.setDisable(false);
            lblStato.setText("");
            Utente loggato = task.getValue();
            if (loggato == null) {
                mostraErrore("Email o password non validi, oppure account disattivato.");
                return;
            }
            apriMainView(loggato);
        });

        task.setOnFailed(e -> {
            btnAccedi.setDisable(false);
            lblStato.setText("");
            logger.error("Errore tecnico durante il login", task.getException());
            mostraErrore("Errore durante l'accesso al database.");
        });

        Thread worker = new Thread(task, "SmartRescue-Auth-Worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void apriMainView(Utente utente) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/it/unibg/smartrescue/view/MainView.fxml"));
            Parent root = loader.load();
            MainController mainController = loader.getController();
            mainController.impostaUtente(utente);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/it/unibg/smartrescue/view/style.css").toExternalForm());

            Stage stage = (Stage) btnAccedi.getScene().getWindow();
            stage.setTitle("Smart Rescue System — " + utente.getNome() + " " + utente.getCognome());
            stage.setScene(scene);
        } catch (Exception ex) {
            logger.error("Errore durante apertura MainView", ex);
            mostraErrore("Impossibile aprire la schermata principale.");
        }
    }

    private void mostraErrore(String msg) {
        lblErrore.setText("✖ " + msg);
        lblErrore.setVisible(true);
        lblErrore.setManaged(true);
    }

    private void nascondiErrore() {
        lblErrore.setVisible(false);
        lblErrore.setManaged(false);
    }
}