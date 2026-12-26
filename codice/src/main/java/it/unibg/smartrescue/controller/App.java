package it.unibg.smartrescue.controller;

import it.unibg.smartrescue.controller.MainController;
import it.unibg.smartrescue.model.RuoloUtente;
import it.unibg.smartrescue.model.Utente;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Classe di avvio JavaFX per testare la finestra principale (#94)
 * e la navigazione dinamica per ruolo.
 *
 * @version 1.0
 * @since 2026-12-23
 */
public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/it/unibg/smartrescue/view/MainView.fxml")
        );
        Parent root = loader.load();

        // Recupera il controller e simula un utente loggato per il test
        MainController controller = loader.getController();

     // Assicura che il database sia popolato con utenti, turni e requisiti reali
        it.unibg.smartrescue.database.DemoDataSeeder.inizializzaDatiDemoSeVuoto();
        it.unibg.smartrescue.dao.UtenteDAO utenteDAO = new it.unibg.smartrescue.dao.UtenteDAOImpl();
        it.unibg.smartrescue.dao.QualificaDAO qualificaDAO = new it.unibg.smartrescue.dao.QualificaDAOImpl();

        Utente utenteDiTest = utenteDAO.trovaPerEmail("anna@cri.it");
        if (utenteDiTest == null) {
            utenteDiTest = new Utente("Anna", "Rossi", "anna@cri.it", "hash", "3331234567", RuoloUtente.VOLONTARIO, true);
            utenteDAO.salva(utenteDiTest);
        }
        // Carica le qualifiche vere di Anna (con PAT_CRI_EM scaduta!)
        utenteDiTest.setQualifiche(qualificaDAO.trovaQualifichePerUtente(utenteDiTest.getIdUtente()));

        controller.impostaUtente(utenteDiTest);
        controller.impostaUtente(utenteDiTest);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                getClass().getResource("/it/unibg/smartrescue/view/style.css").toExternalForm()
        );
        primaryStage.setTitle("Smart Rescue System");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}