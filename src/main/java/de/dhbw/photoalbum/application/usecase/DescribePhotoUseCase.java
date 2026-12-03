package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.Objects;
import java.util.Optional;

/**
 * UC-07 Foto beschreiben (FA-05). Koordiniert nur: Die Längen (AE-02, AE-04) und dass beides leer sein darf (AE-05)
 * prüft {@code Photo.describe} über {@link Album#describePhoto}. Erst prüfen, dann speichern; bei einem Fehler
 * bleiben Titel und Beschreibung unverändert (UC-07 4a/4b, NFA-02, ADR-003). Bricht die Nutzer:in ab, wird der
 * Use Case nicht aufgerufen (UC-07 3a).
 */
public final class DescribePhotoUseCase {

    private final AlbumRepository albums;

    public DescribePhotoUseCase(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId, String title, String description) {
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

        try {
            album.describePhoto(photoId, title, description);
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }

        try {
            albums.save(album);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        return Result.ok(null);
    }
}
