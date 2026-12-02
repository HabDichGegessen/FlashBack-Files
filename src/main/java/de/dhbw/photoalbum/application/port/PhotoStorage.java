package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.nio.file.Path;
import java.util.Set;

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

    /**
     * Abgleich beim Start (ADR-002, NFA-04): löscht jede Bildkopie, die zu keiner der übergebenen {@code PhotoId}s
     * gehört, und übrige Reste in der Ablage. Lässt sich etwas nicht löschen, wird mit dem Rest weitergemacht und
     * am Ende eine {@link StorageException} geworfen.
     */
    void deleteCopiesExcept(Set<PhotoId> keep);
}
