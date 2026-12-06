package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;

import java.util.List;
import java.util.Objects;

/**
 * UC-04 Album löschen (FA-09, NFA-04). Ablauf nach ARCHITECTURE.md 6.2 und Sequenzdiagramm „Album löschen“:
 * Fotos holen → Album löschen → Kopien löschen. So ist das Album auch dann gelöscht, wenn danach eine Kopie nicht
 * gelöscht werden kann (AK-09.3); diese Kopie entfernt {@link CleanUpCopiesUseCase} beim nächsten Start (AK-09.4).
 * Die Rückfrage stellt die Oberfläche; bei Abbruch wird der Use Case nicht aufgerufen (AK-09.2).
 */
public final class DeleteAlbumUseCase {

    private final AlbumRepository albums;
    private final PhotoStorage storage;

    public DeleteAlbumUseCase(AlbumRepository albums, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<Void> execute(AlbumId albumId) {
        Objects.requireNonNull(albumId, "albumId");
        return AlbumAccess.withAlbum(albums, albumId, album -> delete(albumId, album.photos()));
    }

    private Result<Void> delete(AlbumId albumId, List<Photo> photos) {
        try {
            albums.delete(albumId);
        } catch (StorageException e) {
            // Noch keine Kopie angefasst: Album und Fotos sind unverändert (NFA-02).
            return Result.error(Reason.DELETE_FAILED);
        }

        boolean allCopiesDeleted = true;
        for (Photo photo : photos) {
            try {
                storage.deleteCopy(photo);
            } catch (StorageException e) {
                // Mit den übrigen Kopien weitermachen (ARCHITECTURE.md 6.2, AK-09.3).
                allCopiesDeleted = false;
            }
        }
        return allCopiesDeleted ? Result.ok(null) : Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
    }
}
