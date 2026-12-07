package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Abgleich der Bildkopien beim Start (ADR-002, NFA-04, AK-09.4, AK-10.4): entfernt jede Kopie, die zu keinem Foto
 * eines Albums gehört, z. B. weil ihr Löschen beim Entfernen gescheitert ist (AK-09.3, AK-10.3). Wird von
 * {@code Main} beim Start aufgerufen.
 *
 * <p>Lassen sich die Alben nicht lesen oder ist auch nur eine Albumdatei defekt, wird nichts gelöscht
 * ({@link Reason#LOAD_FAILED}): Sonst würden Kopien noch vorhandener Fotos entfernt (#172). Scheitert das Löschen
 * einer Kopie, kommt {@link Result#warning}.
 */
public final class CleanUpCopiesUseCase {

    private final AlbumRepository albums;
    private final PhotoStorage storage;

    public CleanUpCopiesUseCase(AlbumRepository albums, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<Void> execute() {
        Set<PhotoId> keep;
        try {
            if (albums.hasUnreadableAlbums()) {
                return Result.error(Reason.LOAD_FAILED);
            }
            keep = albums.findAll().stream()
                    .flatMap(album -> album.photos().stream())
                    .map(Photo::id)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
        try {
            storage.deleteCopiesExcept(keep);
        } catch (StorageException e) {
            return Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
        }
        return Result.ok(null);
    }
}
