package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.domain.Album;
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

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Albenübersicht, die Startansicht der App; Aufbau und Beschriftungen wie im Prototyp. Zeigt alle Alben und bietet
 * Öffnen (FA-07), Anlegen (FA-06), Umbenennen (FA-08) und Löschen nach Rückfrage (FA-09). Ruft nur Use Cases auf
 * und zeigt nur die Meldung aus dem {@link Result} (ADR-003): ok ohne Meldung, warning als Hinweis, error als Fehler.
 */
final class AlbumOverview extends BorderPane {

    /** Erzeugt die Albumansicht; {@code back} führt zurück zur Übersicht. */
    interface AlbumViewFactory {
        AlbumView create(Album album, long clickedNanos, Runnable back);
    }

    private final ShowAlbumUseCase showAlbum;
    private final CreateAlbumUseCase createAlbum;
    private final RenameAlbumUseCase renameAlbum;
    private final DeleteAlbumUseCase deleteAlbum;
    private final AlbumViewFactory albumView;

    private final Label count = new Label();
    private final Label message = new Label();
    private final FlowPane cards = new FlowPane(16, 16);
    private final ScrollPane albumList = new ScrollPane(cards);
    private final Label empty = new Label("Noch keine Alben.\nLege mit „+ Neues Album“ dein erstes Album an.");

    AlbumOverview(ShowAlbumUseCase showAlbum, CreateAlbumUseCase createAlbum,
                  RenameAlbumUseCase renameAlbum, DeleteAlbumUseCase deleteAlbum, AlbumViewFactory albumView) {
        this.showAlbum = Objects.requireNonNull(showAlbum, "showAlbum");
        this.createAlbum = Objects.requireNonNull(createAlbum, "createAlbum");
        this.renameAlbum = Objects.requireNonNull(renameAlbum, "renameAlbum");
        this.deleteAlbum = Objects.requireNonNull(deleteAlbum, "deleteAlbum");
        this.albumView = Objects.requireNonNull(albumView, "albumView");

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
        setTop(new VBox(toolbar(), message));

        cards.setPadding(new Insets(18));
        FlashbackStyle.tiltAlternately(cards);
        albumList.setFitToWidth(true);
        empty.setTextAlignment(TextAlignment.CENTER);
        empty.getStyleClass().add("empty-text");
        Region emptyLogo = new Region();
        emptyLogo.getStyleClass().add("empty-logo");
        empty.setGraphic(emptyLogo);
        refresh();
    }

    /** Kopfzeile mit Logo und App-Name „Flashback Files“ (#144), darunter wie bisher „Meine Alben“. */
    private HBox toolbar() {
        ImageView logo = new ImageView(new Image(FlashbackStyle.LOGO, 48, 48, true, true));
        logo.getStyleClass().add("app-logo");
        Label appName = new Label("Flashback Files");
        appName.getStyleClass().add("app-name");
        Label title = new Label("Meine Alben");
        title.getStyleClass().add("header-title");
        VBox titles = new VBox(appName, title);
        titles.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titles, Priority.ALWAYS);
        count.getStyleClass().add("muted");
        Button create = new Button("+ Neues Album");
        create.getStyleClass().add("primary-button");
        create.setOnAction(event -> onCreate());
        HBox toolbar = new HBox(12, logo, titles, count, create);
        toolbar.getStyleClass().add("header");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(14, 18, 14, 18));
        return toolbar;
    }

    /** Lädt die Alben über den Use Case und zeigt sie an (AK-06.1); kommt ein Fehler, dessen Meldung. */
    private void refresh() {
        Result<List<Album>> result = showAlbum.listAlbums();
        List<Album> albums = result instanceof Result.Ok<List<Album>> ok ? ok.value() : List.of();
        count.setText(albums.size() == 1 ? "1 Album" : albums.size() + " Alben");
        cards.getChildren().setAll(albums.stream().map(this::card).toList());
        setCenter(albums.isEmpty() && result.isOk() ? empty : albumList);
        if (!result.isOk()) {
            showMessage(result);
        }
    }

    private VBox card(Album album) {
        Label name = new Label(album.name().value());
        name.getStyleClass().add("card-name");
        Label photos = new Label(photoCountText(album.photoCount()));
        photos.getStyleClass().add("muted");
        Button open = new Button("Öffnen");
        open.getStyleClass().add("open-button");
        open.setOnAction(event -> onOpen(album));
        Button rename = new Button("Umbenennen");
        rename.setOnAction(event -> onRename(album));
        Button delete = new Button("Löschen");
        delete.getStyleClass().add("danger-link");
        delete.setOnAction(event -> onDelete(album));
        Region watermark = new Region();
        watermark.getStyleClass().add("card-watermark");
        StackPane cover = new StackPane(watermark);
        cover.getStyleClass().add("card-cover");
        VBox card = new VBox(6, cover, name, photos, new HBox(6, open, rename, delete));
        card.setPrefWidth(250);
        card.getStyleClass().add("polaroid");
        return card;
    }

    /** Erster Zeitstempel nach A-14 beim Klick; danach öffnet der Use Case das Album (FA-07). */
    private void onOpen(Album album) {
        long clickedNanos = System.nanoTime();
        AlbumView.TIMING.log(System.Logger.Level.INFO, "A-14 start album=" + album.id() + " at=" + Instant.now());
        Result<Album> result = showAlbum.openAlbum(album.id());
        showMessage(result);
        if (result instanceof Result.Ok<Album> ok) {
            Scene scene = getScene();
            scene.setRoot(albumView.create(ok.value(), clickedNanos, () -> {
                scene.setRoot(this);
                refresh();
            }));
        }
    }

    private void onCreate() {
        showDialog(new AlbumNameDialog("Neues Album", "Album anlegen", "", createAlbum::execute));
    }

    private void onRename(Album album) {
        showDialog(new AlbumNameDialog("Album umbenennen", "Umbenennen", album.name().value(),
                newName -> renameAlbum.execute(album.id(), newName)));
    }

    private void showDialog(AlbumNameDialog dialog) {
        dialog.initOwner(getScene().getWindow());
        dialog.showAndWait().ifPresent(this::showResult);
    }

    /**
     * Rückfrage wie im Prototyp, der Fokus liegt auf „Abbrechen“. Nur „Album löschen“ ruft den Use Case auf;
     * Abbrechen, Esc und Schließen des Fensters nicht (AK-09.2). Bei warning ist das Album trotzdem gelöscht (AK-09.3).
     */
    private void onDelete(Album album) {
        ButtonType cancel = new ButtonType("Abbrechen", ButtonData.CANCEL_CLOSE);
        ButtonType confirm = new ButtonType("Album löschen", ButtonData.OK_DONE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Das Album „" + album.name().value() + "“ mit " + photoCountText(album.photoCount())
                        + " wird gelöscht. Fotos, die nur in diesem Album liegen, werden mitgelöscht; "
                        + "Fotos in anderen Alben bleiben erhalten.\n\n"
                        + "Deine Originaldateien auf dem Rechner bleiben erhalten. "
                        + "Das Löschen kann nicht rückgängig gemacht werden.",
                cancel, confirm);
        alert.initOwner(getScene().getWindow());
        FlashbackStyle.style(alert);
        alert.setTitle("Album löschen?");
        alert.setHeaderText("Album löschen?");
        Button cancelButton = (Button) alert.getDialogPane().lookupButton(cancel);
        Button confirmButton = (Button) alert.getDialogPane().lookupButton(confirm);
        cancelButton.setDefaultButton(true);
        confirmButton.setDefaultButton(false);
        confirmButton.getStyleClass().add("confirm-danger");
        Platform.runLater(cancelButton::requestFocus);
        if (alert.showAndWait().orElse(cancel) == confirm) {
            showResult(deleteAlbum.execute(album.id()));
        }
    }

    /** Zeigt das Ergebnis einer Aktion und lädt danach die Übersicht neu, damit sie den gespeicherten Stand zeigt. */
    private void showResult(Result<?> result) {
        showMessage(result);
        refresh();
    }

    /** Drei Zweige nach ADR-003; der Text kommt nur aus dem Result. */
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

    private static String photoCountText(int photoCount) {
        return photoCount == 1 ? "1 Foto" : photoCount + " Fotos";
    }
}
