package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;

import java.util.List;
import java.util.Objects;

/**
 * UC-04 Album löschen (FA-09, NFA-04). Ablauf nach ARCHITECTURE.md 6.2 und Sequenzdiagramm „Album löschen“:
 * Fotos holen → Album löschen → Kopien löschen. So ist das Album auch dann gelöscht, wenn danach eine Kopie nicht
 * gelöscht werden kann (AK-09.3); diese Kopie entfernt {@link CleanUpCopiesUseCase} beim nächsten Start (AK-09.4).
 * Die Rückfrage stellt die Oberfläche; bei Abbruch wird der Use Case nicht aufgerufen (AK-09.2).
 *
 * <p>A-17, ADR-005: Gelöscht werden Fotodaten und Bildkopie nur der Fotos, die danach in keinem Album mehr liegen.
 */
public final class DeleteAlbumUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;
    private final PhotoStorage storage;

    public DeleteAlbumUseCase(AlbumRepository albums, PhotoRepository photos, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<Void> execute(AlbumId albumId) {
        Objects.requireNonNull(albumId, "albumId");
        return AlbumAccess.withAlbum(albums, albumId,
                album -> delete(albumId, album.photos().stream().map(PhotoRef::id).toList()));
    }

    private Result<Void> delete(AlbumId albumId, List<PhotoId> photoIds) {
        try {
            albums.delete(albumId);
        } catch (StorageException e) {
            // Noch keine Kopie angefasst: Album und Fotos sind unverändert (NFA-02).
            return Result.error(Reason.DELETE_FAILED);
        }

        // Mit den übrigen Fotos weitermachen; Reste entfernt der Abgleich beim nächsten Start (AK-09.3).
        return PhotoAccess.deleteOrphans(albums, photos, storage, photoIds)
                ? Result.ok(null)
                : Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
    }
}
