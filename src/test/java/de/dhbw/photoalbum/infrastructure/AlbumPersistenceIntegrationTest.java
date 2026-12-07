package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Integrationstests mit echten Datei-Adaptern in einem isolierten temporären Datenordner. */
class AlbumPersistenceIntegrationTest {

    @TempDir
    Path dir;

    private Path dataDirectory() {
        return dir.resolve("data");
    }

    private Path fixture(String name) throws URISyntaxException {
        return Path.of(getClass().getResource("/images/" + name).toURI());
    }

    private Photo photo(String title, ImageFormat format) throws IOException, URISyntaxException {
        Path image = fixture(format == ImageFormat.JPEG ? "tiny.jpg" : "tiny.png");
        return Photo.restore(PhotoId.newId(), new FileImageInspector().sha256(image), format,
                Files.size(image), title, "");
    }

    @Test
    @Tag("normal")
    @DisplayName("#69: Albumnamen, Fotos und Beschreibungen überleben einen Neustart")
    void albumAndCopiesSurviveRestart() throws IOException, URISyntaxException {
        FileAlbumRepository repository = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Result<AlbumId> createResult = new CreateAlbumUseCase(repository).execute("Urlaub");
        assertTrue(createResult.isOk());
        Album album = repository.findAll().get(0);
        AddPhotoUseCase addPhoto = new AddPhotoUseCase(repository, new FileImageInspector(), storage);
        assertTrue(addPhoto.execute(album.id(), fixture("tiny.jpg")).isOk());
        assertTrue(addPhoto.execute(album.id(), fixture("tiny.png")).isOk());

        Album withPhotos = repository.findById(album.id()).orElseThrow();
        DescribePhotoUseCase describePhoto = new DescribePhotoUseCase(repository, new AlbumPhotoRepository(repository));
        assertTrue(describePhoto.execute(album.id(), withPhotos.photos().get(0).id(), "Strand", "").isOk());
        assertTrue(describePhoto.execute(
                album.id(), withPhotos.photos().get(1).id(), "Sonnenuntergang", "").isOk());

        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        Album restored = repositoryAfterRestart.findById(album.id()).orElseThrow();

        assertEquals(album.id(), restored.id());
        assertEquals("Urlaub", restored.name().value());
        assertEquals(List.of("Strand", "Sonnenuntergang"),
                restored.photos().stream().map(Photo::title).toList());
        assertEquals(2, restored.photoCount());
        restored.photos().forEach(storedPhoto ->
                assertDoesNotThrow(() -> storageAfterRestart.readCopy(storedPhoto)));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-03.2: gleiches Bild wird nach einem Neustart weiterhin als Duplikat erkannt")
    void duplicateIsDetectedAfterRestart() throws IOException, URISyntaxException {
        Path firstFile = fixture("tiny.jpg");
        Path sameContent = Files.copy(firstFile, dir.resolve("renamed-copy.jpg"));
        FileAlbumRepository repository = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Album album = new Album(AlbumId.newId(), new AlbumName("Urlaub"));
        repository.save(album);
        AddPhotoUseCase addBeforeRestart =
                new AddPhotoUseCase(repository, new FileImageInspector(), storage);
        assertTrue(addBeforeRestart.execute(album.id(), firstFile).isOk());

        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        AddPhotoUseCase addAfterRestart =
                new AddPhotoUseCase(repositoryAfterRestart, new FileImageInspector(), storageAfterRestart);

        Result<?> result = addAfterRestart.execute(album.id(), sameContent);

        assertEquals(Reason.DUPLICATE_PHOTO,
                assertInstanceOf(Result.Error.class, result).reason());
        Album restored = repositoryAfterRestart.findById(album.id()).orElseThrow();
        assertEquals(1, restored.photoCount());
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(restored.photos().get(0)));
    }

    @Test
    @Tag("normal")
    @DisplayName("AK-09.1 / NFA-04: Album A wird gelöscht, Album B und dessen Kopien bleiben")
    void deletingAlbumRemovesOnlyItsCopies() throws IOException, URISyntaxException {
        FileAlbumRepository repository = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Photo a1 = photo("A1", ImageFormat.JPEG);
        Photo a2 = photo("A2", ImageFormat.PNG);
        Photo b1 = photo("B1", ImageFormat.JPEG);
        Photo b2 = photo("B2", ImageFormat.PNG);
        Album albumA = Album.restore(AlbumId.newId(), new AlbumName("Album A"), List.of(a1, a2));
        Album albumB = Album.restore(AlbumId.newId(), new AlbumName("Album B"), List.of(b1, b2));
        repository.save(albumA);
        repository.save(albumB);
        storage.storeCopy(a1, fixture("tiny.jpg"));
        storage.storeCopy(a2, fixture("tiny.png"));
        storage.storeCopy(b1, fixture("tiny.jpg"));
        storage.storeCopy(b2, fixture("tiny.png"));

        Result<?> result = new DeleteAlbumUseCase(repository, storage).execute(albumA.id());

        assertTrue(result.isOk());
        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        assertTrue(repositoryAfterRestart.findById(albumA.id()).isEmpty());
        Album remaining = repositoryAfterRestart.findById(albumB.id()).orElseThrow();
        assertEquals(2, remaining.photoCount());
        assertEquals(List.of("B1", "B2"), remaining.photos().stream().map(Photo::title).toList());
        assertThrows(StorageException.class, () -> storageAfterRestart.readCopy(a1));
        assertThrows(StorageException.class, () -> storageAfterRestart.readCopy(a2));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b1));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b2));
    }

    @Test
    @Tag("fehler")
    @DisplayName("#172 / NFA-04: Albumdatei von B ist defekt – der Abgleich beim Start löscht keine Kopie")
    void cleanUpKeepsCopiesWhenAnAlbumFileIsBroken() throws IOException, URISyntaxException {
        FileAlbumRepository repository = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Photo a1 = photo("A1", ImageFormat.JPEG);
        Photo b1 = photo("B1", ImageFormat.PNG);
        Album albumA = Album.restore(AlbumId.newId(), new AlbumName("Album A"), List.of(a1));
        Album albumB = Album.restore(AlbumId.newId(), new AlbumName("Album B"), List.of(b1));
        repository.save(albumA);
        repository.save(albumB);
        storage.storeCopy(a1, fixture("tiny.jpg"));
        storage.storeCopy(b1, fixture("tiny.png"));
        Files.writeString(dataDirectory().resolve("albums").resolve(albumB.id() + ".json"), "{ kaputt");

        Result<Void> result = new CleanUpCopiesUseCase(new FileAlbumRepository(dataDirectory()),
                new FilePhotoStorage(dataDirectory())).execute();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(a1));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b1));
    }
}
