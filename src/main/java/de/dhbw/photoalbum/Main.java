package de.dhbw.photoalbum;

import de.dhbw.photoalbum.ui.PhotoAlbumApp;
import javafx.application.Application;

/**
 * Composition Root: die einzige Stelle, die konkrete Adapter erzeugt und Use Cases verdrahtet
 * (ARCHITECTURE.md Abschnitt 5). Stand block-3: Gerüst. Die Verdrahtung von FileAlbumRepository,
 * FilePhotoStorage und Sha256ImageInspector mit den Use Cases folgt in Block 4.
 *
 * <p>Eigene main-Klasse statt direkt PhotoAlbumApp, damit der Start vom Klassenpfad ohne
 * Modulpfad-Konfiguration funktioniert.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Application.launch(PhotoAlbumApp.class, args);
    }
}
