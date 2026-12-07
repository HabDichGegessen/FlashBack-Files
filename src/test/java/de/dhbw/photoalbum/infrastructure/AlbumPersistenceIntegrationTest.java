package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.AddPhotoToAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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

    /** Legt ein Album mit Fotodaten an, so wie es {@code AddPhotoUseCase} täte (ADR-005). */
    private Album saveAlbum(String name, Photo... photos) {
        Album album = Album.restore(AlbumId.newId(), new AlbumName(name), Stream.of(photos).map(Photo::ref).toList());
        new FileAlbumRepository(dataDirectory()).save(album);
        Stream.of(photos).forEach(new FilePhotoRepository(dataDirectory())::save);
        return album;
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
        FilePhotoRepository photos = new FilePhotoRepository(dataDirectory());
        AddPhotoUseCase addPhoto = new AddPhotoUseCase(repository, photos, new FileImageInspector(), storage);
        assertTrue(addPhoto.execute(album.id(), fixture("tiny.jpg")).isOk());
        assertTrue(addPhoto.execute(album.id(), fixture("tiny.png")).isOk());

        Album withPhotos = repository.findById(album.id()).orElseThrow();
        DescribePhotoUseCase describePhoto = new DescribePhotoUseCase(repository, photos);
        assertTrue(describePhoto.execute(album.id(), withPhotos.photos().get(0).id(), "Strand", "").isOk());
        assertTrue(describePhoto.execute(
                album.id(), withPhotos.photos().get(1).id(), "Sonnenuntergang", "").isOk());

        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        FilePhotoRepository photosAfterRestart = new FilePhotoRepository(dataDirectory());
        Album restored = repositoryAfterRestart.findById(album.id()).orElseThrow();
        List<Photo> restoredPhotos = restored.photos().stream()
                .map(ref -> photosAfterRestart.findById(ref.id()).orElseThrow())
                .toList();

        assertEquals(album.id(), restored.id());
        assertEquals("Urlaub", restored.name().value());
        assertEquals(List.of("Strand", "Sonnenuntergang"), restoredPhotos.stream().map(Photo::title).toList());
        assertEquals(2, restored.photoCount());
        restoredPhotos.forEach(storedPhoto ->
                assertDoesNotThrow(() -> storageAfterRestart.readCopy(storedPhoto)));
    }

    @Test
    @Tag("normal")
    @DisplayName("AK-11.1: Foto in weiteres Album aufnehmen – in der Ablage liegt genau eine Bildkopie")
    void photoInSecondAlbumHasExactlyOneCopy() throws IOException, URISyntaxException {
        FileAlbumRepository albums = new FileAlbumRepository(dataDirectory());
        FilePhotoRepository photos = new FilePhotoRepository(dataDirectory());
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Album first = saveAlbum("Album A");
        Album second = saveAlbum("Album B");
        Result<PhotoId> added = new AddPhotoUseCase(albums, photos, new FileImageInspector(), storage)
                .execute(first.id(), fixture("tiny.jpg"));
        assertTrue(added.isOk());
        PhotoId photoId = ((Result.Ok<PhotoId>) added).value();

        assertTrue(new AddPhotoToAlbumUseCase(albums, photos).execute(first.id(), second.id(), photoId).isOk());

        assertTrue(albums.findById(second.id()).orElseThrow().contains(photoId));
        try (Stream<Path> copies = Files.list(dataDirectory().resolve("photos"))) {
            assertEquals(1, copies.count());
        }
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
        AddPhotoUseCase addBeforeRestart = new AddPhotoUseCase(repository, new FilePhotoRepository(dataDirectory()),
                new FileImageInspector(), storage);
        assertTrue(addBeforeRestart.execute(album.id(), firstFile).isOk());

        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        FilePhotoRepository photosAfterRestart = new FilePhotoRepository(dataDirectory());
        AddPhotoUseCase addAfterRestart = new AddPhotoUseCase(repositoryAfterRestart, photosAfterRestart,
                new FileImageInspector(), storageAfterRestart);

        Result<?> result = addAfterRestart.execute(album.id(), sameContent);

        assertEquals(Reason.DUPLICATE_PHOTO,
                assertInstanceOf(Result.Error.class, result).reason());
        Album restored = repositoryAfterRestart.findById(album.id()).orElseThrow();
        assertEquals(1, restored.photoCount());
        Photo stored = photosAfterRestart.findById(restored.photos().get(0).id()).orElseThrow();
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(stored));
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
        Album albumA = saveAlbum("Album A", a1, a2);
        Album albumB = saveAlbum("Album B", b1, b2);
        storage.storeCopy(a1, fixture("tiny.jpg"));
        storage.storeCopy(a2, fixture("tiny.png"));
        storage.storeCopy(b1, fixture("tiny.jpg"));
        storage.storeCopy(b2, fixture("tiny.png"));

        Result<?> result = new DeleteAlbumUseCase(repository, new FilePhotoRepository(dataDirectory()), storage)
                .execute(albumA.id());

        assertTrue(result.isOk());
        FileAlbumRepository repositoryAfterRestart = new FileAlbumRepository(dataDirectory());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        assertTrue(repositoryAfterRestart.findById(albumA.id()).isEmpty());
        Album remaining = repositoryAfterRestart.findById(albumB.id()).orElseThrow();
        assertEquals(2, remaining.photoCount());
        assertEquals(List.of(b1.ref(), b2.ref()), remaining.photos());
        FilePhotoRepository photosAfterRestart = new FilePhotoRepository(dataDirectory());
        assertTrue(photosAfterRestart.findById(a1.id()).isEmpty());
        assertEquals("B1", photosAfterRestart.findById(b1.id()).orElseThrow().title());
        assertEquals("B2", photosAfterRestart.findById(b2.id()).orElseThrow().title());
        assertThrows(StorageException.class, () -> storageAfterRestart.readCopy(a1));
        assertThrows(StorageException.class, () -> storageAfterRestart.readCopy(a2));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b1));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b2));
    }

    @Test
    @Tag("fehler")
    @DisplayName("#172 / NFA-04: Albumdatei von B ist defekt – der Abgleich beim Start löscht keine Kopie")
    void cleanUpKeepsCopiesWhenAnAlbumFileIsBroken() throws IOException, URISyntaxException {
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory());
        Photo a1 = photo("A1", ImageFormat.JPEG);
        Photo b1 = photo("B1", ImageFormat.PNG);
        saveAlbum("Album A", a1);
        Album albumB = saveAlbum("Album B", b1);
        storage.storeCopy(a1, fixture("tiny.jpg"));
        storage.storeCopy(b1, fixture("tiny.png"));
        Files.writeString(dataDirectory().resolve("albums").resolve(albumB.id() + ".json"), "{ kaputt");

        Result<Void> result = new CleanUpCopiesUseCase(new FileAlbumRepository(dataDirectory()),
                new FilePhotoRepository(dataDirectory()), new FilePhotoStorage(dataDirectory())).execute();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
        FilePhotoStorage storageAfterRestart = new FilePhotoStorage(dataDirectory());
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(a1));
        assertDoesNotThrow(() -> storageAfterRestart.readCopy(b1));
    }

    @Test
    @Tag("fehler")
    @DisplayName("#186, R-01: Migration scheitert beim Start – die App überschreibt die Albumdatei Version 1 nicht, "
            + "der nächste Start migriert sie mit allen Titeln")
    void failedMigrationLosesNoTitle() throws IOException, URISyntaxException {
        AlbumId albumId = AlbumId.of("2474739f-1a9c-4e32-8920-f4f99af51581");
        Path v1 = Files.createDirectories(dataDirectory().resolve("albums")).resolve(albumId + ".json");
        Files.copy(Path.of(getClass().getResource("/migration/album-v1.json").toURI()), v1);
        byte[] before = Files.readAllBytes(v1);
        Path blocked = Files.writeString(dataDirectory().resolve("photo-data"), "keine Ordner");
        assertThrows(StorageException.class, () -> new AlbumFormatMigration(dataDirectory()).migrate());

        Result<Void> rename = new RenameAlbumUseCase(new FileAlbumRepository(dataDirectory()))
                .execute(albumId, "Urlaub 2027");

        assertEquals(Reason.ALBUM_NOT_FOUND, assertInstanceOf(Result.Error.class, rename).reason());
        assertArrayEquals(before, Files.readAllBytes(v1));
        Files.delete(blocked);
        assertEquals(new AlbumFormatMigration.Outcome(1, List.of()),
                new AlbumFormatMigration(dataDirectory()).migrate());
        assertEquals("Strand am Abend", new FilePhotoRepository(dataDirectory())
                .findById(PhotoId.of("0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a01")).orElseThrow().title());
    }

    @Test
    @Tag("normal")
    @DisplayName("R-01, NFA-04: alte Albumdatei (Version 1) – nach Migration und Abgleich sind alle Fotos mit Titel "
            + "lesbar, keine Kopie gelöscht")
    void migrationBeforeCleanUpKeepsEverything() throws IOException, URISyntaxException {
        String strand = "0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a01";
        String zelt = "0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a02";
        Path albums = Files.createDirectories(dataDirectory().resolve("albums"));
        Files.copy(Path.of(getClass().getResource("/migration/album-v1.json").toURI()),
                albums.resolve("2474739f-1a9c-4e32-8920-f4f99af51581.json"));
        Path photosDir = Files.createDirectories(dataDirectory().resolve("photos"));
        Files.write(photosDir.resolve(strand + ".jpg"), new byte[] {1});
        Files.write(photosDir.resolve(zelt + ".png"), new byte[] {2});

        assertEquals(new AlbumFormatMigration.Outcome(1, List.of()),
                new AlbumFormatMigration(dataDirectory()).migrate());
        Result<Void> cleanUp = new CleanUpCopiesUseCase(new FileAlbumRepository(dataDirectory()),
                new FilePhotoRepository(dataDirectory()), new FilePhotoStorage(dataDirectory())).execute();

        assertTrue(cleanUp.isOk());
        FilePhotoRepository photos = new FilePhotoRepository(dataDirectory());
        assertEquals("Strand am Abend", photos.findById(PhotoId.of(strand)).orElseThrow().title());
        assertEquals("Zeile 1\nZeile 2", photos.findById(PhotoId.of(zelt)).orElseThrow().description());
        assertTrue(Files.exists(photosDir.resolve(strand + ".jpg")));
        assertTrue(Files.exists(photosDir.resolve(zelt + ".png")));
    }

    @Test
    @Tag("normal")
    @DisplayName("Regression UC-03, UC-07 nach der Migration: Umbenennen und Beschreiben überleben einen Neustart, "
            + "kein Titel geht verloren")
    void renameAndDescribeAfterMigrationSurviveRestart() throws IOException, URISyntaxException {
        AlbumId albumId = AlbumId.of("2474739f-1a9c-4e32-8920-f4f99af51581");
        PhotoId strand = PhotoId.of("0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a01");
        PhotoId zelt = PhotoId.of("0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a02");
        Path albums = Files.createDirectories(dataDirectory().resolve("albums"));
        Files.copy(Path.of(getClass().getResource("/migration/album-v1.json").toURI()),
                albums.resolve(albumId + ".json"));
        new AlbumFormatMigration(dataDirectory()).migrate();
        FileAlbumRepository repository = new FileAlbumRepository(dataDirectory());
        FilePhotoRepository photos = new FilePhotoRepository(dataDirectory());

        assertTrue(new RenameAlbumUseCase(repository).execute(albumId, "Kroatien").isOk());
        assertTrue(new DescribePhotoUseCase(repository, photos).execute(albumId, zelt, "Zelt", "").isOk());

        Album restored = new FileAlbumRepository(dataDirectory()).findById(albumId).orElseThrow();
        FilePhotoRepository photosAfterRestart = new FilePhotoRepository(dataDirectory());
        assertEquals("Kroatien", restored.name().value());
        assertEquals(List.of(strand, zelt), restored.photos().stream().map(PhotoRef::id).toList());
        assertEquals("Strand am Abend", photosAfterRestart.findById(strand).orElseThrow().title());
        assertEquals("Sonnenuntergang in Kroatien 🌅", photosAfterRestart.findById(strand).orElseThrow().description());
        assertEquals("Zelt", photosAfterRestart.findById(zelt).orElseThrow().title());
    }
}
