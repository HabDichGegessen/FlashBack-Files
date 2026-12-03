package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.infrastructure.FileAlbumRepository;
import de.dhbw.photoalbum.infrastructure.FilePhotoStorage;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;

/** JavaFX-Einstieg (ADR-004, Teamentscheidung #12). Zeigt beim Start die Albenübersicht. */
public class PhotoAlbumApp extends Application {

    @Override
    public void start(Stage stage) {
        // Vorläufig: ui importiert hier infrastructure und widerspricht damit ARCHITECTURE.md Abschnitt 1.
        // Die Verdrahtung wird mit #55 nach Main (Composition Root, ADR-001) verschoben.
        // Testordner photo-album-data/ im Arbeitsverzeichnis (steht in .gitignore), nicht der Ablageort nach A-12.
        Path dataDirectory = Path.of("photo-album-data");
        AlbumRepository albums = new FileAlbumRepository(dataDirectory);
        PhotoStorage storage = new FilePhotoStorage(dataDirectory);
        AlbumOverview overview = new AlbumOverview(
                new ShowAlbumUseCase(albums, storage),
                new CreateAlbumUseCase(albums),
                new RenameAlbumUseCase(albums),
                new DeleteAlbumUseCase(albums, storage));

        stage.setTitle("Photo Album");
        stage.setScene(new Scene(overview, 900, 600));
        stage.show();
    }
}
