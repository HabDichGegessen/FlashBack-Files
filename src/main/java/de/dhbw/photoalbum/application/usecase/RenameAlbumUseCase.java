package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.DomainException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * UC-03 Album umbenennen (FA-08). Koordiniert nur: Die Regeln für den Namen (A-04, A-06) prüft {@link AlbumName}.
 * Verglichen wird nur mit den Namen der anderen Alben, damit das Umbenennen in den eigenen Namen nichts ändert
 * (AK-08.5). Erst prüfen, dann speichern; bei einem Fehler bleibt der alte Name (NFA-02, ADR-003).
 */
public final class RenameAlbumUseCase {

    private final AlbumRepository albums;

    public RenameAlbumUseCase(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    public Result<Void> execute(AlbumId albumId, String newName) {
        Objects.requireNonNull(albumId, "albumId");
        Album album;
        try {
            AlbumName entered = new AlbumName(newName);
            List<Album> all = albums.findAll();
            Optional<Album> found = all.stream().filter(a -> a.id().equals(albumId)).findFirst();
            if (found.isEmpty()) {
                return Result.error(Reason.ALBUM_NOT_FOUND);
            }
            album = found.get();
            List<AlbumName> otherNames = all.stream()
                    .filter(a -> !a.id().equals(albumId))
                    .map(Album::name)
                    .toList();
            album.rename(entered.madeUniqueAmong(otherNames));
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        } catch (StorageException e) {
            // In diesem Block kann nur findAll scheitern.
            return Result.error(Reason.LOAD_FAILED);
        }
        try {
            albums.save(album);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        return Result.ok(null);
    }
}
