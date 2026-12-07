package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.Objects;

/**
 * UC-07 Foto beschreiben (FA-05). Koordiniert nur: Die Längen (AE-02, AE-04) und dass beides leer sein darf (AE-05)
 * prüft {@code Photo.describe}. Erst prüfen, dann speichern; bei einem Fehler bleiben Titel und Beschreibung
 * unverändert (UC-07 4a/4b, NFA-02, ADR-003). Bricht die Nutzer:in ab, wird der Use Case nicht aufgerufen (UC-07 3a).
 *
 * <p>Titel und Beschreibung gehören zum Foto und gelten in jedem Album, in dem es liegt (ADR-005, CR-1.1); die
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
        return PhotoAccess.change(albums, photos, albumId, photoId, photo -> photo.describe(title, description));
    }
}
