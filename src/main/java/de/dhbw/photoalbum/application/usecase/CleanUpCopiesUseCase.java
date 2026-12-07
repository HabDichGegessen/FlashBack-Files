package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.PhotoRepository;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;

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
 *
 * <p>ADR-005, A-17: Behalten werden Fotodaten und Bildkopie jedes Fotos, auf das ein Album verweist, auch wenn es in
 * mehreren Alben liegt; verwaiste Fotodaten werden wie verwaiste Kopien entfernt (P-05).
 */
public final class CleanUpCopiesUseCase {

    private final AlbumRepository albums;
    private final PhotoRepository photos;
    private final PhotoStorage storage;

    public CleanUpCopiesUseCase(AlbumRepository albums, PhotoRepository photos, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.photos = Objects.requireNonNull(photos, "photos");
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
                    .map(PhotoRef::id)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
        boolean allRemoved = true;
        try {
            photos.deleteAllExcept(keep);
        } catch (StorageException e) {
            allRemoved = false;
        }
        try {
            storage.deleteCopiesExcept(keep);
        } catch (StorageException e) {
            allRemoved = false;
        }
        return allRemoved ? Result.ok(null) : Result.warning(Reason.IMAGE_DATA_NOT_FULLY_REMOVED);
    }
}
