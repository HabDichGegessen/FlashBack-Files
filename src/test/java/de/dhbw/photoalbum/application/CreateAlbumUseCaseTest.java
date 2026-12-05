package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-01 Album erstellen (FA-06), ohne Dateisystem (NFA-03, ADR-001). Die Regeln für den Namen (A-04, A-06) stehen
 * in {@code AlbumNameTest}; hier wird geprüft, dass der Use Case sie anwendet, alle vorhandenen Namen übergibt
 * und bei einem Fehler nichts speichert (NFA-02).
 */
class CreateAlbumUseCaseTest {

    private InMemoryAlbumRepository repository;
    private CreateAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        useCase = new CreateAlbumUseCase(repository);
        saveAlbum("Alpen");
        saveAlbum("Strand");
    }

    private void saveAlbum(String name) {
        repository.save(new Album(AlbumId.newId(), new AlbumName(name)));
    }

    private List<String> savedNames() {
        return repository.findAll().stream().map(album -> album.name().value()).toList();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-06.1: neues Album wird gespeichert; 3 Alben")
    void createsAlbum() {
        Result<AlbumId> result = useCase.execute("Urlaub 2026");

        assertTrue(result.isOk());
        AlbumId id = ((Result.Ok<AlbumId>) result).value();
        assertEquals(3, repository.size());
        assertEquals("Urlaub 2026", repository.findById(id).orElseThrow().name().value());
    }

    @Test
    @DisplayName("AK-06.2: nur Leerzeichen werden abgelehnt; kein Album gespeichert, weiter 2 Alben")
    void rejectsBlankName() {
        Result<AlbumId> result = useCase.execute("   ");

        assertEquals(Reason.ALBUM_NAME_EMPTY, errorOf(result));
        assertEquals(List.of("Alpen", "Strand"), savedNames());
    }

    @Test
    @DisplayName("AK-06.3: Name mit genau 50 Zeichen wird angelegt")
    void acceptsFiftyCharacters() {
        Result<AlbumId> result = useCase.execute("a".repeat(50));

        assertTrue(result.isOk());
        assertEquals(3, repository.size());
    }

    @Test
    @DisplayName("AK-06.4: Name mit 51 Zeichen wird abgelehnt; weiter 2 Alben")
    void rejectsFiftyOneCharacters() {
        Result<AlbumId> result = useCase.execute("a".repeat(51));

        assertEquals(Reason.ALBUM_NAME_TOO_LONG, errorOf(result));
        assertEquals(List.of("Alpen", "Strand"), savedNames());
    }

    @Test
    @DisplayName("AK-06.5: vergebener Name bekommt „ 1“")
    void appendsOneToTakenName() {
        saveAlbum("Urlaub");

        Result<AlbumId> result = useCase.execute("Urlaub");

        assertTrue(result.isOk());
        assertTrue(savedNames().contains("Urlaub 1"));
    }

    @Test
    @Tag("normal")
    @DisplayName("AK-06.6: ein schon vorhandener Name wird ohne Beachtung der Großschreibung erkannt")
    void comparesTakenNameIgnoringCase() {
        saveAlbum("Urlaub");

        Result<AlbumId> result = useCase.execute("urlaub");

        assertTrue(result.isOk());
        assertTrue(savedNames().contains("urlaub 1"));
    }

    @Test
    @Tag("normal")
    @DisplayName("AK-06.7: „Urlaub 1“ bekommt bei einer Kollision den Zusatz „ 1“")
    void appendsSuffixToEnteredName() {
        saveAlbum("Urlaub");
        saveAlbum("Urlaub 1");

        Result<AlbumId> result = useCase.execute("Urlaub 1");

        assertTrue(result.isOk());
        assertTrue(savedNames().contains("Urlaub 1 1"));
    }

    @Test
    @DisplayName("AK-06.8: der Use Case übergibt alle vorhandenen Namen; nächste freie Zahl")
    void usesNextFreeNumberAmongAllAlbums() {
        saveAlbum("Urlaub");
        saveAlbum("Urlaub 1");

        Result<AlbumId> result = useCase.execute("Urlaub");

        assertTrue(result.isOk());
        assertTrue(savedNames().contains("Urlaub 2"));
        assertEquals(5, repository.size());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-06.9: 48 Zeichen plus „ 1“ ergeben den erlaubten Grenzwert 50")
    void acceptsSuffixAtFiftyCharacterLimit() {
        String fortyEight = "n".repeat(48);
        repository = new InMemoryAlbumRepository();
        useCase = new CreateAlbumUseCase(repository);
        saveAlbum(fortyEight);

        Result<AlbumId> result = useCase.execute(fortyEight);

        assertTrue(result.isOk());
        assertTrue(savedNames().contains(fortyEight + " 1"));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-06.10: 49 Zeichen + „ 1“ wären zu lang; abgelehnt, weiter 2 Alben")
    void rejectsSuffixOverFiftyCharacters() {
        String fortyNine = "n".repeat(49);
        repository = new InMemoryAlbumRepository();
        useCase = new CreateAlbumUseCase(repository);
        saveAlbum(fortyNine);
        saveAlbum("Ski");

        Result<AlbumId> result = useCase.execute(fortyNine);

        assertEquals(Reason.ALBUM_NAME_TOO_LONG, errorOf(result));
        assertEquals(List.of(fortyNine, "Ski"), savedNames());
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, gespeicherter Stand unverändert")
    void reportsSaveFailure() {
        repository.failOnSave();

        Result<AlbumId> result = useCase.execute("Urlaub 2026");

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(List.of("Alpen", "Strand"), savedNames());
    }

    @Test
    @DisplayName("NFA-02: Lesen der vorhandenen Alben scheitert; LOAD_FAILED, nichts gespeichert")
    void reportsLoadFailure() {
        repository.failOnFindAll();

        Result<AlbumId> result = useCase.execute("Urlaub 2026");

        assertEquals(Reason.LOAD_FAILED, errorOf(result));
        assertEquals(2, repository.size());
    }
}
