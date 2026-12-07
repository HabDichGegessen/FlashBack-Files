package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.AddPhotoToAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.AssignTagUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RemoveTagUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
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
import javafx.util.StringConverter;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Albumansicht (FA-07), Aufbau und Beschriftungen wie im Prototyp: Fotos als Kacheln mit Bild, Titel und
 * Beschreibung, Tags, Tagfilter und Aufnahme in weitere Alben (CR-1). Die Bilder holt
 * {@link ShowAlbumUseCase#readPhoto} im Hintergrund, damit die Oberfläche bedienbar bleibt (NFA-01); verkleinert wird
 * beim Dekodieren, gespeichert wird nichts. Ein nicht lesbares Foto zeigt an seiner Stelle einen Hinweis (A-08).
 */
final class AlbumView extends BorderPane {

    private record FilterChoice(String label, PhotoTag tag) {
    }

    private static final FilterChoice ALL_PHOTOS = new FilterChoice("Alle", null);

    /** Log für die Messung nach A-14: Klick auf das Album bis das letzte Foto gezeichnet ist. */
    static final System.Logger TIMING = System.getLogger("de.dhbw.photoalbum.ui.timing");

    /** Kachelgröße wie im Prototyp; dekodiert wird doppelt so groß, damit es auf HiDPI-Bildschirmen scharf ist. */
    private static final double TILE_WIDTH = 160;
    private static final double TILE_HEIGHT = 125;

    private final ShowAlbumUseCase showAlbum;
    private final AddPhotoUseCase addPhoto;
    private final RemovePhotoUseCase removePhoto;
    private final DescribePhotoUseCase describePhoto;
    private final AddPhotoToAlbumUseCase addPhotoToAlbum;
    private final AssignTagUseCase assignTag;
    private final RemoveTagUseCase removeTag;
    private final AlbumId albumId;
    private final String albumName;
    private final long clickedNanos;

    private final Label count = new Label();
    private final Label message = new Label();
    private final ComboBox<FilterChoice> tagFilter = new ComboBox<>();
    private final FlowPane tiles = new FlowPane(14, 14);
    private final ScrollPane photoList = new ScrollPane(tiles);
    private final Label empty = new Label(
"Noch keine Fotos in diesem Album.\nFüge mit „+ Foto hinzufügen“ das erste hinzu.");
    /** Verkleinerte Bilder, solange das Album offen ist; nur auf dem Oberflächen-Thread benutzt. */
    private final Map<PhotoId, Image> images = new HashMap<>();
    private List<Photo> allPhotos = List.of();
    private final ExecutorService loader = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors(),
            Thread.ofPlatform().name("photo-loader").daemon().factory());
    /** Fotos, die beim Öffnen noch nicht fertig angezeigt sind (A-14). */
    private int pending;

    AlbumView(Album album, long clickedNanos, Runnable back, ShowAlbumUseCase showAlbum, AddPhotoUseCase addPhoto,
              RemovePhotoUseCase removePhoto, DescribePhotoUseCase describePhoto,
              AddPhotoToAlbumUseCase addPhotoToAlbum, AssignTagUseCase assignTag, RemoveTagUseCase removeTag) {
        this.showAlbum = showAlbum;
        this.addPhoto = addPhoto;
        this.removePhoto = removePhoto;
        this.describePhoto = describePhoto;
        this.addPhotoToAlbum = addPhotoToAlbum;
        this.assignTag = assignTag;
        this.removeTag = removeTag;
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
        setTop(new VBox(toolbar(back), filterBar(), message));
        tiles.setPadding(new Insets(18));
        FlashbackStyle.tiltAlternately(tiles);
        photoList.setFitToWidth(true);
        empty.setTextAlignment(TextAlignment.CENTER);
        empty.getStyleClass().add("empty-text");
        tagFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(FilterChoice choice) {
                return choice == null ? ALL_PHOTOS.label() : choice.label();
            }

            @Override
            public FilterChoice fromString(String value) {
                return tagFilter.getItems().stream().filter(choice -> choice.label().equals(value))
                        .findFirst().orElse(ALL_PHOTOS);
            }
        });
        tagFilter.setOnAction(event -> applyFilter());
        refreshPhotos(true);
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

    private HBox filterBar() {
        Label label = new Label("Nach Tag filtern:");
        label.getStyleClass().add("muted");
        tagFilter.setPrefWidth(220);
        HBox filterBar = new HBox(10, label, tagFilter);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(8, 18, 10, 18));
        return filterBar;
    }

    private void updateCount() {
        FilterChoice selected = tagFilter.getValue();
        int visible = tiles.getChildren().size();
        if (selected == null || selected.tag() == null) {
            count.setText(allPhotos.size() + " von " + Album.MAX_PHOTOS + " Fotos");
        } else {
            count.setText(visible + " Treffer");
        }
        setCenter(allPhotos.isEmpty() ? empty : photoList);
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
        Label tags = new Label(photo.tags().isEmpty() ? "" : "Tags: " + photo.tags().stream()
                .map(PhotoTag::value).reduce((left, right) -> left + " · " + right).orElse(""));
        tags.getStyleClass().add("muted");
        tags.setWrapText(true);
        Button describe = new Button("Beschreiben");
        Button manageTags = new Button("Tags");
        Button addToAlbum = new Button("+ Album");
        Button remove = new Button("Entfernen");
        remove.getStyleClass().add("danger-link");
        HBox actions = new HBox(4, describe, manageTags, addToAlbum);
        VBox tile = new VBox(4, slot, title, description);
        if (!photo.tags().isEmpty()) {
            tile.getChildren().add(tags);
        }
        tile.getChildren().addAll(actions, remove);
        describe.setOnAction(event -> onDescribe(photo, tile));
        manageTags.setOnAction(event -> onManageTags(photo));
        addToAlbum.setOnAction(event -> onAddToAlbum(photo));
        remove.setOnAction(event -> onRemove(photo));
        tile.setPrefWidth(TILE_WIDTH + 48);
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
        showMessage(reason.message(), styleClass);
    }

    private void showMessage(String text, String styleClass) {
        message.setText(text);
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
        if (!(result instanceof Result.Error<PhotoId>)) {
            refreshPhotos(false);
        }
    }

    /** Lädt Fotos und Filteroptionen über Use Cases; Fehler bleiben sichtbar und ersetzen keine gespeicherten Daten. */
    private void refreshPhotos(boolean measured) {
        Result<List<Photo>> result = showAlbum.photosOf(albumId);
        if (!(result instanceof Result.Ok<List<Photo>> ok)) {
            showMessage(result);
            return;
        }
        allPhotos = ok.value();
        updateFilterOptions();
        applyFilter(measured);
    }

    private void updateFilterOptions() {
        Result<List<PhotoTag>> result = showAlbum.tagsOf(albumId);
        if (!(result instanceof Result.Ok<List<PhotoTag>> ok)) {
            showMessage(result);
            return;
        }
        FilterChoice selected = tagFilter.getValue();
        List<FilterChoice> choices = ok.value().stream()
                .sorted(Comparator.comparing(tag -> tag.value().toLowerCase(Locale.ROOT)))
                .map(tag -> new FilterChoice(filterLabel(tag), tag))
                .toList();
        tagFilter.getItems().setAll(ALL_PHOTOS);
        tagFilter.getItems().addAll(choices);
        FilterChoice replacement = selected == null || selected.tag() == null
                ? ALL_PHOTOS
                : choices.stream().filter(choice -> choice.tag().equals(selected.tag())).findFirst()
                        .orElse(ALL_PHOTOS);
        if (!Objects.equals(tagFilter.getValue(), replacement)) {
            tagFilter.setValue(replacement);
        }
    }

    private static String filterLabel(PhotoTag tag) {
        return tag.value().equalsIgnoreCase(ALL_PHOTOS.label()) ? "Tag: " + tag.value() : tag.value();
    }

    private void applyFilter() {
        applyFilter(false);
    }

    private void applyFilter(boolean measured) {
        FilterChoice selected = tagFilter.getValue();
        if (selected == null || selected.tag() == null) {
            renderPhotos(allPhotos, measured);
            return;
        }
        Result<List<Photo>> result = showAlbum.photosWithTag(albumId, selected.tag());
        if (result instanceof Result.Ok<List<Photo>> ok) {
            renderPhotos(ok.value(), measured);
        } else {
            showMessage(result);
        }
    }

    private void renderPhotos(List<Photo> photos, boolean measured) {
        pending = measured ? photos.size() : 0;
        tiles.getChildren().setAll(photos.stream().map(photo -> tile(photo, measured)).toList());
        updateCount();
    }

    private void onDescribe(Photo photo, VBox tile) {
        PhotoDescriptionDialog dialog = new PhotoDescriptionDialog(photo.title(), photo.description(),
                (title, description) -> describePhoto.execute(albumId, photo.id(), title, description));
        dialog.initOwner(getScene().getWindow());
        dialog.showAndWait().ifPresent(result -> {
            showMessage(result);
            refreshPhotos(false);
        });
    }

    private void onManageTags(Photo photo) {
        List<String> actions = photo.tags().isEmpty()
                ? List.of("Tag zuweisen") : List.of("Tag zuweisen", "Tag entfernen");
        ChoiceDialog<String> dialog = new ChoiceDialog<>(actions.getFirst(), actions);
        dialog.setTitle("Foto-Tags");
        dialog.setHeaderText("Tags für „" + (photo.title().isEmpty() ? "ohne Titel" : photo.title()) + "“");
        dialog.setContentText("Aktion:");
        dialog.initOwner(getScene().getWindow());
        FlashbackStyle.style(dialog);
        dialog.showAndWait().ifPresent(action -> {
            if (action.equals("Tag zuweisen")) {
                assignTag(photo);
            } else {
                removeTag(photo);
            }
        });
    }

    private void assignTag(Photo photo) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Tag zuweisen");
        dialog.setHeaderText("Neuen Tag für das Foto eingeben");
        dialog.setContentText("Tag:");
        dialog.initOwner(getScene().getWindow());
        FlashbackStyle.style(dialog);
        dialog.showAndWait().ifPresent(tag -> {
            Result<Void> result = assignTag.execute(albumId, photo.id(), tag);
            showMessage(result);
            if (!(result instanceof Result.Error<Void>)) {
                refreshPhotos(false);
            }
        });
    }

    private void removeTag(Photo photo) {
        List<String> values = photo.tags().stream().map(PhotoTag::value).toList();
        ChoiceDialog<String> dialog = new ChoiceDialog<>(values.getFirst(), values);
        dialog.setTitle("Tag entfernen");
        dialog.setHeaderText("Tag von diesem Foto entfernen");
        dialog.setContentText("Tag:");
        dialog.initOwner(getScene().getWindow());
        FlashbackStyle.style(dialog);
        dialog.showAndWait().ifPresent(tag -> {
            Result<Void> result = removeTag.execute(albumId, photo.id(), tag);
            showMessage(result);
            if (!(result instanceof Result.Error<Void>)) {
                refreshPhotos(false);
            }
        });
    }

    private void onAddToAlbum(Photo photo) {
        Result<List<Album>> result = showAlbum.listAlbums();
        if (!(result instanceof Result.Ok<List<Album>> ok)) {
            showMessage(result);
            return;
        }
        List<Album> targets = ok.value().stream().filter(album -> !album.id().equals(albumId)).toList();
        if (targets.isEmpty()) {
            showMessage("Lege zuerst ein weiteres Album an, um das Foto dorthin aufzunehmen.", "warning");
            return;
        }
        Map<String, Album> albumsByName = new HashMap<>();
        targets.forEach(album -> albumsByName.put(album.name().value(), album));
        ChoiceDialog<String> dialog = new ChoiceDialog<>(targets.getFirst().name().value(),
                targets.stream().map(album -> album.name().value()).toList());
        dialog.setTitle("Foto in weiteres Album aufnehmen");
        dialog.setHeaderText("Foto in weiteres Album aufnehmen");
        dialog.setContentText("Zielalbum:");
        dialog.initOwner(getScene().getWindow());
        FlashbackStyle.style(dialog);
        dialog.showAndWait().ifPresent(name -> {
            Album target = albumsByName.get(name);
            if (target != null) {
                Result<PhotoId> added = addPhotoToAlbum.execute(albumId, target.id(), photo.id());
                showMessage(added);
            }
        });
    }

    /**
     * Rückfrage wie im Prototyp, der Fokus liegt auf „Abbrechen“. Nur „Entfernen“ ruft den Use Case auf (AK-10.2).
     * Bei warning ist das Foto trotzdem entfernt (AK-10.3).
     */
    private void onRemove(Photo photo) {
        ButtonType cancel = new ButtonType("Abbrechen", ButtonData.CANCEL_CLOSE);
        ButtonType confirm = new ButtonType("Entfernen", ButtonData.OK_DONE);
        String which = photo.title().isEmpty() ? "Dieses Foto" : "„" + photo.title() + "“";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, which + " aus dem Album „" + albumName
                + "“ entfernen?\n\nLiegt das Foto danach in keinem Album mehr, werden die eigenen Bilddaten gelöscht. "
                + "Die Originaldatei auf deinem Rechner bleibt erhalten.", cancel, confirm);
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
            images.remove(photo.id());
            refreshPhotos(false);
        }
    }
}
