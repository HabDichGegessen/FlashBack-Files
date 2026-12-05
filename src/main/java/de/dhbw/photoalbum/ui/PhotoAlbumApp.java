package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.util.Objects;

/**
 * Hauptfenster (ADR-004, Teamentscheidung #12). Zeigt beim Start die Albenübersicht, von dort die Albumansicht.
 * Die Use Cases kommen über den Konstruktor aus {@code Main} (Composition Root, ADR-001); die Oberfläche kennt
 * keine Adapter.
 */
public final class PhotoAlbumApp {

    private final ShowAlbumUseCase showAlbum;
    private final CreateAlbumUseCase createAlbum;
    private final RenameAlbumUseCase renameAlbum;
    private final DeleteAlbumUseCase deleteAlbum;
    private final AddPhotoUseCase addPhoto;
    private final RemovePhotoUseCase removePhoto;
    private final DescribePhotoUseCase describePhoto;

    public PhotoAlbumApp(ShowAlbumUseCase showAlbum, CreateAlbumUseCase createAlbum, RenameAlbumUseCase renameAlbum,
            DeleteAlbumUseCase deleteAlbum, AddPhotoUseCase addPhoto, RemovePhotoUseCase removePhoto,
            DescribePhotoUseCase describePhoto) {
        this.showAlbum = Objects.requireNonNull(showAlbum, "showAlbum");
        this.createAlbum = Objects.requireNonNull(createAlbum, "createAlbum");
        this.renameAlbum = Objects.requireNonNull(renameAlbum, "renameAlbum");
        this.deleteAlbum = Objects.requireNonNull(deleteAlbum, "deleteAlbum");
        this.addPhoto = Objects.requireNonNull(addPhoto, "addPhoto");
        this.removePhoto = Objects.requireNonNull(removePhoto, "removePhoto");
        this.describePhoto = Objects.requireNonNull(describePhoto, "describePhoto");
    }

    /** Baut das Fenster auf und zeigt es; muss auf dem JavaFX-Thread laufen. */
    public void start(Stage stage) {
        AlbumOverview overview = new AlbumOverview(showAlbum, createAlbum, renameAlbum, deleteAlbum,
                (album, clickedNanos, back) -> new AlbumView(album, clickedNanos, back,
                        showAlbum, addPhoto, removePhoto, describePhoto));

        stage.setTitle("Photo Album");
        stage.getIcons().add(new Image(FlashbackStyle.LOGO));
        Scene scene = new Scene(overview, 900, 600);
        scene.getStylesheets().add(FlashbackStyle.STYLESHEET);
        stage.setScene(scene);
        stage.show();
    }
}
