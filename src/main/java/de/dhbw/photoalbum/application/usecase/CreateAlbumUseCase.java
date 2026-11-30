package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.DomainException;

import java.util.List;
import java.util.Objects;

/**
 * UC-01 Album erstellen (FA-06). Koordiniert nur: Die Regeln für den Namen (A-04, A-06) prüft {@link AlbumName}.
 * Der Use Case holt die Namen der vorhandenen Alben über {@code AlbumRepository.findAll()}, lässt den Namen
 * eindeutig machen und speichert das neue Album. Erst prüfen, dann speichern (NFA-02, ADR-003).
 */
public final class CreateAlbumUseCase {

    private final AlbumRepository albums;

    public CreateAlbumUseCase(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    public Result<AlbumId> execute(String name) {
        Album album;
        try {
            AlbumName entered = new AlbumName(name);
            List<AlbumName> otherNames = albums.findAll().stream().map(Album::name).toList();
            album = new Album(AlbumId.newId(), entered.madeUniqueAmong(otherNames));
        } catch (DomainException e) {
            return Result.error(ErrorTranslator.toReason(e));
        } catch (StorageException e) {
            // In diesem Block kann nur findAll scheitern.
            return Result.error(Reason.LOAD_FAILED);
        }
        return save(album);
    }

    private Result<AlbumId> save(Album album) {
        try {
            albums.save(album);
        } catch (StorageException e) {
            return Result.error(Reason.SAVE_FAILED);
        }
        return Result.ok(album.id());
    }
}
