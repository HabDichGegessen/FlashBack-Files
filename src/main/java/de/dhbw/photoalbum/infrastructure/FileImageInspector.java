package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.ImageInspector;
import de.dhbw.photoalbum.application.port.UnreadableFileException;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Adapter für {@link ImageInspector} (ADR-001): liest die Datei der Nutzerin, verändert sie nie (A-02).
 * Das Format wird an der Dateisignatur erkannt, nicht an der Endung (AK-02.4).
 */
public final class FileImageInspector implements ImageInspector {

    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final int BUFFER_SIZE = 64 * 1024;

    @Override
    public boolean isReadable(Path file) {
        return file != null && Files.isRegularFile(file) && Files.isReadable(file);
    }

    @Override
    public ImageFormat format(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            return detectFormat(in.readNBytes(PNG_SIGNATURE.length));
        } catch (IOException e) {
            throw new UnreadableFileException("could not read " + file, e);
        }
    }

    @Override
    public long sizeInBytes(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            throw new UnreadableFileException("could not read " + file, e);
        }
    }

    @Override
    public ContentHash sha256(Path file) {
        try (InputStream in = Files.newInputStream(file);
             DigestInputStream digestIn = new DigestInputStream(in, MessageDigest.getInstance("SHA-256"))) {
            byte[] buffer = new byte[BUFFER_SIZE];
            while (digestIn.read(buffer) != -1) {
                // liest die ganze Datei, damit der Digest den vollständigen Inhalt abdeckt
            }
            return new ContentHash(HexFormat.of().formatHex(digestIn.getMessageDigest().digest()));
        } catch (IOException e) {
            throw new UnreadableFileException("could not read " + file, e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available in this JVM", e);
        }
    }

    static ImageFormat detectFormat(byte[] head) {
        if (startsWith(head, PNG_SIGNATURE)) {
            return ImageFormat.PNG;
        }
        if (startsWith(head, JPEG_SIGNATURE)) {
            return ImageFormat.JPEG;
        }
        return ImageFormat.UNKNOWN;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length
                && Arrays.equals(Arrays.copyOf(data, prefix.length), prefix);
    }
}
