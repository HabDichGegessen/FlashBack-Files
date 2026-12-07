package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.PhotoRepositoryContract;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Datei-Adapter für {@link PhotoRepository} (ADR-005). Die Grundfälle kommen aus {@link PhotoRepositoryContract};
 * hier zusätzlich Ablage, Neustart, defekte Dateien, Schreibfehler und Dateien aus der Migration (#87).
 */
class FilePhotoRepositoryTest extends PhotoRepositoryContract {

    @TempDir
    Path dataDirectory;

    @Override
    protected PhotoRepository createRepository() {
        return new FilePhotoRepository(dataDirectory);
    }

    private Path photoData() {
        return dataDirectory.resolve("photo-data");
    }

    private static List<String> namesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    @DisplayName("ADR-005: eine Datei je Foto unter photo-data/<photoId>.json, nichts unter photos/")
    void storesOneFilePerPhoto() throws IOException {
        Photo a = photo(1, "A");
        Photo b = photo(2, "B");
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);

        repository.save(a);
        repository.save(b);

        assertEquals(List.of(a.id() + ".json", b.id() + ".json").stream().sorted().toList(), namesIn(photoData()));
        assertFalse(Files.exists(dataDirectory.resolve("photos")));
    }

    @Test
    @DisplayName("Neustart: ein neues Repository liest Titel, Beschreibung, Tags, Format und Größe")
    void photoSurvivesRestart() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(3), ImageFormat.PNG, 512_000,
                "Zelt \"Nummer 2\"", "Zeile 1\nZeile 2 🌅", List.of("Strand", "Sommer"));
        new FilePhotoRepository(dataDirectory).save(photo);

        Photo read = new FilePhotoRepository(dataDirectory).findById(photo.id()).orElseThrow();

        assertEquals(photo.hash(), read.hash());
        assertEquals(ImageFormat.PNG, read.format());
        assertEquals(512_000, read.sizeBytes());
        assertEquals("Zelt \"Nummer 2\"", read.title());
        assertEquals("Zeile 1\nZeile 2 🌅", read.description());
        assertEquals(List.of("Strand", "Sommer"), read.tags().stream().map(PhotoTag::value).toList());
    }

    @Test
    @DisplayName("#176: Fotodatei aus der Migration ist lesbar, mit allen Werten und ohne Tags")
    void readsPhotoFileWrittenByMigration() throws IOException, URISyntaxException {
        Path albums = Files.createDirectories(dataDirectory.resolve("albums"));
        Files.copy(Path.of(getClass().getResource("/migration/album-v1.json").toURI()), albums.resolve("a.json"));
        new AlbumFormatMigration(dataDirectory).migrate();

        Photo strand = new FilePhotoRepository(dataDirectory)
                .findById(PhotoId.of("0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a01")).orElseThrow();

        assertEquals("Strand am Abend", strand.title());
        assertEquals("Sonnenuntergang in Kroatien 🌅", strand.description());
        assertEquals(ImageFormat.JPEG, strand.format());
        assertTrue(strand.tags().isEmpty());
    }

    @Test
    @DisplayName("defekte Fotodatei: findById ist leer, findByHash überspringt sie, die übrigen bleiben lesbar")
    void skipsBrokenFile() throws IOException {
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);
        Photo good = photo(4, "gut");
        Photo broken = photo(4, "kaputt");
        repository.save(good);
        repository.save(broken);
        Files.writeString(photoData().resolve(broken.id() + ".json"), "{ kein json");

        assertTrue(repository.findById(broken.id()).isEmpty());
        assertEquals(List.of(good.id()), repository.findByHash(hash(4)).stream().map(Photo::id).toList());
    }

    @Test
    @DisplayName("Fotodatei verletzt eine Regel (6 Tags, Tag ist keine Zeichenkette): gilt als defekt, keine Exception")
    void treatsRuleViolationAsBrokenFile() throws IOException {
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);
        Photo tooManyTags = photo(9, "");
        Photo numberAsTag = photo(10, "");
        repository.save(tooManyTags);
        repository.save(numberAsTag);
        replaceTags(tooManyTags, "[\"a\", \"b\", \"c\", \"d\", \"e\", \"f\"]");
        replaceTags(numberAsTag, "[1]");

        assertTrue(repository.findById(tooManyTags.id()).isEmpty());
        assertTrue(repository.findById(numberAsTag.id()).isEmpty());
    }

    private void replaceTags(Photo photo, String tags) throws IOException {
        Path file = photoData().resolve(photo.id() + ".json");
        Files.writeString(file, Files.readString(file).replace("\"tags\": []", "\"tags\": " + tags));
    }

    @Test
    @DisplayName("R-02: Fotodatei lässt sich nicht lesen; StorageException statt „nicht vorhanden“")
    void reportsFileThatCannotBeRead() throws Exception {
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);
        Photo photo = photo(11, "");
        repository.save(photo);

        try (AutoCloseable blocked = FileAlbumRepositoryTest.blockReading(photoData().resolve(photo.id() + ".json"))) {
            assertThrows(StorageException.class, () -> repository.findById(photo.id()));
            assertThrows(StorageException.class, () -> repository.findByHash(hash(11)));
        }
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; StorageException, keine temporäre Datei bleibt liegen")
    void removesTemporaryFileWhenSaveFails() throws IOException {
        Photo photo = photo(5, "");
        Files.createDirectories(photoData().resolve(photo.id() + ".json").resolve("belegt"));

        assertThrows(StorageException.class, () -> new FilePhotoRepository(dataDirectory).save(photo));

        assertFalse(Files.exists(photoData().resolve(photo.id() + ".json.tmp")));
    }

    @Test
    @DisplayName("P-05, R-02: deleteAllExcept liest keine Datei; eine defekte Datei eines behaltenen Fotos bleibt")
    void deleteAllExceptKeepsBrokenFileOfKeptPhoto() throws IOException {
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);
        Photo kept = photo(6, "");
        Photo dropped = photo(7, "");
        repository.save(kept);
        repository.save(dropped);
        Files.writeString(photoData().resolve(kept.id() + ".json"), "{ kein json");
        Files.writeString(photoData().resolve(dropped.id() + ".json.tmp"), "Rest");

        repository.deleteAllExcept(Set.of(kept.id()));

        assertEquals(List.of(kept.id() + ".json"), namesIn(photoData()));
    }

    @Test
    @DisplayName("ohne Ordner photo-data/: findByHash ist leer, deleteAllExcept tut nichts")
    void worksWithoutPhotoDataDirectory() {
        FilePhotoRepository repository = new FilePhotoRepository(dataDirectory);

        assertTrue(repository.findByHash(hash(8)).isEmpty());
        repository.deleteAllExcept(Set.of());
        assertFalse(Files.exists(photoData()));
    }
}
