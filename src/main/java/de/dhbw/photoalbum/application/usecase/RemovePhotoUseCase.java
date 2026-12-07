package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.List;
import java.util.Objects;

/**
 * UC-06 Foto entfernen (FA-10, NFA-04). Ablauf wie beim Löschen eines Albums (ARCHITECTURE.md 6.2): erst das Album
 * ohne das Foto speichern, dann die Kopie löschen. So ist das Foto auch dann entfernt, wenn sich die Kopie nicht
 * löschen lässt (AK-10.3); diese Kopie entfernt {@link CleanUpCopiesUseCase} beim nächsten Start (AK-10.4).
 * Ob das Foto zum Album gehört, prüft die Domäne ({@link Album#removePhoto}). Die Rückfrage stellt die Oberfläche;
 * bei Abbruch wird der Use Case nicht aufgerufen (AK-10.2).
 *
 * <p>A-17, ADR-005: Liegt das Foto danach in keinem Album mehr, werden auch seine Fotodaten gelöscht; liegt es noch in
 * einem anderen Album, bleiben Fotodaten und Bildkopie.
 */
public final class RemovePhotoUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;
    private final PhotoStorage storage;

    public RemovePhotoUseCase(AlbumRepository albums, PhotoRepository photos, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return AlbumAccess.withAlbum(albums, albumId, album -> remove(album, photoId));
    }

    private Result<Void> remove(Album album, PhotoId photoId) {
        try {
            album.removePhoto(photoId);
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }

        Result<Void> saved = AlbumAccess.save(albums, album, null);
        if (!saved.isOk()) {
            // Kopie noch nicht angefasst: Album und Foto sind unverändert (NFA-02).
            return saved;
        }

        // Foto ist entfernt; was sich nicht löschen lässt, bleibt bis zum nächsten Start (AK-10.3).
        return PhotoAccess.deleteOrphans(albums, photos, storage, List.of(photoId))
                ? Result.ok(null)
                : Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
    }
}
