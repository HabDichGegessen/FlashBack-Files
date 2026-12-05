package de.dhbw.photoalbum;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.infrastructure.DataDirectory;
import de.dhbw.photoalbum.infrastructure.FileAlbumRepository;
import de.dhbw.photoalbum.infrastructure.FileImageInspector;
import de.dhbw.photoalbum.infrastructure.FilePhotoStorage;
import de.dhbw.photoalbum.ui.PhotoAlbumApp;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.nio.file.Path;

/**
 * Composition Root (ADR-001): die einzige Stelle, die konkrete Adapter erzeugt und mit den Use Cases und der
 * Oberfläche verdrahtet. Datenordner nach A-12 ({@link DataDirectory}). Vor dem ersten Fenster entfernt
 * {@link CleanUpCopiesUseCase} verwaiste Bildkopien (ADR-002); scheitert das, steht es nur im Log.
 *
 * <p>JavaFX startet über {@link Platform#startup}, damit {@link PhotoAlbumApp} ihre Use Cases über den Konstruktor
 * bekommt. Eigene main-Klasse, damit der Start vom Klassenpfad ohne Modulpfad-Konfiguration funktioniert.
 */
public final class Main {

    private static final System.Logger LOG = System.getLogger(Main.class.getName());

    private Main() {
    }

    public static void main(String[] args) {
        Path dataDirectory = DataDirectory.forCurrentSystem();
        AlbumRepository albums = new FileAlbumRepository(dataDirectory);
        PhotoStorage storage = new FilePhotoStorage(dataDirectory);

        logCleanUp(new CleanUpCopiesUseCase(albums, storage).execute());

        ShowAlbumUseCase showAlbum = new ShowAlbumUseCase(albums, storage);
        PhotoAlbumApp app = new PhotoAlbumApp(
                showAlbum,
                new CreateAlbumUseCase(albums),
                new RenameAlbumUseCase(albums),
                new DeleteAlbumUseCase(albums, storage),
                new AddPhotoUseCase(albums, new FileImageInspector(), storage),
                new RemovePhotoUseCase(albums, storage),
                new DescribePhotoUseCase(albums));

        Platform.startup(() -> app.start(new Stage()));
    }

    private static void logCleanUp(Result<Void> result) {
        switch (result) {
            case Result.Ok<Void> ok -> { }
            case Result.Warning<Void> warning ->
                    LOG.log(System.Logger.Level.WARNING, "clean-up of copies: " + warning.reason());
            case Result.Error<Void> error ->
                    LOG.log(System.Logger.Level.WARNING, "clean-up of copies skipped: " + error.reason());
        }
    }
}
