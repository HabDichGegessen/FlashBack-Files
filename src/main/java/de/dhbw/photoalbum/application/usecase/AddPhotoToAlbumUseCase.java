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
 * UC-08 Foto in weiteres Album aufnehmen (FA-11). Fügt nur einen Verweis hinzu; Foto und Bildkopie bleiben gemeinsam
 * gespeichert (CR-1.1). Die Albumregeln und Speicherfehler werden wie in den übrigen Use Cases übersetzt.
 */
public final class AddPhotoToAlbumUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;

    public AddPhotoToAlbumUseCase(AlbumRepository albums, PhotoRepository photos) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
    }

    public Result<PhotoId> execute(AlbumId sourceAlbumId, AlbumId targetAlbumId, PhotoId photoId) {
        Objects.requireNonNull(sourceAlbumId, "sourceAlbumId");
        Objects.requireNonNull(targetAlbumId, "targetAlbumId");
        Objects.requireNonNull(photoId, "photoId");
        return AlbumAccess.withAlbum(albums, sourceAlbumId, source -> {
            if (!source.contains(photoId)) {
                return Result.error(Reason.PHOTO_NOT_FOUND);
            }
            return AlbumAccess.withAlbum(albums, targetAlbumId, target -> add(target, photoId));
        });
    }

    private Result<PhotoId> add(Album target, PhotoId photoId) {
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
            target.addPhoto(found.get());
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }
        return AlbumAccess.save(albums, target, photoId);
    }
}
