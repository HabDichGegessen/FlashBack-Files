package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * UC-02 Album anzeigen. {@link #listAlbums()} liefert die Albenübersicht (FA-06, AK-06.1), {@link #openAlbum}
 * öffnet ein Album und {@link #readPhoto} liest die Bildkopie eines Fotos (FA-07). Die Bilder werden einzeln
 * gelesen: So kann die Oberfläche anzeigen, was schon da ist, und an der Stelle eines nicht lesbaren Fotos einen
 * Hinweis zeigen, während die übrigen normal erscheinen (A-08, AK-07.2).
 *
 * <p>ADR-005: Das Album hält nur Verweise; Titel, Beschreibung und Tags liefert {@link #photosOf} aus dem
 * {@link PhotoRepository}.
 */
public final class ShowAlbumUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;
    private final PhotoStorage storage;

    public ShowAlbumUseCase(AlbumRepository albums, PhotoRepository photos, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    /** Alle gespeicherten Alben nach Namen sortiert: deutsche Sortierung, Groß- und Kleinschreibung egal (A-16). */
    public Result<List<Album>> listAlbums() {
        Collator byName = Collator.getInstance(Locale.GERMAN);
        byName.setStrength(Collator.SECONDARY);
        try {
            return Result.ok(albums.findAll().stream()
                    .sorted(Comparator.comparing(album -> album.name().value(), byName))
                    .toList());
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
    }

    /** Öffnet ein Album mit seinen Fotos, ohne die Bilddaten zu lesen (FA-07, AK-07.1). */
    public Result<Album> openAlbum(AlbumId albumId) {
        Objects.requireNonNull(albumId, "albumId");
        return AlbumAccess.withAlbum(albums, albumId, Result::ok);
    }

    /**
     * Die Fotos des Albums in der Reihenfolge des Albums, ohne Bilddaten (FA-07). Fehlen die Fotodaten eines
     * Verweises, fehlt dieses Foto in der Liste; die übrigen erscheinen (A-08).
     */
    public Result<List<Photo>> photosOf(AlbumId albumId) {
        Objects.requireNonNull(albumId, "albumId");
        return AlbumAccess.withAlbum(albums, albumId, album -> {
            List<Photo> found = new ArrayList<>();
            try {
                for (PhotoRef ref : album.photos()) {
                    photos.findById(ref.id()).ifPresent(found::add);
                }
            } catch (StorageException e) {
                return Result.error(Reason.LOAD_FAILED);
            }
            return Result.ok(List.copyOf(found));
        });
    }

    /** A-21: einmalige Tags dieses Albums in erster Auftretensreihenfolge, ohne Unterschied bei Großschreibung. */
    public Result<List<PhotoTag>> tagsOf(AlbumId albumId) {
        Objects.requireNonNull(albumId, "albumId");
        Result<List<Photo>> result = photosOf(albumId);
        return switch (result) {
            case Result.Ok<List<Photo>> ok -> Result.ok(ok.value().stream()
                    .flatMap(photo -> photo.tags().stream())
                    .distinct()
                    .toList());
            case Result.Warning<List<Photo>> warning -> Result.warning(warning.reason());
            case Result.Error<List<Photo>> error -> Result.error(error.reason());
        };
    }

    /** UC-11: Fotos dieses Albums mit dem Tag; {@link PhotoTag#equals(Object)} ignoriert Groß-/Kleinschreibung. */
    public Result<List<Photo>> photosWithTag(AlbumId albumId, PhotoTag tag) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(tag, "tag");
        Result<List<Photo>> result = photosOf(albumId);
        if (result instanceof Result.Ok<List<Photo>> ok) {
            return Result.ok(ok.value().stream().filter(photo -> photo.tags().contains(tag)).toList());
        }
        return result;
    }

    /** Liest die Bildkopie eines Fotos; ist sie nicht lesbar, kommt {@link Reason#PHOTO_UNREADABLE} (A-08). */
    public Result<byte[]> readPhoto(AlbumId albumId, PhotoId photoId) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        return AlbumAccess.withAlbum(albums, albumId, album -> readCopy(album, photoId));
    }

    private Result<byte[]> readCopy(Album album, PhotoId photoId) {
        if (!album.contains(photoId)) {
            return Result.error(Reason.PHOTO_NOT_FOUND);
        }
        try {
            Optional<Photo> photo = photos.findById(photoId);
            if (photo.isEmpty()) {
                return Result.error(Reason.PHOTO_UNREADABLE);
            }
            return Result.ok(storage.readCopy(photo.get()));
        } catch (StorageException e) {
            return Result.error(Reason.PHOTO_UNREADABLE);
        }
    }
}
