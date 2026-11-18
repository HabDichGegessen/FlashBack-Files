package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.domain.ImageFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Läuft gegen das echte Dateisystem (temporäres Verzeichnis). */
class FileImageInspectorTest {

    private static final byte[] PNG_HEAD = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] JPEG_HEAD = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 9, 9};

    private final FileImageInspector inspector = new FileImageInspector();

    @TempDir
    Path dir;

    @Test
    @DisplayName("PNG-Signatur wird erkannt, Größe und SHA-256 stimmen")
    void detectsPngAndHashes() throws IOException {
        Path file = Files.write(dir.resolve("logo.png"), PNG_HEAD);

        assertTrue(inspector.isReadable(file));
        assertEquals(ImageFormat.PNG, inspector.format(file));
        assertEquals(PNG_HEAD.length, inspector.sizeInBytes(file));
        assertEquals(64, inspector.sha256(file).hex().length());
    }

    @Test
    @DisplayName("JPEG-Signatur wird erkannt")
    void detectsJpeg() throws IOException {
        Path file = Files.write(dir.resolve("strand.jpg"), JPEG_HEAD);
        assertEquals(ImageFormat.JPEG, inspector.format(file));
    }

    @Test
    @DisplayName("AK-02.4: Textdatei mit Endung .jpg wird als UNKNOWN erkannt")
    void textFileWithJpgExtensionIsUnknown() throws IOException {
        Path file = Files.writeString(dir.resolve("foto.jpg"), "kein Bild", StandardCharsets.UTF_8);
        assertEquals(ImageFormat.UNKNOWN, inspector.format(file));
    }

    @Test
    @DisplayName("AK-03.4 (A-05): gleicher Inhalt, anderer Name ergibt denselben Hash; anderer Inhalt nicht")
    void hashDependsOnContentOnly() throws IOException {
        Path a = Files.write(dir.resolve("strand.jpg"), JPEG_HEAD);
        Path b = Files.write(dir.resolve("strand_kopie.jpg"), JPEG_HEAD);
        Path c = Files.write(dir.resolve("strand_bearbeitet.jpg"), new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1});

        assertEquals(inspector.sha256(a), inspector.sha256(b));
        assertNotEquals(inspector.sha256(a), inspector.sha256(c));
    }

    @Test
    @DisplayName("AK-02.3: fehlende Datei und Ordner sind nicht lesbar")
    void missingFileIsUnreadable() {
        assertFalse(inspector.isReadable(dir.resolve("weg.jpg")));
        assertFalse(inspector.isReadable(dir));
    }

    @Test
    @DisplayName("A-02: das Original bleibt unverändert")
    void originalIsNotModified() throws IOException {
        Path file = Files.write(dir.resolve("strand.jpg"), JPEG_HEAD);

        inspector.format(file);
        inspector.sha256(file);

        assertArrayEquals(JPEG_HEAD, Files.readAllBytes(file));
    }
}
