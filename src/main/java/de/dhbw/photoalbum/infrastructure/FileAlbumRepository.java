package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Adapter für {@link AlbumRepository} (ADR-001). Datenablage nach ARCHITECTURE.md, Abschnitt 2: eine JSON-Datei
 * je Album unter {@code <Datenordner>/albums/<albumId>.json}. Geschrieben wird erst in eine temporäre Datei, die
 * danach die alte ersetzt; so bleibt bei einem Fehler der alte Stand (NFA-02). Den Datenordner übergibt die
 * Composition Root (A-12). Bildkopien gehören nicht hierher, sie verwaltet {@code PhotoStorage}.
 */
public final class FileAlbumRepository implements AlbumRepository {

    private static final String SUFFIX = ".json";
    private static final String TEMP_SUFFIX = ".json.tmp";

    private final Path albumsDirectory;

    public FileAlbumRepository(Path dataDirectory) {
        this.albumsDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory").resolve("albums");
    }

    @Override
    public void save(Album album) {
        Objects.requireNonNull(album, "album");
        Path target = fileOf(album.id());
        Path temp = albumsDirectory.resolve(album.id() + TEMP_SUFFIX);
        try {
            Files.createDirectories(albumsDirectory);
            Files.writeString(temp, AlbumJson.write(album), StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw new StorageException("could not save album " + album.id(), e);
        }
    }

    /** Fehlt die Albumdatei oder ist sie defekt, ist das Album nicht da (wie bei {@link #findAll()}). */
    @Override
    public Optional<Album> findById(AlbumId id) {
        Objects.requireNonNull(id, "id");
        try {
            return Optional.of(AlbumJson.read(Files.readString(fileOf(id), StandardCharsets.UTF_8)));
        } catch (NoSuchFileException | IllegalArgumentException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new StorageException("could not read album " + id, e);
        }
    }

    /**
     * Eine defekte Albumdatei (Inhalt kein gültiges Album) wird übersprungen; die übrigen Alben bleiben lesbar.
     * Lässt sich eine Datei dagegen nicht lesen, kommt eine {@link StorageException}: Sonst hielte der Abgleich beim
     * Start die Kopien dieses Albums für übrig und würde sie löschen.
     */
    @Override
    public List<Album> findAll() {
        if (!Files.isDirectory(albumsDirectory)) {
            return List.of();
        }
        List<Album> albums = new ArrayList<>();
        try (Stream<Path> files = Files.list(albumsDirectory)) {
            for (Path file : files.filter(FileAlbumRepository::isAlbumFile).sorted().toList()) {
                readOrSkip(file).ifPresent(albums::add);
            }
        } catch (IOException e) {
            throw new StorageException("could not read albums", e);
        }
        return albums;
    }

    /** {@code true}, sobald eine Albumdatei defekt ist, also von {@link #findAll()} übersprungen wird. */
    @Override
    public boolean hasUnreadableAlbums() {
        if (!Files.isDirectory(albumsDirectory)) {
            return false;
        }
        try (Stream<Path> files = Files.list(albumsDirectory)) {
            for (Path file : files.filter(FileAlbumRepository::isAlbumFile).toList()) {
                if (readOrSkip(file).isEmpty()) {
                    return true;
                }
            }
        } catch (IOException e) {
            throw new StorageException("could not read albums", e);
        }
        return false;
    }

    /** Löscht nur die Albumdatei; die Bildkopien löscht der Use Case über {@code PhotoStorage}. */
    @Override
    public void delete(AlbumId id) {
        Objects.requireNonNull(id, "id");
        try {
            Files.deleteIfExists(fileOf(id));
        } catch (IOException e) {
            throw new StorageException("could not delete album " + id, e);
        }
    }

    private Path fileOf(AlbumId id) {
        return albumsDirectory.resolve(id + SUFFIX);
    }

    private static boolean isAlbumFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(SUFFIX);
    }

    private static Optional<Album> readOrSkip(Path file) throws IOException {
        String json = Files.readString(file, StandardCharsets.UTF_8);
        try {
            return Optional.of(AlbumJson.read(json));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // bewusst ignoriert: der eigentliche Fehler wird als StorageException gemeldet
        }
    }
}
