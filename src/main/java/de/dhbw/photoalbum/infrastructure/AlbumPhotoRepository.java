package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Übergangs-Adapter für #86 b1 (CHANGE_REQUEST.md 6.5): erfüllt den Port {@link PhotoRepository} über die
 * Albumdateien, solange die Fotos noch eingebettet im Album stehen (Format Version 1). So können die Use Cases schon
 * über den Port arbeiten, ohne dass sich das Verhalten ändert. Wird mit #86 b2 und #87 durch das
 * {@code FilePhotoRepository} (ADR-005) ersetzt.
 *
 * <p>Ein Foto liegt in Format Version 1 in genau einem Album. {@link #save} schreibt den neuen Stand in jedes Album,
 * das das Foto enthält; liegt es in keinem, gibt es eine {@link StorageException}, weil es ohne Album nicht gespeichert
 * werden kann.
 */
public final class AlbumPhotoRepository implements PhotoRepository {

    private final AlbumRepository albums;

    public AlbumPhotoRepository(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    @Override
    public void save(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        List<Album> containing = albums.findAll().stream().filter(a -> a.contains(photo.id())).toList();
        if (containing.isEmpty()) {
            throw new StorageException("photo " + photo.id() + " is in no album", null);
        }
        for (Album album : containing) {
            album.replacePhoto(photo);
            albums.save(album);
        }
    }

    @Override
    public Optional<Photo> findById(PhotoId id) {
        Objects.requireNonNull(id, "id");
        return allPhotos().stream().filter(p -> p.id().equals(id)).findFirst();
    }

    @Override
    public List<Photo> findByHash(ContentHash hash) {
        Objects.requireNonNull(hash, "hash");
        return allPhotos().stream().filter(p -> p.hash().equals(hash)).toList();
    }

    @Override
    public void delete(PhotoId id) {
        Objects.requireNonNull(id, "id");
        for (Album album : albums.findAll()) {
            if (album.contains(id)) {
                album.removePhoto(id);
                albums.save(album);
            }
        }
    }

    @Override
    public void deleteAllExcept(Set<PhotoId> keep) {
        Objects.requireNonNull(keep, "keep");
        for (Album album : albums.findAll()) {
            List<PhotoId> drop = album.photos().stream().map(Photo::id).filter(id -> !keep.contains(id)).toList();
            if (!drop.isEmpty()) {
                drop.forEach(album::removePhoto);
                albums.save(album);
            }
        }
    }

    /** Jedes Foto einmal, auch wenn es (nach einer Migration) in mehreren Alben stünde. */
    private List<Photo> allPhotos() {
        Map<PhotoId, Photo> byId = new LinkedHashMap<>();
        for (Album album : albums.findAll()) {
            album.photos().forEach(p -> byId.putIfAbsent(p.id(), p));
        }
        return List.copyOf(byId.values());
    }
}
