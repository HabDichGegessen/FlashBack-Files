package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Test-Adapter für {@link PhotoRepository} (ADR-001, ADR-005), wie {@link InMemoryAlbumRepository}: speichert und
 * liefert Kopien, damit ein gescheiterter Use Case das gespeicherte Foto nicht direkt verändert.
 */
public final class InMemoryPhotoRepository implements PhotoRepository {

    private final Map<PhotoId, Photo> store = new LinkedHashMap<>();
    private boolean failOnSave;
    private boolean failOnRead;
    private boolean failOnDelete;

    public void failOnSave() {
        this.failOnSave = true;
    }

    public void failOnRead() {
        this.failOnRead = true;
    }

    public void failOnDelete() {
        this.failOnDelete = true;
    }

    @Override
    public void save(Photo photo) {
        if (failOnSave) {
            throw new StorageException("simulated: disk full", null);
        }
        store.put(photo.id(), copy(photo));
    }

    @Override
    public Optional<Photo> findById(PhotoId id) {
        failIfReadFails();
        return Optional.ofNullable(store.get(id)).map(InMemoryPhotoRepository::copy);
    }

    @Override
    public List<Photo> findByHash(ContentHash hash) {
        failIfReadFails();
        return store.values().stream().filter(p -> p.hash().equals(hash)).map(InMemoryPhotoRepository::copy).toList();
    }

    @Override
    public void delete(PhotoId id) {
        failIfDeleteFails();
        store.remove(id);
    }

    @Override
    public void deleteAllExcept(Set<PhotoId> keep) {
        failIfDeleteFails();
        store.keySet().retainAll(keep);
    }

    /** Ist das Foto gespeichert, auch wenn das Lesen gerade einen Fehler simuliert? */
    public boolean contains(PhotoId id) {
        return store.containsKey(id);
    }

    public int size() {
        return store.size();
    }

    private void failIfReadFails() {
        if (failOnRead) {
            throw new StorageException("simulated: read failed", null);
        }
    }

    private void failIfDeleteFails() {
        if (failOnDelete) {
            throw new StorageException("simulated: photo file cannot be deleted", null);
        }
    }

    /** Neues Objekt mit demselben Stand, Tags eingeschlossen. */
    private static Photo copy(Photo p) {
        return Photo.restore(p.id(), p.hash(), p.format(), p.sizeBytes(), p.title(), p.description(),
                p.tags().stream().map(PhotoTag::value).toList());
    }
}
