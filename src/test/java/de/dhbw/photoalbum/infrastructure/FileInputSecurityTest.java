package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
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
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Defensive tests for file validation using the real image inspector, repository, and photo storage. */
class FileInputSecurityTest {

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
    };

    @TempDir
    Path dir;

    private FileAlbumRepository repository;
    private FilePhotoStorage storage;
    private AddPhotoUseCase useCase;
    private Album album;

    @BeforeEach
    void setUp() {
        Path dataDirectory = dir.resolve("data");
        repository = new FileAlbumRepository(dataDirectory);
        storage = new FilePhotoStorage(dataDirectory);
        useCase = new AddPhotoUseCase(repository, new FileImageInspector(), storage);
        album = Album.restore(AlbumId.newId(), new AlbumName("Security"), List.of(photo(1), photo(2)));
        repository.save(album);
    }

    private static Photo photo(int value) {
        return new Photo(PhotoId.newId(), new ContentHash(String.format("%064x", value)), ImageFormat.JPEG, 6);
    }

    private Path resource(String name) throws URISyntaxException {
        return Path.of(getClass().getResource("/security/" + name).toURI());
    }

    private void assertRejected(Path input, Reason expected) {
        Result<?> result = useCase.execute(album.id(), input);

        assertEquals(expected, assertInstanceOf(Result.Error.class, result).reason());
        assertEquals(2, repository.findById(album.id()).orElseThrow().photoCount());
        assertFalse(Files.exists(dir.resolve("data").resolve("photos")));
    }

    @Test
    @DisplayName("AK-02.4: Textdatei mit Endung .jpg wird abgelehnt; Album und Ablage bleiben unverändert")
    void rejectsTextRenamedAsJpg() throws Exception {
        Path disguised = Files.copy(resource("not-an-image.txt"), dir.resolve("not-an-image.jpg"));
        assertRejected(disguised, Reason.FORMAT_NOT_SUPPORTED);
    }

    @Test
    @DisplayName("AK-02.2: leere Datei wird abgelehnt; Album und Ablage bleiben unverändert")
    void rejectsEmptyFile() throws IOException {
        Path emptyFile = Files.createFile(dir.resolve("empty.jpg"));

        assertRejected(emptyFile, Reason.FORMAT_NOT_SUPPORTED);
        assertTrue(Files.exists(emptyFile));
        assertEquals(0, Files.size(emptyFile));
    }

    @Test
    @DisplayName("AK-02.7: GIF-Datei wird abgelehnt; Album und Ablage bleiben unverändert")
    void rejectsGifFile() throws Exception {
        assertRejected(resource("unsupported.gif"), Reason.FORMAT_NOT_SUPPORTED);
    }

    @Test
    @DisplayName("AK-02.3: fehlende Datei wird abgelehnt; Album und Ablage bleiben unverändert")
    void rejectsMissingFile() {
        assertRejected(dir.resolve("missing.jpg"), Reason.FILE_UNREADABLE);
    }

    @Test
    @DisplayName("AK-02.6: PNG mit 50 MB + 1 Byte wird abgelehnt; Album und Ablage bleiben unverändert")
    void rejectsSparsePngOverMaximumSize() throws IOException {
        Path input = dir.resolve("oversized.png");
        Files.write(input, PNG_SIGNATURE);
        try (FileChannel channel = FileChannel.open(input, StandardOpenOption.WRITE)) {
            channel.position(Photo.MAX_SIZE_BYTES);
            channel.write(ByteBuffer.wrap(new byte[] {1}));
        }

        assertEquals(Photo.MAX_SIZE_BYTES + 1, Files.size(input));
        assertRejected(input, Reason.FILE_TOO_LARGE);
        assertTrue(Files.exists(input));
    }
}
