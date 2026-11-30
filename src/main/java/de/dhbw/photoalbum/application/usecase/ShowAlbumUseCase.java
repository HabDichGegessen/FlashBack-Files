package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;

import java.util.List;
import java.util.Objects;

/**
 * UC-02 Album anzeigen. Bisher nur die Albenübersicht ({@link #listAlbums()}, FA-06, AK-06.1); das Öffnen eines
 * Albums mit seinen Fotos (FA-07) folgt mit eigenem Issue.
 */
public final class ShowAlbumUseCase {

    private final AlbumRepository albums;

    public ShowAlbumUseCase(AlbumRepository albums) {
        this.albums = Objects.requireNonNull(albums, "albums");
    }

    /** Alle gespeicherten Alben in der Reihenfolge des Repositorys. */
    public Result<List<Album>> listAlbums() {
        try {
            return Result.ok(albums.findAll());
        } catch (StorageException e) {
            return Result.error(Reason.LOAD_FAILED);
        }
    }
}
