package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Albumansicht (FA-07), Aufbau und Beschriftungen wie im Prototyp: Fotos als Kacheln mit Bild, Titel und
 * Beschreibung; Hinzufügen (FA-01 bis FA-04), Beschreiben (FA-05) und Entfernen nach Rückfrage (FA-10). Die Bilder
 * holt {@link ShowAlbumUseCase#readPhoto} im Hintergrund, damit die Oberfläche bedienbar bleibt (NFA-01); verkleinert
 * wird beim Dekodieren, gespeichert wird nichts. Ein nicht lesbares Foto zeigt an seiner Stelle einen Hinweis (A-08).
 */
final class AlbumView extends BorderPane {

    /** Log für die Messung nach A-14: Klick auf das Album bis das letzte Foto gezeichnet ist. */
    static final System.Logger TIMING = System.getLogger("de.dhbw.photoalbum.ui.timing");

    /** Kachelgröße wie im Prototyp; dekodiert wird doppelt so groß, damit es auf HiDPI-Bildschirmen scharf ist. */
    private static final double TILE_WIDTH = 160;
    private static final double TILE_HEIGHT = 125;

    private final ShowAlbumUseCase showAlbum;
    private final AddPhotoUseCase addPhoto;
    private final RemovePhotoUseCase removePhoto;
    private final DescribePhotoUseCase describePhoto;
    private final AlbumId albumId;
    private final String albumName;
    private final long clickedNanos;

    private final Label count = new Label();
    private final Label message = new Label();
    private final FlowPane tiles = new FlowPane(14, 14);
    private final ScrollPane photoList = new ScrollPane(tiles);
    private final Label empty = new Label(
"Noch keine Fotos in diesem Album.\nFüge mit „+ Foto hinzufügen“ das erste hinzu.");
    /** Verkleinerte Bilder, solange das Album offen ist; nur auf dem Oberflächen-Thread benutzt. */
    private final Map<PhotoId, Image> images = new HashMap<>();
    private final ExecutorService loader = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors(),
            Thread.ofPlatform().name("photo-loader").daemon().factory());
    /** Fotos, die beim Öffnen noch nicht fertig angezeigt sind (A-14). */
    private int pending;

    AlbumView(Album album, long clickedNanos, Runnable back, ShowAlbumUseCase showAlbum, AddPhotoUseCase addPhoto,
              RemovePhotoUseCase removePhoto, DescribePhotoUseCase describePhoto) {
        this.showAlbum = showAlbum;
        this.addPhoto = addPhoto;
        this.removePhoto = removePhoto;
        this.describePhoto = describePhoto;
        this.albumId = album.id();
        this.albumName = album.name().value();
        this.clickedNanos = clickedNanos;

        getStyleClass().add("app-view");
        message.getStyleClass().add("message");
        Region messageIcon = new Region();
        messageIcon.getStyleClass().add("message-icon");
        message.setGraphic(messageIcon);
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setPadding(new Insets(10, 12, 10, 12));
        message.managedProperty().bind(message.visibleProperty());
        message.setVisible(false);
        VBox.setMargin(message, new Insets(0, 18, 0, 18));
        setTop(new VBox(toolbar(back), message));
        tiles.setPadding(new Insets(18));
        FlashbackStyle.tiltAlternately(tiles);
        photoList.setFitToWidth(true);
        empty.setTextAlignment(TextAlignment.CENTER);
        empty.getStyleClass().add("empty-text");
        List<Photo> photos = photosOfAlbum();
        pending = photos.size();
        photos.forEach(photo -> tiles.getChildren().add(tile(photo, true)));
        updateCount();
    }

    private HBox toolbar(Runnable back) {
        Button backButton = new Button("← Alben");
        backButton.setOnAction(event -> {
            loader.shutdownNow();
            back.run();
        });
        Label title = new Label(albumName);
        title.getStyleClass().add("header-title");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        count.getStyleClass().add("muted");
        Button add = new Button("+ Foto hinzufügen");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> onAdd());
        ImageView logo = new ImageView(new Image(FlashbackStyle.LOGO, 32, 32, true, true));
        logo.getStyleClass().add("app-logo");
        HBox toolbar = new HBox(10, logo, backButton, title, count, add);
        toolbar.getStyleClass().add("header");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(14, 18, 14, 18));
        return toolbar;
    }

    private void updateCount() {
        count.setText(tiles.getChildren().size() + " von " + Album.MAX_PHOTOS + " Fotos");
        setCenter(tiles.getChildren().isEmpty() ? empty : photoList);
    }

    private VBox tile(Photo photo, boolean measured) {
        StackPane slot = new StackPane();
        slot.setPrefSize(TILE_WIDTH, TILE_HEIGHT);
        slot.getStyleClass().add("photo-slot");
        Image cached = images.get(photo.id());
        if (cached != null) {
            slot.getChildren().add(imageView(cached));
        } else {
            load(photo.id(), slot, measured);
        }
        Label title = new Label(photo.title().isEmpty() ? "ohne Titel" : photo.title());
        title.getStyleClass().add(photo.title().isEmpty() ? "untitled" : "photo-title");
        Label description = new Label(photo.description());
        description.getStyleClass().add("photo-description");
        Button describe = new Button("Beschreiben");
        Button remove = new Button("Entfernen");
        remove.getStyleClass().add("danger-link");
        VBox tile = new VBox(4, slot, title, description, new HBox(6, describe, remove));
        describe.setOnAction(event -> onDescribe(photo, tile));
        remove.setOnAction(event -> onRemove(photo, tile));
        tile.setPrefWidth(TILE_WIDTH + 16);
        tile.getStyleClass().addAll("polaroid", "photo-tile");
        return tile;
    }

    /**
     * Liest und dekodiert das Bild im Hintergrund und setzt es auf dem Oberflächen-Thread. Liefert der Use Case einen
     * Fehler oder lässt sich das Bild nicht dekodieren, steht an seiner Stelle ein Hinweis (A-08, AK-07.2).
     */
    private void load(PhotoId photoId, StackPane slot, boolean measured) {
        loader.execute(() -> {
            Result<byte[]> result = showAlbum.readPhoto(albumId, photoId);
            Image image = result instanceof Result.Ok<byte[]> ok
                    ? new Image(new ByteArrayInputStream(ok.value()), 2 * TILE_WIDTH, 2 * TILE_HEIGHT, true, true)
                    : null;
            Platform.runLater(() -> {
                if (loader.isShutdown()) {
                    return;
                }
                if (image != null && !image.isError()) {
                    images.put(photoId, image);
                    slot.getChildren().setAll(imageView(image));
                } else {
                    slot.getChildren().setAll(hint(result));
                }
                if (measured && --pending == 0) {
                    logWhenDrawn();
                }
            });
        });
    }

    private static ImageView imageView(Image image) {
        ImageView view = new ImageView(image);
        view.setFitWidth(TILE_WIDTH);
        view.setFitHeight(TILE_HEIGHT);
        view.setPreserveRatio(true);
        return view;
    }

    /** Meldung aus dem Result; lässt sich ein gelesenes Bild nicht dekodieren, die vorhandene Meldung für A-08. */
    private static Label hint(Result<byte[]> result) {
        Label hint = new Label(result instanceof Result.Error<byte[]> error
                ? error.reason().message() : Reason.PHOTO_UNREADABLE.message());
        hint.setWrapText(true);
        hint.setTextAlignment(TextAlignment.CENTER);
        hint.setMaxWidth(TILE_WIDTH - 16);
        hint.getStyleClass().add("photo-hint");
        return hint;
    }

    /**
     * Zweiter Zeitstempel nach A-14. Alle Bilder sind dekodiert und in der Szene; im nächsten Puls (N) werden sie
     * gelayoutet und danach gerendert. Geloggt wird erst nach dem Layout des folgenden Pulses (N+1), als Näherung
     * für „der Frame mit dem letzten Foto ist gezeichnet“. Einen öffentlichen Hinweis auf den fertigen Frame gibt es
     * in JavaFX nicht.
     */
    private void logWhenDrawn() {
        Scene scene = getScene();
        int photos = tiles.getChildren().size();
        Runnable afterLayout = new Runnable() {
            private int pulses;

            @Override
            public void run() {
                if (++pulses == 1) {
                    Platform.requestNextPulse();
                } else if (pulses == 2) {
                    TIMING.log(System.Logger.Level.INFO, "A-14 end album=" + albumId + " photos=" + photos
                            + " at=" + Instant.now() + " durationMs=" + (System.nanoTime() - clickedNanos) / 1_000_000);
                    Platform.runLater(() -> scene.removePostLayoutPulseListener(this));
                }
            }
        };
        scene.addPostLayoutPulseListener(afterLayout);
    }

    /** Wie in der Albenübersicht: ok ohne Meldung, warning als Hinweis, error als Fehler; Text nur aus dem Result. */
    private void showMessage(Result<?> result) {
        switch (result) {
            case Result.Ok<?> ok -> message.setVisible(false);
            case Result.Warning<?> warning -> showMessage(warning.reason(), "warning");
            case Result.Error<?> error -> showMessage(error.reason(), "error");
        }
    }

    private void showMessage(Reason reason, String styleClass) {
        message.setText(reason.message());
        message.getStyleClass().removeAll("warning", "error");
        message.getStyleClass().add(styleClass);
        message.setVisible(true);
    }

    /** Dateiauswahl des Betriebssystems; geprüft wird nur im Use Case. Abbrechen ruft nichts auf (UC-05 3a). */
    private void onAdd() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Foto hinzufügen");
        chooser.getExtensionFilters().setAll(new ExtensionFilter("Bilder (*.jpg, *.jpeg, *.png)", "*.jpg", "*.jpeg",
                "*.png"), new ExtensionFilter("Alle Dateien", "*"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            add(file.toPath());
        }
    }

    private void add(Path file) {
        Result<PhotoId> result = addPhoto.execute(albumId, file);
        showMessage(result);
        if (result instanceof Result.Ok<PhotoId> ok) {
            storedPhoto(ok.value()).ifPresent(photo -> tiles.getChildren().add(tile(photo, false)));
            updateCount();
        }
    }

    /** Fotos des Albums mit Titel und Beschreibung (ADR-005); lassen sie sich nicht lesen, ein Hinweis. */
    private List<Photo> photosOfAlbum() {
        Result<List<Photo>> result = showAlbum.photosOf(albumId);
        if (!(result instanceof Result.Ok<List<Photo>> ok)) {
            showMessage(result);
            return List.of();
        }
        return ok.value();
    }

    /** Titel und Beschreibung wie gespeichert (die Domäne entfernt z. B. Leerzeichen am Rand). */
    private Optional<Photo> storedPhoto(PhotoId photoId) {
        return photosOfAlbum().stream().filter(photo -> photo.id().equals(photoId)).findFirst();
    }

    private void onDescribe(Photo photo, VBox tile) {
        PhotoDescriptionDialog dialog = new PhotoDescriptionDialog(photo.title(), photo.description(),
                (title, description) -> describePhoto.execute(albumId, photo.id(), title, description));
        dialog.initOwner(getScene().getWindow());
        dialog.showAndWait().ifPresent(result -> {
            showMessage(result);
            storedPhoto(photo.id()).ifPresent(described ->
                    tiles.getChildren().set(tiles.getChildren().indexOf(tile), tile(described, false)));
        });
    }

    /**
     * Rückfrage wie im Prototyp, der Fokus liegt auf „Abbrechen“. Nur „Entfernen“ ruft den Use Case auf (AK-10.2).
     * Bei warning ist das Foto trotzdem entfernt (AK-10.3).
     */
    private void onRemove(Photo photo, VBox tile) {
        ButtonType cancel = new ButtonType("Abbrechen", ButtonData.CANCEL_CLOSE);
        ButtonType confirm = new ButtonType("Entfernen", ButtonData.OK_DONE);
        String which = photo.title().isEmpty() ? "Dieses Foto" : "„" + photo.title() + "“";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, which + " aus dem Album „" + albumName
                + "“ entfernen?\n\nDie Originaldatei auf deinem Rechner bleibt erhalten.", cancel, confirm);
        alert.initOwner(getScene().getWindow());
        FlashbackStyle.style(alert);
        alert.setTitle("Foto entfernen?");
        alert.setHeaderText("Foto entfernen?");
        Button cancelButton = (Button) alert.getDialogPane().lookupButton(cancel);
        Button confirmButton = (Button) alert.getDialogPane().lookupButton(confirm);
        cancelButton.setDefaultButton(true);
        confirmButton.setDefaultButton(false);
        confirmButton.getStyleClass().add("confirm-danger");
        Platform.runLater(cancelButton::requestFocus);
        if (alert.showAndWait().orElse(cancel) != confirm) {
            return;
        }
        Result<Void> result = removePhoto.execute(albumId, photo.id());
        showMessage(result);
        if (!(result instanceof Result.Error<Void>)) {
            tiles.getChildren().remove(tile);
            images.remove(photo.id());
            updateCount();
        }
    }
}
