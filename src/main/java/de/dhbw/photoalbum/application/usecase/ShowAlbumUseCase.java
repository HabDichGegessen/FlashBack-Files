package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.text.Collator;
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
 */
public final class ShowAlbumUseCase {

    private final AlbumRepository albums;
    private final PhotoStorage storage;

    public ShowAlbumUseCase(AlbumRepository albums, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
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
        try {
            return albums.findById(albumId)
                    .<Result<Album>>map(Result::ok)
                    .orElseGet(() -> Result.error(Reason.ALBUM_NOT_FOUND));
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
    }

    /** Liest die Bildkopie eines Fotos; ist sie nicht lesbar, kommt {@link Reason#PHOTO_UNREADABLE} (A-08). */
    public Result<byte[]> readPhoto(AlbumId albumId, PhotoId photoId) {
        Objects.requireNonNull(albumId, "albumId");
        Objects.requireNonNull(photoId, "photoId");
        Optional<Album> album;
        try {
            album = albums.findById(albumId);
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
        if (album.isEmpty()) {
            return Result.error(Reason.ALBUM_NOT_FOUND);
        }
        Optional<Photo> photo = album.get().photos().stream().filter(p -> p.id().equals(photoId)).findFirst();
        if (photo.isEmpty()) {
            return Result.error(Reason.PHOTO_NOT_FOUND);
        }
        try {
            return Result.ok(storage.readCopy(photo.get()));
        } catch (StorageException e) {
            return Result.error(Reason.PHOTO_UNREADABLE);
        }
    }
}
