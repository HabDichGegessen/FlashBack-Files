package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Gemeinsame Abläufe für Fotos als eigene Objekte (ADR-005), analog zu {@link AlbumAccess}: ein Foto eines Albums
 * ändern und Fotos ohne Album löschen (A-17). Enthält keine Geschäftsregel; nur im Paket sichtbar.
 */
final class PhotoAccess {

    private PhotoAccess() {
    }

    /**
     * Ändert ein Foto des Albums und speichert es (UC-07, UC-10). Die {@code albumId} bleibt, damit nur Fotos des
     * geöffneten Albums geändert werden (P-03). Erst prüfen, dann speichern; bei einem Fehler bleibt das Foto
     * unverändert (NFA-02).
     */
    static Result<Void> change(AlbumRepository albums, PhotoRepository photos, AlbumId albumId, PhotoId photoId,
                               Consumer<Photo> change) {
        return AlbumAccess.withAlbum(albums, albumId, album -> {
            if (!album.contains(photoId)) {
                return Result.error(Reason.PHOTO_NOT_FOUND);
            }
            Optional<Photo> found;
            try {
                found = photos.findById(photoId);
            } catch (StorageException e) {
                return Result.error(Reason.LOAD_FAILED);
            }
            if (found.isEmpty()) {
                return Result.error(Reason.PHOTO_NOT_FOUND);
            }
            try {
                change.accept(found.get());
            } catch (DomainException e) {
                return Result.error(ErrorTranslator.toReason(e));
            }
            try {
                photos.save(found.get());
            } catch (StorageException e) {
                return Result.error(Reason.SAVE_FAILED);
            }
            return Result.ok(null);
        });
    }

    /**
     * A-17: Löscht Fotodaten und Bildkopie jedes Fotos aus {@code candidates}, das in keinem Album mehr liegt.
     * Lassen sich die Alben nicht sicher lesen, wird nichts gelöscht. {@code false}, wenn etwas übrig bleibt; das
     * entfernt {@link CleanUpCopiesUseCase} beim nächsten Start (NFA-04).
     */
    static boolean deleteOrphans(AlbumRepository albums, PhotoRepository photos, PhotoStorage storage,
                                 Collection<PhotoId> candidates) {
        Set<PhotoId> stillUsed;
        try {
            if (albums.hasUnreadableAlbums()) {
                return false;
            }
            stillUsed = albums.findAll().stream()
                    .flatMap(album -> album.photos().stream())
                    .map(PhotoRef::id)
                    .collect(Collectors.toSet());
        } catch (StorageException e) {
            return false;
        }
        boolean allDeleted = true;
        for (PhotoId photoId : candidates) {
            if (!stillUsed.contains(photoId)) {
                allDeleted &= delete(photos, storage, photoId);
            }
        }
        return allDeleted;
    }

    private static boolean delete(PhotoRepository photos, PhotoStorage storage, PhotoId photoId) {
        try {
            Optional<Photo> photo = photos.findById(photoId);
            photos.delete(photoId);
            if (photo.isEmpty()) {
                return false;
            }
            storage.deleteCopy(photo.get());
            return true;
        } catch (StorageException e) {
            return false;
        }
    }
}
