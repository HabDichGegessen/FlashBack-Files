package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Abgleich der Bildkopien beim Start (ADR-002, NFA-04): Kopien, die zu keinem Foto eines Albums gehören, werden
 * entfernt. Ohne Dateisystem (NFA-03, ADR-001).
 */
class CleanUpCopiesUseCaseTest {

    private static final Path ANY_FILE = Path.of("original.jpg");

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photoData;
    private FakePhotoStorage storage;
    private CleanUpCopiesUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        storage = new FakePhotoStorage();
        photoData = new InMemoryPhotoRepository();
        useCase = new CleanUpCopiesUseCase(repository, photoData, storage);
    }

    private Album saveAlbumWith(Photo... photos) {
        Album album = Album.restore(AlbumId.newId(), new AlbumName("Album"),
                Stream.of(photos).map(Photo::ref).toList());
        repository.save(album);
        for (Photo photo : photos) {
            storage.storeCopy(photo, ANY_FILE);
            photoData.save(photo);
        }
        return album;
    }

    private static Reason warningOf(Result<?> result) {
        return assertInstanceOf(Result.Warning.class, result).reason();
    }

    @Test
    @DisplayName("AK-09.4: Kopie eines gelöschten Albums ist nach dem Neustart weg, andere Alben bleiben")
    void removesCopyOfDeletedAlbum() {
        Photo fromDeletedAlbum = TestPhotos.jpeg(1);
        storage.storeCopy(fromDeletedAlbum, ANY_FILE);
        Photo kept = TestPhotos.jpeg(2);
        saveAlbumWith(kept);

        Result<?> result = useCase.execute();

        assertTrue(result.isOk());
        assertEquals(Set.of(kept.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("AK-10.4: Kopie eines entfernten Fotos ist nach dem Neustart weg, die übrigen Fotos bleiben")
    void removesCopyOfRemovedPhoto() {
        Photo stays = TestPhotos.jpeg(3);
        Photo removed = TestPhotos.jpeg(4);
        Album album = saveAlbumWith(stays, removed);
        album.removePhoto(removed.id());
        repository.save(album);

        Result<?> result = useCase.execute();

        assertTrue(result.isOk());
        assertEquals(Set.of(stays.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("ohne übrige Kopien bleibt alles, wie es ist")
    void keepsEverythingWhenNothingIsLeftOver() {
        Photo a = TestPhotos.jpeg(5);
        Photo b = TestPhotos.jpeg(6);
        saveAlbumWith(a, b);

        assertTrue(useCase.execute().isOk());
        assertEquals(Set.of(a.id(), b.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("Alben lassen sich nicht lesen: keine Kopie wird gelöscht, LOAD_FAILED")
    void deletesNothingWhenAlbumsCannotBeRead() {
        Photo copy = TestPhotos.jpeg(7);
        storage.storeCopy(copy, ANY_FILE);
        CleanUpCopiesUseCase withBrokenRepository = new CleanUpCopiesUseCase(new UnreadableRepository(), photoData,
                storage);

        Result<?> result = withBrokenRepository.execute();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
        assertEquals(Set.of(copy.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("#172: eine Albumdatei ist nicht lesbar – keine Kopie wird gelöscht, LOAD_FAILED")
    void deletesNothingWhenAnAlbumFileIsUnreadable() {
        Photo kept = TestPhotos.jpeg(9);
        saveAlbumWith(kept);
        Photo ofUnreadableAlbum = TestPhotos.jpeg(10);
        storage.storeCopy(ofUnreadableAlbum, ANY_FILE);
        repository.addUnreadableAlbum();

        Result<?> result = useCase.execute();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
        assertEquals(Set.of(kept.id(), ofUnreadableAlbum.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("Löschen einer Kopie scheitert: Result.warning (AK-09.3, AK-10.3)")
    void reportsWarningWhenCleanUpFails() {
        storage.storeCopy(TestPhotos.jpeg(8), ANY_FILE);
        storage.failOnCleanUp();

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(useCase.execute()));
    }

    @Test
    @DisplayName("A-17, ADR-005: verwaiste Fotodaten werden entfernt, Fotodaten eines Fotos in zwei Alben bleiben")
    void removesOrphanedPhotoDataAndKeepsSharedPhoto() {
        Photo shared = TestPhotos.jpeg(11);
        saveAlbumWith(shared);
        saveAlbumWith(shared);
        Photo orphan = TestPhotos.jpeg(12);
        photoData.save(orphan);
        storage.storeCopy(orphan, ANY_FILE);

        assertTrue(useCase.execute().isOk());

        assertTrue(photoData.contains(shared.id()));
        assertFalse(photoData.contains(orphan.id()));
        assertEquals(Set.of(shared.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("Löschen verwaister Fotodaten scheitert: Kopien werden trotzdem abgeglichen, Result.warning")
    void reportsWarningWhenPhotoDataCannotBeDeleted() {
        Photo orphan = TestPhotos.jpeg(13);
        photoData.save(orphan);
        storage.storeCopy(orphan, ANY_FILE);
        photoData.failOnDelete();

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(useCase.execute()));
        assertTrue(storage.storedCopies().isEmpty());
    }

    /** Repository, dessen Alben sich nicht lesen lassen. */
    private static final class UnreadableRepository implements AlbumRepository {

        @Override
        public void save(Album album) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Album> findById(AlbumId id) {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public List<Album> findAll() {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public boolean hasUnreadableAlbums() {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public void delete(AlbumId id) {
            throw new UnsupportedOperationException();
        }
    }
}
