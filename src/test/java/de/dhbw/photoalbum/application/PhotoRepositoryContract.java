package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vertrag des Ports {@link PhotoRepository} (ADR-005). Jeder Adapter erbt diese Tests und liefert nur
 * {@link #createRepository()}: {@code InMemoryPhotoRepositoryTest} hier, {@code FilePhotoRepositoryTest} mit #87.
 */
public abstract class PhotoRepositoryContract {

    private PhotoRepository repository;

    /** Ein leeres Repository des zu prüfenden Adapters. */
    protected abstract PhotoRepository createRepository();

    @BeforeEach
    void setUpContract() {
        repository = createRepository();
    }

    protected static Photo photo(int content, String title) {
        return Photo.restore(PhotoId.newId(), hash(content), ImageFormat.JPEG, 1_000, title, "");
    }

    protected static ContentHash hash(int content) {
        return new ContentHash(String.format("%064x", content));
    }

    @Test
    @DisplayName("Vertrag: save und findById; jedes Lesen liefert ein neues Objekt (NFA-02)")
    void readsNewObject() {
        Photo photo = photo(1, "Strand");
        repository.save(photo);

        Photo first = repository.findById(photo.id()).orElseThrow();
        Photo second = repository.findById(photo.id()).orElseThrow();

        assertEquals("Strand", first.title());
        assertNotSame(photo, first);
        assertNotSame(first, second);
    }

    @Test
    @DisplayName("Vertrag: erneutes save mit derselben PhotoId überschreibt den alten Stand")
    void saveOverwrites() {
        Photo photo = photo(2, "Alt");
        repository.save(photo);

        repository.save(Photo.restore(photo.id(), photo.hash(), photo.format(), photo.sizeBytes(), "Neu", ""));

        assertEquals("Neu", repository.findById(photo.id()).orElseThrow().title());
    }

    @Test
    @DisplayName("Vertrag: findById für eine unbekannte Id ist leer; delete ohne Foto wirft keinen Fehler")
    void unknownIdAndDeleteMissing() {
        assertTrue(repository.findById(PhotoId.newId()).isEmpty());
        assertDoesNotThrow(() -> repository.delete(PhotoId.newId()));
    }

    @Test
    @DisplayName("Vertrag (A-18): findByHash liefert alle Fotos mit diesem Inhalt, sonst eine leere Liste")
    void findsByHash() {
        Photo a = photo(3, "A");
        Photo b = photo(3, "B");
        Photo other = photo(4, "C");
        repository.save(a);
        repository.save(b);
        repository.save(other);

        assertEquals(Set.of(a.id(), b.id()),
                Set.copyOf(repository.findByHash(hash(3)).stream().map(Photo::id).toList()));
        assertTrue(repository.findByHash(hash(5)).isEmpty());
    }

    @Test
    @DisplayName("Vertrag (P-05): deleteAllExcept behält nur die genannten Fotos")
    void deletesAllExcept() {
        Photo keep = photo(6, "");
        Photo drop = photo(7, "");
        repository.save(keep);
        repository.save(drop);

        repository.deleteAllExcept(Set.of(keep.id()));

        assertTrue(repository.findById(keep.id()).isPresent());
        assertTrue(repository.findById(drop.id()).isEmpty());
    }
}
