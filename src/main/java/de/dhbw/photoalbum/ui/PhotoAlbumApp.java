package de.dhbw.photoalbum.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/** JavaFX-Einstieg (ADR-003). Stand block-3: leeres Fenster; Albenübersicht und Albumansicht folgen in Block 4. */
public class PhotoAlbumApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("Photo Album");
        stage.setScene(new Scene(new Label("Photo Album: Projektgerüst (block-3)"), 480, 240));
        stage.show();
    }
}
