package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.Photo;

import java.nio.file.Path;

/**
 * Port für die Bildkopien der App (ADR-001, ADR-002). Jede Kopie gehört zu genau einem Foto in genau einem
 * Album und wird über dessen {@code PhotoId} abgelegt (A-07). Das Original der Nutzerin wird nur gelesen (A-02).
 *
 * @throws StorageException bei technischen Fehlern (alle Methoden)
 */
public interface PhotoStorage {

    /** Legt eine Kopie von {@code file} als Bildkopie des Fotos ab. */
    void storeCopy(Photo photo, Path file);

    /** Liest die Bildkopie, z. B. für die Anzeige in der Albumansicht. */
    byte[] readCopy(Photo photo);

    /** Löscht die Bildkopie; tut nichts, wenn sie nicht existiert. */
    void deleteCopy(Photo photo);
}
