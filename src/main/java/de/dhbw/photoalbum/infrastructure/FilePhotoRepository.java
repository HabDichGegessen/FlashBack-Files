package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Adapter für {@link PhotoRepository} (ADR-005, Prinzip wie ADR-001): eine Datei je Foto unter
 * {@code <Datenordner>/photo-data/<photoId>.json}, nicht unter {@code photos/}, weil dort
 * {@code deleteCopiesExcept} jede fremde Datei löscht. Geschrieben wird über eine temporäre Datei; bei einem Fehler
 * bleibt der alte Stand (NFA-02). Eine defekte Fotodatei gilt wie in {@link FileAlbumRepository} als nicht vorhanden;
 * ist es die des vorhandenen Fotos, findet A-18 es über {@link #findByHash} nicht, und „Foto hinzufügen“ legt ein neues
 * Foto an. Verloren geht nichts, die Datei bleibt. Noch von keinem Use Case benutzt (#86, #87).
 */
public final class FilePhotoRepository implements PhotoRepository {

    private static final String SUFFIX = ".json";
    private static final String TEMP_SUFFIX = ".json.tmp";

    private final Path photoDataDirectory;

    public FilePhotoRepository(Path dataDirectory) {
        this.photoDataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory").resolve("photo-data");
    }

    @Override
    public void save(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        Path temp = photoDataDirectory.resolve(photo.id() + TEMP_SUFFIX);
        try {
            Files.createDirectories(photoDataDirectory);
            Files.writeString(temp, PhotoJson.write(photo), StandardCharsets.UTF_8);
            Files.move(temp, fileOf(photo.id()), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw new StorageException("could not save photo " + photo.id(), e);
        }
    }

    @Override
    public Optional<Photo> findById(PhotoId id) {
        Objects.requireNonNull(id, "id");
        try {
            return Optional.of(PhotoJson.read(Files.readString(fileOf(id), StandardCharsets.UTF_8)));
        } catch (NoSuchFileException | IllegalArgumentException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new StorageException("could not read photo " + id, e);
        }
    }

    /** Defekte Fotodateien werden übersprungen; lässt sich eine Datei nicht lesen, kommt eine StorageException. */
    @Override
    public List<Photo> findByHash(ContentHash hash) {
        Objects.requireNonNull(hash, "hash");
        if (!Files.isDirectory(photoDataDirectory)) {
            return List.of();
        }
        List<Photo> found = new ArrayList<>();
        try (Stream<Path> files = Files.list(photoDataDirectory)) {
            for (Path file : files.filter(FilePhotoRepository::isPhotoFile).sorted().toList()) {
                try {
                    Photo photo = PhotoJson.read(Files.readString(file, StandardCharsets.UTF_8));
                    if (photo.hash().equals(hash)) {
                        found.add(photo);
                    }
                } catch (IllegalArgumentException e) {
                    // defekte Fotodatei: übersprungen wie in FileAlbumRepository.findAll
                }
            }
        } catch (IOException e) {
            throw new StorageException("could not read photos", e);
        }
        return found;
    }

    @Override
    public void delete(PhotoId id) {
        Objects.requireNonNull(id, "id");
        try {
            Files.deleteIfExists(fileOf(id));
        } catch (IOException e) {
            throw new StorageException("could not delete photo " + id, e);
        }
    }

    /**
     * Löscht alles unter {@code photo-data/} außer den behaltenen Fotodateien, ohne zu lesen (P-05, R-02). Wie
     * {@code FilePhotoStorage.deleteCopiesExcept}: erst am Ende melden, wenn eine Datei nicht löschbar war.
     */
    @Override
    public void deleteAllExcept(Set<PhotoId> keep) {
        Objects.requireNonNull(keep, "keep");
        if (!Files.isDirectory(photoDataDirectory)) {
            return;
        }
        Set<Path> kept = new HashSet<>();
        keep.forEach(id -> kept.add(fileOf(id)));
        List<Path> leftovers;
        try (Stream<Path> files = Files.list(photoDataDirectory)) {
            leftovers = files.filter(Files::isRegularFile).filter(file -> !kept.contains(file)).toList();
        } catch (IOException e) {
            throw new StorageException("could not list photo files", e);
        }
        int failed = 0;
        for (Path leftover : leftovers) {
            try {
                Files.deleteIfExists(leftover);
            } catch (IOException e) {
                failed++;
            }
        }
        if (failed > 0) {
            throw new StorageException(failed + " photo files could not be deleted", null);
        }
    }

    private Path fileOf(PhotoId id) {
        return photoDataDirectory.resolve(id + SUFFIX);
    }

    private static boolean isPhotoFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(SUFFIX);
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // bewusst ignoriert: der eigentliche Fehler wird als StorageException gemeldet
        }
    }
}
