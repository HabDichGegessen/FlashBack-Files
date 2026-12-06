package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;

import java.util.Optional;
import java.util.function.Function;

/**
 * Lädt und speichert ein Album für die Use Cases und übersetzt dabei Speicherfehler in einen {@link Reason}
 * (ADR-003): Lesen scheitert → {@code LOAD_FAILED}, Album fehlt → {@code ALBUM_NOT_FOUND}, Speichern scheitert →
 * {@code SAVE_FAILED}. Diese Zuordnung steht damit an einer Stelle statt in jedem Use Case (docs/REFACTORING.md).
 * Enthält keine Geschäftsregel; wie {@link ErrorTranslator} nur im Paket sichtbar.
 */
final class AlbumAccess {

    private AlbumAccess() {
    }

    /**
     * Lädt das Album und übergibt es an {@code action}. Nur ein Fehler beim Laden wird hier zu
     * {@code LOAD_FAILED}; das Ergebnis von {@code action} kommt unverändert zurück.
     */
    static <T> Result<T> withAlbum(AlbumRepository albums, AlbumId albumId, Function<Album, Result<T>> action) {
        Optional<Album> found;
        try {
            found = albums.findById(albumId);
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
        if (found.isEmpty()) {
            return Result.error(Reason.ALBUM_NOT_FOUND);
        }
        return action.apply(found.get());
    }

    /** Speichert das Album und gibt dann {@code ok(value)} zurück; scheitert das Speichern, {@code SAVE_FAILED}. */
    static <T> Result<T> save(AlbumRepository albums, Album album, T value) {
        try {
            albums.save(album);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        return Result.ok(value);
    }
}
