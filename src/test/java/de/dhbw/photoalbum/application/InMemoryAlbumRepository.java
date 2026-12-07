package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Test-Adapter für {@link AlbumRepository}. Speichert und liefert Kopien, so wie es ein Dateispeicher
 * auch täte. Ohne Kopie würde ein gescheiterter Use Case das "gespeicherte" Objekt direkt verändern und
 * die Tests auf "unveränderten Zustand" wären wertlos.
 */
public final class InMemoryAlbumRepository implements AlbumRepository {

    private final Map<AlbumId, Album> store = new LinkedHashMap<>();
    private boolean failOnSave;
    private boolean failOnFindAll;
    private boolean failOnFindById;
    private boolean failOnDelete;
    private boolean unreadableAlbum;

    public void failOnSave() {
        this.failOnSave = true;
    }

    public void failOnFindAll() {
        this.failOnFindAll = true;
    }

    public void failOnFindById() {
        this.failOnFindById = true;
    }

    public void failOnDelete() {
        this.failOnDelete = true;
    }

    /** Wie eine defekte Albumdatei: {@link #findAll()} übergeht sie, {@link #hasUnreadableAlbums()} meldet sie. */
    public void addUnreadableAlbum() {
        this.unreadableAlbum = true;
    }

    @Override
    public void save(Album album) {
        if (failOnSave) {
            throw new StorageException("simulated: disk full", null);
        }
        store.put(album.id(), copy(album));
    }

    @Override
    public Optional<Album> findById(AlbumId id) {
        if (failOnFindById) {
            throw new StorageException("simulated: read failed", null);
        }
        return Optional.ofNullable(store.get(id)).map(InMemoryAlbumRepository::copy);
    }

    @Override
    public List<Album> findAll() {
        if (failOnFindAll) {
            throw new StorageException("simulated: read failed", null);
        }
        return store.values().stream().map(InMemoryAlbumRepository::copy).toList();
    }

    @Override
    public boolean hasUnreadableAlbums() {
        if (failOnFindAll) {
            throw new StorageException("simulated: read failed", null);
        }
        return unreadableAlbum;
    }

    /** Anzahl gespeicherter Alben, auch wenn {@link #findAll()} gerade einen Fehler simuliert. */
    public int size() {
        return store.size();
    }

    @Override
    public void delete(AlbumId id) {
        if (failOnDelete) {
            throw new StorageException("simulated: album file cannot be deleted", null);
        }
        store.remove(id);
    }

    private static Album copy(Album album) {
        List<Photo> photos = album.photos().stream()
                .map(p -> Photo.restore(p.id(), p.hash(), p.format(), p.sizeBytes(), p.title(), p.description(),
                        p.tags().stream().map(PhotoTag::value).toList()))
                .toList();
        return Album.restore(album.id(), album.name(), photos);
    }
}
