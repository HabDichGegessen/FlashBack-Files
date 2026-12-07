package de.dhbw.photoalbum.performance;

import de.dhbw.photoalbum.Main;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.stage.Window;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Ein Messdurchlauf für NFA-01 nach A-14 (TESTING.md Abschnitt 7, #73): startet die App über {@link Main} in diesem,
 * frisch gestarteten Prozess, drückt „Öffnen“ beim Album aus {@link Nfa01Fixture} und gibt die Zeile
 * {@code A-14 end … durationMs=…} aus, die die App selbst protokolliert. Danach endet der Prozess; für die nächste
 * Messung wird er neu gestartet.
 *
 * <p>Der Klick wird mit {@link Button#fire()} ausgelöst. Das ruft denselben Handler auf wie ein Mausklick, und dort
 * setzt die App den ersten Zeitstempel (A-14). Kein JUnit-Test: braucht einen Bildschirm und die Testdaten.
 */
public final class Nfa01Run {

    /** Logger der App für A-14 ({@code AlbumView.TIMING}); als Feld gehalten, damit der Handler erhalten bleibt. */
    private static final Logger TIMING = Logger.getLogger("de.dhbw.photoalbum.ui.timing");
    /** Wartezeit nach dem Erscheinen der Übersicht, bevor geklickt wird; zählt nicht zur Messzeit. */
    private static final long SETTLE_MILLIS = 2_000;
    private static final long TIMEOUT_SECONDS = 60;
    /** Das Logo in der Kopfzeile ist ebenfalls ein Bild (32 × 32), aber kein Foto. */
    private static final double LOGO_SIZE = 32;

    private Nfa01Run() {
    }

    public static void main(String[] args) throws Exception {
        CompletableFuture<String> end = new CompletableFuture<>();
        TIMING.addHandler(new Handler() {
            @Override
            public void publish(LogRecord logRecord) {
                String message = logRecord.getMessage();
                if (message != null && message.startsWith("A-14 end")) {
                    end.complete(message);
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        Main.main(args);

        Button open = openButton().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Scene scene = open.getScene();
        Executor afterSettle = CompletableFuture.delayedExecutor(SETTLE_MILLIS, TimeUnit.MILLISECONDS);
        CompletableFuture.runAsync(() -> Platform.runLater(open::fire), afterSettle);

        String endLine = end.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        System.out.println("NFA01 " + endLine + " " + shown(scene).get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        Platform.exit();
        System.exit(0);
    }

    /**
     * Angezeigte Fotos und Kacheln mit Hinweis. Der zweite Zeitstempel kommt auch, wenn ein Foto nicht dekodiert
     * werden konnte; nur bei {@code photosShown=100 hints=0} sind wirklich alle Fotos angezeigt.
     */
    private static CompletableFuture<String> shown(Scene scene) {
        CompletableFuture<String> shown = new CompletableFuture<>();
        Platform.runLater(() -> {
            long photos = scene.getRoot().lookupAll(".image-view").stream()
                    .map(ImageView.class::cast)
                    .filter(view -> view.getImage() != null && !view.getImage().isError())
                    .filter(view -> view.getImage().getWidth() > LOGO_SIZE)
                    .count();
            int hints = scene.getRoot().lookupAll(".photo-hint").size();
            shown.complete("photosShown=" + photos + " hints=" + hints);
        });
        return shown;
    }

    /** Sucht den Button „Öffnen“ der Albumkarte, sobald die Albenübersicht angezeigt wird. */
    private static CompletableFuture<Button> openButton() {
        CompletableFuture<Button> found = new CompletableFuture<>();
        Executor every100Millis = CompletableFuture.delayedExecutor(100, TimeUnit.MILLISECONDS);
        Runnable[] poll = new Runnable[1];
        poll[0] = () -> Platform.runLater(() -> {
            Optional<Button> button = Window.getWindows().stream()
                    .filter(Window::isShowing)
                    .map(window -> window.getScene() == null ? null : window.getScene().lookup(".open-button"))
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .findFirst();
            if (button.isPresent()) {
                found.complete(button.get());
            } else {
                CompletableFuture.runAsync(poll[0], every100Millis);
            }
        });
        CompletableFuture.runAsync(poll[0], every100Millis);
        return found;
    }
}
