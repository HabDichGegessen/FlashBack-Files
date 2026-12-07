package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Datenablage nach ARCHITECTURE.md, Abschnitt 2: eine JSON-Datei je Album unter {@code albums/<albumId>.json},
 * Schreiben über eine temporäre Datei (NFA-02). Läuft gegen das echte Dateisystem (temporäres Verzeichnis).
 */
class FileAlbumRepositoryTest {

    @TempDir
    Path dir;

    private FileAlbumRepository repository;

    @BeforeEach
    void setUp() {
        repository = new FileAlbumRepository(dir);
    }

    private static Photo photo(int content, ImageFormat format, String title, String description) {
        return Photo.restore(PhotoId.newId(), new ContentHash(String.format("%064x", content)), format,
                4_194_304, title, description);
    }

    private static Album album(String name, Photo... photos) {
        return Album.restore(AlbumId.newId(), new AlbumName(name), List.of(photos));
    }

    private Path albumFile(Album album) {
        return dir.resolve("albums").resolve(album.id() + ".json");
    }

    private static void assertSameAlbum(Album expected, Album actual) {
        assertEquals(expected.id(), actual.id());
        assertEquals(expected.name(), actual.name());
        assertEquals(expected.photoCount(), actual.photoCount());
        for (int i = 0; i < expected.photoCount(); i++) {
            Photo e = expected.photos().get(i);
            Photo a = actual.photos().get(i);
            assertEquals(e.id(), a.id());
            assertEquals(e.hash(), a.hash());
            assertEquals(e.format(), a.format());
            assertEquals(e.sizeBytes(), a.sizeBytes());
            assertEquals(e.title(), a.title());
            assertEquals(e.description(), a.description());
        }
    }

    @Test
    @DisplayName("gespeichertes Album ist nach einem Neustart wieder da (neues Repository, gleicher Ordner)")
    void savedAlbumSurvivesRestart() {
        Album album = album("Urlaub 2026",
                photo(1, ImageFormat.JPEG, "Strand", ""),
                photo(2, ImageFormat.PNG, "", "Sonnenuntergang mit \"Anführungszeichen\" und Umlauten äöü"));

        repository.save(album);
        FileAlbumRepository afterRestart = new FileAlbumRepository(dir);

        assertSameAlbum(album, afterRestart.findById(album.id()).orElseThrow());
    }

    @Test
    @DisplayName("Ablage: eine Datei albums/<albumId>.json je Album")
    void writesOneFilePerAlbum() {
        Album album = album("Alpen");

        repository.save(album);

        assertTrue(Files.isRegularFile(albumFile(album)));
    }

    @Test
    @DisplayName("Format: Felder wie in ARCHITECTURE.md, Abschnitt 2")
    void writesDocumentedFields() throws IOException {
        Album album = album("Alpen", photo(1, ImageFormat.JPEG, "Gipfel", "Blick ins Tal"));

        repository.save(album);
        String json = Files.readString(albumFile(album), StandardCharsets.UTF_8);

        for (String field : List.of("\"id\"", "\"name\"", "\"photos\"", "\"hash\"", "\"format\"",
                "\"sizeBytes\"", "\"title\"", "\"description\"")) {
            assertTrue(json.contains(field), field);
        }
        assertTrue(json.contains("\"JPEG\""));
        assertTrue(json.contains("4194304"));
    }

    @Test
    @DisplayName("findAll liefert alle gespeicherten Alben")
    void findsAllAlbums() {
        repository.save(album("Alpen"));
        repository.save(album("Strand"));
        repository.save(album("Urlaub 2026"));

        List<String> names = repository.findAll().stream().map(a -> a.name().value()).sorted().toList();

        assertEquals(List.of("Alpen", "Strand", "Urlaub 2026"), names);
    }

    @Test
    @DisplayName("findAll ohne gespeicherte Alben ist leer")
    void findsNothingInEmptyDirectory() {
        assertEquals(List.of(), repository.findAll());
    }

    @Test
    @DisplayName("findById für eine unbekannte Id ist leer")
    void unknownIdIsEmpty() {
        assertTrue(repository.findById(AlbumId.newId()).isEmpty());
    }

    @Test
    @DisplayName("erneutes Speichern überschreibt den alten Stand")
    void saveOverwritesPreviousState() {
        Album album = album("Alpen");
        repository.save(album);

        album.rename(new AlbumName("Berge"));
        album.addPhoto(photo(7, ImageFormat.JPEG, "", ""));
        repository.save(album);

        Album loaded = repository.findById(album.id()).orElseThrow();
        assertEquals("Berge", loaded.name().value());
        assertEquals(1, loaded.photoCount());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    @DisplayName("delete entfernt nur die Albumdatei, Bildkopien bleiben liegen")
    void deleteRemovesOnlyAlbumFile() throws IOException {
        Album album = album("Alpen");
        repository.save(album);
        Path copy = Files.createDirectories(dir.resolve("photos")).resolve("kopie.jpg");
        Files.write(copy, new byte[] {1, 2, 3});

        repository.delete(album.id());

        assertFalse(Files.exists(albumFile(album)));
        assertTrue(repository.findById(album.id()).isEmpty());
        assertTrue(Files.exists(copy));
    }

    @Test
    @DisplayName("NFA-02: nach dem Speichern bleibt keine temporäre Datei liegen")
    void leavesNoTemporaryFile() throws IOException {
        repository.save(album("Alpen"));

        try (Stream<Path> files = Files.list(dir.resolve("albums"))) {
            assertTrue(files.allMatch(p -> p.getFileName().toString().endsWith(".json")));
        }
    }

    @Test
    @DisplayName("NFA-02: scheitert das Schreiben, kommt StorageException und der alte Stand bleibt")
    void failedWriteKeepsOldState() throws IOException {
        Album album = album("Alpen");
        repository.save(album);
        String before = Files.readString(albumFile(album), StandardCharsets.UTF_8);
        Path blocker = Files.createDirectories(dir.resolve("albums").resolve(album.id() + ".json.tmp"));
        Files.writeString(blocker.resolve("belegt.txt"), "x");

        album.rename(new AlbumName("Berge"));

        assertThrows(StorageException.class, () -> repository.save(album));
        assertEquals(before, Files.readString(albumFile(album), StandardCharsets.UTF_8));
        assertEquals("Alpen", repository.findById(album.id()).orElseThrow().name().value());
    }

    @Test
    @DisplayName("defekte Albumdatei wird bei findAll übersprungen, die übrigen Alben bleiben lesbar")
    void findAllSkipsBrokenFile() throws IOException {
        repository.save(album("Alpen"));
        Files.writeString(dir.resolve("albums").resolve(AlbumId.newId() + ".json"), "{ kein json",
                StandardCharsets.UTF_8);

        List<Album> albums = repository.findAll();

        assertEquals(1, albums.size());
        assertEquals("Alpen", albums.get(0).name().value());
    }

    @Test
    @DisplayName("#172: defekte Albumdatei wird von hasUnreadableAlbums gemeldet")
    void reportsBrokenAlbumFile() throws IOException {
        repository.save(album("Alpen"));
        Files.writeString(dir.resolve("albums").resolve(AlbumId.newId() + ".json"), "{ kein json",
                StandardCharsets.UTF_8);

        assertTrue(repository.hasUnreadableAlbums());
    }

    @Test
    @DisplayName("#172: nur gültige Albumdateien – hasUnreadableAlbums ist false")
    void reportsNothingWhenAllAlbumFilesAreValid() {
        repository.save(album("Alpen"));
        repository.save(album("Meer"));

        assertFalse(repository.hasUnreadableAlbums());
    }

    @Test
    @DisplayName("#172: ohne Albumordner – hasUnreadableAlbums ist false")
    void reportsNothingWithoutAlbumsDirectory() {
        assertFalse(repository.hasUnreadableAlbums());
    }

    @Test
    @DisplayName("defekte Albumdatei: findById ist leer, wie bei findAll")
    void findByIdTreatsBrokenFileAsMissing() throws IOException {
        AlbumId id = AlbumId.newId();
        Files.createDirectories(dir.resolve("albums"));
        Files.writeString(dir.resolve("albums").resolve(id + ".json"), "{ kein json", StandardCharsets.UTF_8);

        assertTrue(repository.findById(id).isEmpty());
    }

    @Test
    @DisplayName("Albumdatei lässt sich nicht lesen: findAll wirft StorageException, statt sie zu überspringen")
    void findAllFailsWhenFileCannotBeRead() throws Exception {
        Album album = album("Alpen");
        repository.save(album);
        repository.save(album("Strand"));

        try (AutoCloseable blocked = blockReading(albumFile(album))) {
            assertThrows(StorageException.class, () -> repository.findAll());
        }
    }

    /**
     * Sperrt eine Datei gegen Lesen, wie es z. B. ein Virenscanner kurz tut. Unter Linux und macOS über die
     * Dateirechte, unter Windows über eine exklusive Sperre (dort wirken Dateirechte so nicht).
     */
    private static AutoCloseable blockReading(Path file) throws IOException {
        if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Set<PosixFilePermission> before = Files.getPosixFilePermissions(file);
            Files.setPosixFilePermissions(file, Set.of());
            assumeFalse(Files.isReadable(file), "Datei bleibt lesbar (z. B. als root), Test nicht aussagekräftig");
            return () -> Files.setPosixFilePermissions(file, before);
        }
        FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE);
        FileLock lock = channel.lock();
        return () -> {
            lock.release();
            channel.close();
        };
    }
}
