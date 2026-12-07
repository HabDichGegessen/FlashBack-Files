package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Photo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Migration nach ADR-005 und CHANGE_REQUEST.md 5.3. Die alte Beispieldatei {@code album-v1.json} (Version 1) hat das
 * heutige {@link FileAlbumRepository} geschrieben; dass sie migriert wird, zeigt, dass die App sie lesen kann.
 */
class AlbumFormatMigrationTest {

    private static final String ALBUM_ID = "2474739f-1a9c-4e32-8920-f4f99af51581";
    private static final String STRAND = "0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a01";
    private static final String ZELT = "0b6f4c1e-5d2a-4e8b-9a37-1c2d3e4f5a02";

    @TempDir
    Path dataDirectory;

    private Path sample;
    private Path albumFile;

    @BeforeEach
    void setUp() throws IOException, URISyntaxException {
        sample = Path.of(getClass().getResource("/migration/album-v1.json").toURI());
        albumFile = dataDirectory.resolve("albums").resolve(ALBUM_ID + ".json");
        Files.createDirectories(albumFile.getParent());
        Files.copy(sample, albumFile);
        Files.createDirectories(dataDirectory.resolve("photos"));
        Files.write(dataDirectory.resolve("photos").resolve(STRAND + ".jpg"), new byte[] {1, 2, 3});
        Files.write(dataDirectory.resolve("photos").resolve(ZELT + ".png"), new byte[] {4, 5, 6});
    }

    private AlbumFormatMigration.Outcome migrate() {
        return new AlbumFormatMigration(dataDirectory).migrate();
    }

    private Map<String, Object> json(Path file) throws IOException {
        return AlbumJson.object(AlbumJson.parse(Files.readString(file, StandardCharsets.UTF_8)));
    }

    private Path photoData(String photoId) {
        return dataDirectory.resolve("photo-data").resolve(photoId + ".json");
    }

    private static Map<String, String> snapshot(Path root) throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                files.put(root.relativize(file).toString(), Files.readString(file, StandardCharsets.ISO_8859_1));
            }
        }
        return files;
    }

    @Test
    @DisplayName("ADR-005: Version 1 wird Version 2 mit denselben PhotoIds, je Foto id und hash; photos/ unverändert")
    void migratesAlbumFileToVersionTwo() throws IOException {
        Map<String, String> copies = snapshot(dataDirectory.resolve("photos"));

        assertEquals(new AlbumFormatMigration.Outcome(1, List.of()), migrate());

        assertEquals(copies, snapshot(dataDirectory.resolve("photos")));

        Map<String, Object> album = json(albumFile);
        assertEquals(List.of("formatVersion", "id", "name", "photos"), List.copyOf(album.keySet()));
        assertEquals(0, BigDecimal.valueOf(2).compareTo((BigDecimal) album.get("formatVersion")));
        assertEquals(ALBUM_ID, album.get("id"));
        assertEquals("Urlaub 2026", album.get("name"));
        assertEquals(List.of(
                Map.of("id", STRAND, "hash", "64c2963a90dc59d44120df2225352276d6ba90db99bbbfe0403cc98709013da6"),
                Map.of("id", ZELT, "hash", "1f3870be274f6c49b3e31a0c6728957f0d3b6c9e7a1e5f8a2b4c6d8e0f1a2b3c")),
                album.get("photos"));
    }

    @Test
    @DisplayName("ADR-005: aus jedem eingebetteten Foto wird eine Fotodatei mit allen Werten und ohne Tags")
    void writesOnePhotoFilePerPhoto() throws IOException {
        migrate();

        Map<String, Object> strand = json(photoData(STRAND));
        assertEquals(List.of("id", "hash", "format", "sizeBytes", "title", "description", "tags"),
                List.copyOf(strand.keySet()));
        assertEquals("JPEG", strand.get("format"));
        assertEquals(3_912_448L, AlbumJson.number(strand, "sizeBytes"));
        assertEquals("Strand am Abend", strand.get("title"));
        assertEquals("Sonnenuntergang in Kroatien 🌅", strand.get("description"));
        assertEquals(List.of(), strand.get("tags"));

        Map<String, Object> zelt = json(photoData(ZELT));
        assertEquals("Zelt \"Nummer 2\"", zelt.get("title"));
        assertEquals("Zeile 1\nZeile 2", zelt.get("description"));
    }

    @Test
    @DisplayName("ADR-005: unterbrochene Migration kommt beim nächsten Lauf zum selben Ergebnis")
    void interruptedMigrationEndsInSameState() throws IOException {
        migrate();
        Map<String, String> completed = snapshot(dataDirectory);
        // Abbruch vor der zweiten Fotodatei: nur eine halbe temporäre Datei, Albumdatei noch Version 1.
        Files.copy(sample, albumFile, StandardCopyOption.REPLACE_EXISTING);
        Files.delete(photoData(ZELT));
        Files.writeString(photoData(ZELT).resolveSibling(ZELT + ".json.tmp"), "{\"id\": \"0b6f");
        Files.writeString(albumFile.resolveSibling(ALBUM_ID + ".json.tmp"), "{\"formatVersion\": 2");

        assertEquals(new AlbumFormatMigration.Outcome(1, List.of()), migrate());

        assertEquals(completed, snapshot(dataDirectory));
    }

    @Test
    @DisplayName("ADR-005: ein zweiter Lauf ändert nichts")
    void secondRunChangesNothing() throws IOException {
        migrate();
        Map<String, String> afterFirstRun = snapshot(dataDirectory);

        assertEquals(new AlbumFormatMigration.Outcome(0, List.of()), migrate());
        assertEquals(afterFirstRun, snapshot(dataDirectory));
    }

    @ParameterizedTest(name = "formatVersion {0}")
    @ValueSource(strings = {"3", "1", "\"2\"", "null"})
    @DisplayName("5.3: unbekannte formatVersion: Datei bleibt unverändert und wird gemeldet")
    void leavesUnknownVersionUntouched(String version) throws IOException {
        String future = Files.readString(albumFile).replaceFirst("\\{", "{\n  \"formatVersion\": " + version + ",");
        Files.writeString(albumFile, future);

        assertEquals(new AlbumFormatMigration.Outcome(0, List.of(albumFile)), migrate());

        assertEquals(future, Files.readString(albumFile));
        assertFalse(Files.exists(dataDirectory.resolve("photo-data")));
    }

    @Test
    @DisplayName("defekte Albumdatei bleibt unverändert und wird gemeldet; die übrigen werden migriert")
    void leavesBrokenFileUntouched() throws IOException {
        Path broken = albumFile.resolveSibling("kaputt.json");
        Files.writeString(broken, "{ kein json");

        assertEquals(new AlbumFormatMigration.Outcome(1, List.of(broken)), migrate());

        assertEquals("{ kein json", Files.readString(broken));
    }

    @Test
    @DisplayName("Datei, die die App heute als defekt überspringt (GIF, Titel zu lang), bleibt unverändert")
    void leavesFilesTheAppCannotReadUntouched() throws IOException {
        String v1 = Files.readString(albumFile);
        Path longTitle = albumFile.resolveSibling("langer-titel.json");
        Files.writeString(longTitle, v1.replace("Strand am Abend", "x".repeat(Photo.MAX_TITLE_LENGTH + 1)));
        Files.writeString(albumFile, v1.replace("\"JPEG\"", "\"GIF\""));

        assertEquals(new AlbumFormatMigration.Outcome(0, List.of(albumFile, longTitle)), migrate());

        assertEquals(v1.replace("\"JPEG\"", "\"GIF\""), Files.readString(albumFile));
        assertFalse(Files.exists(dataDirectory.resolve("photo-data")));
    }

    @Test
    @DisplayName("PhotoId ist keine UUID (z. B. ../): Datei bleibt unverändert, es wird nichts geschrieben")
    void rejectsPhotoIdThatIsNoUuid() throws IOException {
        String evil = Files.readString(albumFile).replace(STRAND, "../../ausserhalb");
        Files.writeString(albumFile, evil);

        assertEquals(new AlbumFormatMigration.Outcome(0, List.of(albumFile)), migrate());

        assertEquals(evil, Files.readString(albumFile));
        assertFalse(Files.exists(dataDirectory.resolve("photo-data")));
    }

    @Test
    @DisplayName("Album ohne Fotos wird Version 2 mit leerer Fotoliste")
    void migratesEmptyAlbum() throws IOException {
        Files.writeString(albumFile, "{\"id\": \"" + ALBUM_ID + "\", \"name\": \"Leer\", \"photos\": []}");

        assertEquals(new AlbumFormatMigration.Outcome(1, List.of()), migrate());

        assertEquals(List.of(), json(albumFile).get("photos"));
    }

    @Test
    @DisplayName("NFA-02: Fotodatei nicht ersetzbar; StorageException, keine temporäre Datei, Album bleibt Version 1")
    void removesTemporaryFileWhenReplacingFails() throws IOException {
        byte[] before = Files.readAllBytes(albumFile);
        Files.createDirectories(photoData(STRAND).resolve("belegt"));

        assertThrows(StorageException.class, this::migrate);

        assertArrayEquals(before, Files.readAllBytes(albumFile));
        assertFalse(Files.exists(photoData(STRAND).resolveSibling(STRAND + ".json.tmp")));
    }

    @Test
    @DisplayName("erster Start ohne Ordner albums/: nichts zu migrieren, nichts wird angelegt")
    void worksWithoutAlbumsDirectory(@TempDir Path fresh) {
        assertEquals(new AlbumFormatMigration.Outcome(0, List.of()), new AlbumFormatMigration(fresh).migrate());

        assertFalse(Files.exists(fresh.resolve("albums")));
        assertFalse(Files.exists(fresh.resolve("photo-data")));
    }
}
