package de.dhbw.photoalbum.ui;

import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.StageStyle;

import java.util.List;

/**
 * Stil „Flashback Files“ (#144, Teamentscheidung): Stylesheet, Logo und die zwei Dinge, die CSS allein nicht kann.
 * Nur Darstellung, keine Logik.
 */
final class FlashbackStyle {

    static final String STYLESHEET = FlashbackStyle.class.getResource("flashback.css").toExternalForm();
    static final String LOGO = FlashbackStyle.class.getResource("logo.png").toExternalForm();

    /** Drehung -1,5°, +1°, -0,5° (in flashback.css); CSS in JavaFX kennt kein :nth-child. */
    private static final List<String> TILTS = List.of("tilt-1", "tilt-2", "tilt-3");

    private FlashbackStyle() {
    }

    /** Verteilt die Drehung nach jeder Änderung neu, damit Karten und Kacheln immer abwechseln. */
    static void tiltAlternately(Pane pane) {
        pane.getChildren().addListener((ListChangeListener<Node>) change -> {
            List<Node> nodes = pane.getChildren();
            for (int i = 0; i < nodes.size(); i++) {
                nodes.get(i).getStyleClass().removeAll(TILTS);
                nodes.get(i).getStyleClass().add(TILTS.get(i % TILTS.size()));
            }
        });
    }

    /**
     * Dialog ohne Windows-Titelleiste als abgerundete Karte. Abbrechen und Esc schließen wie bisher; den Titel
     * zeigt die Kopfzeile in der Karte. Muss vor dem Anzeigen aufgerufen werden.
     */
    static void style(Dialog<?> dialog) {
        dialog.initStyle(StageStyle.TRANSPARENT);
        // sonst schneidet JavaFX den Text der Rückfragen bei größeren Abständen mit „…“ ab
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        Scene scene = dialog.getDialogPane().getScene();
        scene.setFill(Color.TRANSPARENT);
        scene.getRoot().getStyleClass().add("dialog-root");
        scene.getStylesheets().add(STYLESHEET);
    }
}
