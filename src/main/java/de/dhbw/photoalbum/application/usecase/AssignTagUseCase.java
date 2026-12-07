package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.util.Objects;

/**
 * UC-10 Fotos taggen, Teil „Tag zuweisen“ (FA-13, CR-1.3). Koordiniert nur: Länge, Anzahl und Duplikat prüft die
 * Domäne ({@code PhotoTag}, {@code Photo}, A-19, A-22 a). Erst prüfen, dann speichern; bei einem Fehler bleibt das
 * Foto unverändert (NFA-02, ADR-003).
 *
 * <p>Tags gehören zum Foto und gelten in jedem Album, in dem es liegt (ADR-005); die {@code albumId} bleibt (P-03).
 */
public final class AssignTagUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;

    public AssignTagUseCase(AlbumRepository albums, PhotoRepository photos) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId, String tag) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return PhotoAccess.change(albums, photos, albumId, photoId, photo -> photo.assignTag(new PhotoTag(tag)));
    }
}
