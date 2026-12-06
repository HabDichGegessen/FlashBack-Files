package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.ImageInspector;
import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.port.UnreadableFileException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.nio.file.Path;
import java.util.Objects;

/**
 * UC-05 Foto hinzufügen (FA-01 bis FA-04). Koordiniert nur: Regeln prüft die Domäne, Technik steckt hinter den
 * Ports. Ablauf wie im Sequenzdiagramm „Foto hinzufügen“ (ARCHITECTURE 6.1): Prüfreihenfolge nach A-13,
 * erst prüfen, dann Kopie ablegen und speichern (NFA-02, ADR-003).
 */
public final class AddPhotoUseCase {

    private final AlbumRepository albums;
    private final ImageInspector inspector;
    private final PhotoStorage storage;

    public AddPhotoUseCase(AlbumRepository albums, ImageInspector inspector, PhotoStorage storage) {
        this.albums = Objects.requireNonNull(albums, "albums");
        this.inspector = Objects.requireNonNull(inspector, "inspector");
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public Result<PhotoId> execute(AlbumId albumId, Path file) {
        return AlbumAccess.withAlbum(albums, albumId, album -> add(album, file));
    }

    private Result<PhotoId> add(Album album, Path file) {
        try {
            // Prüfung 1 (A-13): nicht lesbare Datei wird abgelehnt, bevor ein Photo entsteht.
            if (!inspector.isReadable(file)) {
                return Result.error(Reason.FILE_UNREADABLE);
            }
            // Prüfungen 2 und 3 im Konstruktor von Photo, 4 und 5 in Album.addPhoto.
            Photo photo = new Photo(PhotoId.newId(), inspector.sha256(file), inspector.format(file),
                    inspector.sizeInBytes(file));
            album.addPhoto(photo);
            return persist(album, photo, file);
        } catch (UnreadableFileException e) {
            return Result.error(Reason.FILE_UNREADABLE);
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        }
    }

    /** Scheitert {@code save} nach {@code storeCopy}, wird die Kopie wieder gelöscht (ADR-003, AK-NFA-02.1). */
    private Result<PhotoId> persist(Album album, Photo photo, Path file) {
        try {
            storage.storeCopy(photo, file);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        Result<PhotoId> saved = AlbumAccess.save(albums, album, photo.id());
        if (!saved.isOk()) {
            removeCopyQuietly(photo);
        }
        return saved;
    }

    /** Lässt sich die Kopie nicht löschen, entfernt sie der Abgleich beim nächsten Start (ADR-002). */
    private void removeCopyQuietly(Photo photo) {
        try {
            storage.deleteCopy(photo);
        } catch (StorageException ignored) {
            // bewusst ignoriert: das Album ist unverändert, die Nutzerin bekommt Reason.SAVE_FAILED
        }
    }
}
