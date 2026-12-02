package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Adapter für {@link PhotoStorage} (ADR-001, ADR-002). Bildkopien liegen flach unter
 * {@code <Datenordner>/photos/<photoId>.<jpg|png>} (ARCHITECTURE.md, Abschnitt 2), benannt nach der {@code PhotoId},
 * nie nach dem Dateinamen der Nutzerin (A-07). Das Original wird nur gelesen (A-02). Kopiert wird erst in eine
 * temporäre Datei, die danach umbenannt wird; so bleibt bei einem Fehler keine halbe Kopie liegen.
 */
public final class FilePhotoStorage implements PhotoStorage {

    private static final String TEMP_SUFFIX = ".tmp";
    private static final Set<String> COPY_EXTENSIONS = Photo.ALLOWED_FORMATS.stream()
            .map(ImageFormat::fileExtension)
            .collect(Collectors.toUnmodifiableSet());

    private final Path photosDirectory;

    public FilePhotoStorage(Path dataDirectory) {
        this.photosDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory").resolve("photos");
    }

    @Override
    public void storeCopy(Photo photo, Path file) {
        Objects.requireNonNull(photo, "photo");
        Objects.requireNonNull(file, "file");
        Path temp = photosDirectory.resolve(photo.id() + TEMP_SUFFIX);
        try {
            Files.createDirectories(photosDirectory);
            Files.copy(file, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, copyOf(photo), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw new StorageException("could not store copy of photo " + photo.id(), e);
        }
    }

    @Override
    public byte[] readCopy(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        try {
            return Files.readAllBytes(copyOf(photo));
        } catch (IOException e) {
            throw new StorageException("could not read copy of photo " + photo.id(), e);
        }
    }

    @Override
    public void deleteCopy(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        try {
            Files.deleteIfExists(copyOf(photo));
        } catch (IOException e) {
            throw new StorageException("could not delete copy of photo " + photo.id(), e);
        }
    }

    @Override
    public void deleteCopiesExcept(Set<PhotoId> keep) {
        Objects.requireNonNull(keep, "keep");
        if (!Files.isDirectory(photosDirectory)) {
            return;
        }
        List<Path> leftovers;
        try (Stream<Path> files = Files.list(photosDirectory)) {
            leftovers = files.filter(Files::isRegularFile).filter(file -> !isKeptCopy(file, keep)).toList();
        } catch (IOException e) {
            throw new StorageException("could not list photo copies", e);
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
            throw new StorageException(failed + " photo copies could not be deleted", null);
        }
    }

    private Path copyOf(Photo photo) {
        return photosDirectory.resolve(photo.id() + "." + photo.format().fileExtension());
    }

    /** Eine Kopie bleibt nur, wenn sie {@code <photoId>.<jpg|png>} heißt und ihre PhotoId übergeben wurde. */
    private static boolean isKeptCopy(Path file, Set<PhotoId> keep) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !COPY_EXTENSIONS.contains(name.substring(dot + 1))) {
            return false;
        }
        try {
            return keep.contains(PhotoId.of(name.substring(0, dot)));
        } catch (IllegalArgumentException e) {
            return false;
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
