package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.util.Objects;

/**
 * UC-10 Fotos taggen, Teil „Tag entfernen“ (FA-14, CR-1.3). Hat das Foto den Tag nicht, ändert sich nichts
 * (A-22 b). Scheitert das Speichern, bleibt der alte Stand (NFA-02).
 *
 * <p>Tags gehören zum Foto und gelten in jedem Album, in dem es liegt (ADR-005); die {@code albumId} bleibt (P-03).
 */
public final class RemoveTagUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;

    public RemoveTagUseCase(AlbumRepository albums, PhotoRepository photos) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId, String tag) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return PhotoAccess.change(albums, photos, albumId, photoId, photo -> photo.removeTag(new PhotoTag(tag)));
    }
}
