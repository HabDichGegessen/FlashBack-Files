package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Bildkopien nach ARCHITECTURE.md, Abschnitt 2: flach unter {@code photos/<photoId>.<jpg|png>}, benannt nach der
 * {@code PhotoId}, eine Kopie je Foto (ADR-005). Läuft gegen das echte Dateisystem (temporäres Verzeichnis).
 */
class FilePhotoStorageTest {

    private static final byte[] JPEG_BYTES = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
    private static final byte[] PNG_BYTES = {(byte) 0x89, 'P', 'N', 'G', 4, 5, 6};

    @TempDir
    Path dir;

    private FilePhotoStorage storage;
    private Path originals;

    @BeforeEach
    void setUp() throws IOException {
        storage = new FilePhotoStorage(dir.resolve("daten"));
        originals = Files.createDirectories(dir.resolve("originale"));
    }

    private static Photo photo(int content, ImageFormat format) {
        return new Photo(PhotoId.newId(), new ContentHash(String.format("%064x", content)), format, 6);
    }

    private Path original(String name, byte[] content) throws IOException {
        return Files.write(originals.resolve(name), content);
    }

    private Path copyOf(Photo photo) {
        return dir.resolve("daten").resolve("photos").resolve(photo.id() + "." + photo.format().fileExtension());
    }

    private Path photosDirectory() {
        return dir.resolve("daten").resolve("photos");
    }

    @Test
    @DisplayName("ADR-005: Kopie liegt unter photos/<photoId>.jpg mit gleichem Inhalt")
    void storesCopyUnderPhotoId() throws IOException {
        Photo photo = photo(1, ImageFormat.JPEG);

        storage.storeCopy(photo, original("strand.jpg", JPEG_BYTES));

        assertArrayEquals(JPEG_BYTES, Files.readAllBytes(copyOf(photo)));
    }

    @Test
    @DisplayName("Endung aus dem Format: PNG wird als .png abgelegt")
    void usesExtensionOfFormat() throws IOException {
        Photo photo = photo(2, ImageFormat.PNG);

        storage.storeCopy(photo, original("bild.png", PNG_BYTES));

        assertTrue(copyOf(photo).getFileName().toString().endsWith(".png"));
        assertTrue(Files.exists(copyOf(photo)));
    }

    @Test
    @DisplayName("A-02: das Original bleibt unverändert an seinem Ort")
    void leavesOriginalUntouched() throws IOException {
        Path original = original("strand.jpg", JPEG_BYTES);

        storage.storeCopy(photo(3, ImageFormat.JPEG), original);

        assertArrayEquals(JPEG_BYTES, Files.readAllBytes(original));
    }

    @Test
    @DisplayName("readCopy liefert den Inhalt der Kopie")
    void readsCopy() throws IOException {
        Photo photo = photo(4, ImageFormat.JPEG);
        storage.storeCopy(photo, original("strand.jpg", JPEG_BYTES));

        assertArrayEquals(JPEG_BYTES, storage.readCopy(photo));
    }

    @Test
    @DisplayName("readCopy auf eine fehlende Kopie ergibt StorageException")
    void readingMissingCopyFails() {
        assertThrows(StorageException.class, () -> storage.readCopy(photo(5, ImageFormat.JPEG)));
    }

    @Test
    @DisplayName("deleteCopy entfernt die Kopie; das Original bleibt")
    void deletesCopy() throws IOException {
        Photo photo = photo(6, ImageFormat.JPEG);
        Path original = original("strand.jpg", JPEG_BYTES);
        storage.storeCopy(photo, original);

        storage.deleteCopy(photo);

        assertFalse(Files.exists(copyOf(photo)));
        assertTrue(Files.exists(original));
    }

    @Test
    @DisplayName("deleteCopy tut nichts, wenn die Kopie nicht existiert")
    void deletingMissingCopyDoesNothing() {
        storage.deleteCopy(photo(7, ImageFormat.JPEG));
    }

    @Test
    @DisplayName("fehlende Quelldatei: StorageException und keine halbe Kopie")
    void failedCopyLeavesNothing() throws IOException {
        Photo photo = photo(8, ImageFormat.JPEG);

        assertThrows(StorageException.class, () -> storage.storeCopy(photo, originals.resolve("gibt-es-nicht.jpg")));

        assertFalse(Files.exists(copyOf(photo)));
        if (Files.isDirectory(photosDirectory())) {
            try (Stream<Path> files = Files.list(photosDirectory())) {
                assertTrue(files.findAny().isEmpty());
            }
        }
    }

    @Test
    @DisplayName("AK-09.4 / AK-10.4: deleteCopiesExcept behält die übergebenen Kopien und löscht die übrigen")
    void deleteCopiesExceptKeepsOnlyGivenCopies() throws IOException {
        Photo kept = photo(9, ImageFormat.JPEG);
        Photo leftover = photo(10, ImageFormat.PNG);
        storage.storeCopy(kept, original("a.jpg", JPEG_BYTES));
        storage.storeCopy(leftover, original("b.png", PNG_BYTES));

        storage.deleteCopiesExcept(Set.of(kept.id()));

        assertTrue(Files.exists(copyOf(kept)));
        assertFalse(Files.exists(copyOf(leftover)));
    }

    @Test
    @DisplayName("NFA-04: deleteCopiesExcept entfernt auch Reste, die keine Kopie sind (z. B. temporäre Dateien)")
    void deleteCopiesExceptRemovesOtherLeftovers() throws IOException {
        Photo kept = photo(11, ImageFormat.JPEG);
        storage.storeCopy(kept, original("a.jpg", JPEG_BYTES));
        Path temp = Files.write(photosDirectory().resolve(kept.id() + ".tmp"), JPEG_BYTES);
        Path unknown = Files.write(photosDirectory().resolve("irgendwas.jpg"), JPEG_BYTES);

        storage.deleteCopiesExcept(Set.of(kept.id()));

        assertTrue(Files.exists(copyOf(kept)));
        assertFalse(Files.exists(temp));
        assertFalse(Files.exists(unknown));
    }

    @Test
    @DisplayName("deleteCopiesExcept ohne Ordner photos/ tut nichts")
    void deleteCopiesExceptWithoutDirectoryDoesNothing() {
        storage.deleteCopiesExcept(Set.of());

        assertFalse(Files.exists(photosDirectory()));
    }
}
