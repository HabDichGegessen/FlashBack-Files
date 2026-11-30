package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Albenübersicht über {@code ShowAlbumUseCase.listAlbums} (FA-06, AK-06.1), ohne Dateisystem (NFA-03, ADR-001). */
class ShowAlbumUseCaseTest {

    private InMemoryAlbumRepository repository;
    private ShowAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        useCase = new ShowAlbumUseCase(repository);
    }

    private void saveAlbum(String name) {
        repository.save(new Album(AlbumId.newId(), new AlbumName(name)));
    }

    private static List<String> namesOf(Result<List<Album>> result) {
        assertTrue(result.isOk());
        return ((Result.Ok<List<Album>>) result).value().stream().map(album -> album.name().value()).toList();
    }

    @Test
    @DisplayName("AK-06.1: ohne Alben ist die Übersicht leer")
    void listsNoAlbums() {
        assertEquals(List.of(), namesOf(useCase.listAlbums()));
    }

    @Test
    @DisplayName("AK-06.1: alle gespeicherten Alben erscheinen in der Übersicht")
    void listsAllAlbums() {
        saveAlbum("Alpen");
        saveAlbum("Strand");
        saveAlbum("Urlaub 2026");

        assertEquals(List.of("Alpen", "Strand", "Urlaub 2026"), namesOf(useCase.listAlbums()));
    }

    @Test
    @DisplayName("Lesen scheitert: LOAD_FAILED statt einer Liste")
    void reportsLoadFailure() {
        saveAlbum("Alpen");
        repository.failOnFindAll();

        Result<List<Album>> result = useCase.listAlbums();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
    }
}
