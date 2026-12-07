package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.Objects;
import java.util.Optional;

/**
 * UC-07 Foto beschreiben (FA-05). Koordiniert nur: Die Längen (AE-02, AE-04) und dass beides leer sein darf (AE-05)
 * prüft {@code Photo.describe}. Erst prüfen, dann speichern; bei einem Fehler bleiben Titel und Beschreibung
 * unverändert (UC-07 4a/4b, NFA-02, ADR-003). Bricht die Nutzer:in ab, wird der Use Case nicht aufgerufen (UC-07 3a).
 *
 * <p>#86 b1: Titel und Beschreibung werden über das {@link PhotoRepository} gelesen und gespeichert (ADR-005); die
 * {@code albumId} bleibt, damit nur Fotos des geöffneten Albums geändert werden (P-03).
 */
public final class DescribePhotoUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;

    public DescribePhotoUseCase(AlbumRepository albums, PhotoRepository photos) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId, String title, String description) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return AlbumAccess.withAlbum(albums, albumId, album -> describe(album, photoId, title, description));
    }

    private Result<Void> describe(Album album, PhotoId photoId, String title, String description) {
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
        Photo photo = found.get();
        try {
            photo.describe(title, description);
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }
        try {
            photos.save(photo);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        return Result.ok(null);
    }
}
