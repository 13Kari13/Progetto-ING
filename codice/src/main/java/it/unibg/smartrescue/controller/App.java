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
                getClass().getResource("/it/unibg/smartrescue/view/LoginView.fxml")
        );
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                getClass().getResource("/it/unibg/smartrescue/view/style.css").toExternalForm()
        );
        primaryStage.setTitle("Smart Rescue System — Accesso");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}