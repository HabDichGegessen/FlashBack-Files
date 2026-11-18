package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;

import java.nio.file.Path;

/**
 * Port: liefert Fakten über eine Datei der Nutzerin (ADR-001, ARCHITECTURE Abschnitt 2). Der Inspector
 * entscheidet nicht, ob die Datei erlaubt ist; das machen Use Case und {@code Photo} (A-13).
 * Die Originaldatei wird nur gelesen, nie verändert (A-02).
 */
public interface ImageInspector {

    /** Prüfung 1 nach A-13 (FA-02). */
    boolean isReadable(Path file);

    /** Format anhand der Dateisignatur, nicht der Endung (AK-02.4). */
    ImageFormat format(Path file);

    long sizeInBytes(Path file);

    /** SHA-256 über den Dateiinhalt; gleicher Inhalt ergibt denselben Hash, egal wie die Datei heißt (A-05). */
    ContentHash sha256(Path file);
}
