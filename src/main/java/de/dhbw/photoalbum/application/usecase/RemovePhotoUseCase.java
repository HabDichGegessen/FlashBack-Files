package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.Objects;
import java.util.Optional;

/**
 * UC-06 Foto entfernen (FA-10, NFA-04). Ablauf wie beim Löschen eines Albums (ARCHITECTURE.md 6.2): erst das Album
 * ohne das Foto speichern, dann die Kopie löschen. So ist das Foto auch dann entfernt, wenn sich die Kopie nicht
 * löschen lässt (AK-10.3); diese Kopie entfernt {@link CleanUpCopiesUseCase} beim nächsten Start (AK-10.4).
 * Ob das Foto zum Album gehört, prüft die Domäne ({@link Album#removePhoto}). Die Rückfrage stellt die Oberfläche;
 * bei Abbruch wird der Use Case nicht aufgerufen (AK-10.2).
 */
public final class RemovePhotoUseCase {

    private final AlbumRepository albums;
    private final PhotoStorage storage;

    public RemovePhotoUseCase(AlbumRepository albums, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        Optional<Album> found;
        try {
            found = albums.findById(albumId);
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
        if (found.isEmpty()) {
            return Result.error(Reason.ALBUM_NOT_FOUND);
        }
        Album album = found.get();

        Photo removed;
        try {
            removed = album.removePhoto(photoId);
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }

        try {
            albums.save(album);
        } catch (StorageException e) {
            // Kopie noch nicht angefasst: Album und Foto sind unverändert (NFA-02).
            return Result.error(Reason.SAVE_FAILED);
        }

        try {
            storage.deleteCopy(removed);
        } catch (StorageException e) {
            // Foto ist entfernt, die Kopie bleibt bis zum nächsten Start (AK-10.3).
            return Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
        }
        return Result.ok(null);
    }
}
