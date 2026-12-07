package de.dhbw.photoalbum;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.AddPhotoToAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.AssignTagUseCase;
import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.RemoveTagUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.infrastructure.AlbumFormatMigration;
import de.dhbw.photoalbum.infrastructure.DataDirectory;
import de.dhbw.photoalbum.infrastructure.FileAlbumRepository;
import de.dhbw.photoalbum.infrastructure.FileImageInspector;
import de.dhbw.photoalbum.infrastructure.FilePhotoRepository;
import de.dhbw.photoalbum.infrastructure.FilePhotoStorage;
import de.dhbw.photoalbum.ui.PhotoAlbumApp;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.nio.file.Path;

/**
 * Composition Root (ADR-001): die einzige Stelle, die konkrete Adapter erzeugt und mit den Use Cases und der
 * Oberfläche verdrahtet. Datenordner nach A-12 ({@link DataDirectory}). Vor dem ersten Fenster migriert
 * {@link AlbumFormatMigration} alte Albumdateien auf Version 2, danach entfernt {@link CleanUpCopiesUseCase}
 * verwaiste Bildkopien und Fotodaten (ADR-002, ADR-005). Der Abgleich läuft nur nach einer fehlerfreien Migration,
 * sonst hielte er Kopien noch nicht migrierter Fotos für übrig (R-01). Probleme stehen nur im Log.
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
        PhotoRepository photos = new FilePhotoRepository(dataDirectory);

        if (migrate(dataDirectory)) {
            logCleanUp(new CleanUpCopiesUseCase(albums, photos, storage).execute());
        }

        ShowAlbumUseCase showAlbum = new ShowAlbumUseCase(albums, photos, storage);
        PhotoAlbumApp app = new PhotoAlbumApp(
                showAlbum,
                new CreateAlbumUseCase(albums),
                new RenameAlbumUseCase(albums),
                new DeleteAlbumUseCase(albums, photos, storage),
                new AddPhotoUseCase(albums, photos, new FileImageInspector(), storage),
                new RemovePhotoUseCase(albums, photos, storage),
                new DescribePhotoUseCase(albums, photos),
                new AddPhotoToAlbumUseCase(albums, photos),
                new AssignTagUseCase(albums, photos),
                new RemoveTagUseCase(albums, photos));

        Platform.startup(() -> app.start(new Stage()));
    }

    /** {@code true}, wenn alle Albumdateien Version 2 sind und der Abgleich laufen darf (ADR-005, R-01). */
    private static boolean migrate(Path dataDirectory) {
        try {
            AlbumFormatMigration.Outcome outcome = new AlbumFormatMigration(dataDirectory).migrate();
            if (!outcome.untouched().isEmpty()) {
                LOG.log(System.Logger.Level.WARNING, "clean-up skipped, album files not migrated: "
                        + outcome.untouched());
                return false;
            }
            return true;
        } catch (StorageException e) {
            LOG.log(System.Logger.Level.WARNING, "clean-up skipped, migration failed", e);
            return false;
        }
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
