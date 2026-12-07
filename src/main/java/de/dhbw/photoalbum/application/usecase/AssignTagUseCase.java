package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.util.Objects;

/**
 * UC-10 Fotos taggen, Teil „Tag zuweisen“ (FA-13, CR-1.3). Koordiniert nur: Länge, Anzahl und Duplikat prüft die
 * Domäne ({@code PhotoTag}, {@code Photo}, A-19, A-22 a). Erst prüfen, dann speichern; bei einem Fehler bleibt das
 * Foto unverändert (NFA-02, ADR-003).
 *
 * <p>Läuft bis #86 b wie {@link DescribePhotoUseCase} über das Album und {@link AlbumAccess}; mit dem Port
 * {@code PhotoRepository} (ADR-005) wird nur der Zugriff auf das Foto ausgetauscht.
 */
public final class AssignTagUseCase {

    private final AlbumRepository albums;

    public AssignTagUseCase(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    public Result<Void> execute(AlbumId albumId, PhotoId photoId, String tag) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return AlbumAccess.withAlbum(albums, albumId, album -> change(album, photoId, tag));
    }

    private Result<Void> change(Album album, PhotoId photoId, String tag) {
        try {
            album.assignTag(photoId, new PhotoTag(tag));
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }
        return AlbumAccess.save(albums, album, null);
    }
}
