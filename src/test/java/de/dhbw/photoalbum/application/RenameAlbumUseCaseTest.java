package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RenameAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-03 Album umbenennen (FA-08), ohne Dateisystem (NFA-03, ADR-001). Die Regeln für den Namen (A-04, A-06) stehen
 * in {@code AlbumNameTest}; hier wird geprüft, dass der Use Case nur die Namen der anderen Alben übergibt und bei
 * einem Fehler den alten Namen behält (NFA-02).
 */
class RenameAlbumUseCaseTest {

    private InMemoryAlbumRepository repository;
    private RenameAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        useCase = new RenameAlbumUseCase(repository);
    }

    private AlbumId saveAlbum(String name, int photoCount) {
        List<Photo> photos = new ArrayList<>();
        for (int i = 1; i <= photoCount; i++) {
            photos.add(TestPhotos.jpeg(i));
        }
        Album album = Album.restore(AlbumId.newId(), new AlbumName(name), photos.stream().map(Photo::ref).toList());
        repository.save(album);
        return album.id();
    }

    private AlbumId saveAlbum(String name) {
        return saveAlbum(name, 0);
    }

    private String savedName(AlbumId id) {
        return repository.findById(id).orElseThrow().name().value();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-08.1: Album A wird in „Album B“ umbenannt; weiter 5 Fotos")
    void renamesAlbum() {
        AlbumId a = saveAlbum("Album A", 5);

        Result<?> result = useCase.execute(a, "Album B");

        assertTrue(result.isOk());
        assertEquals("Album B", savedName(a));
        assertEquals(5, repository.findById(a).orElseThrow().photoCount());
    }

    @Test
    @DisplayName("AK-08.2: nur Leerzeichen werden abgelehnt; Album heißt weiter „Album A“")
    void rejectsBlankName() {
        AlbumId a = saveAlbum("Album A");

        Result<?> result = useCase.execute(a, "   ");

        assertEquals(Reason.ALBUM_NAME_EMPTY, errorOf(result));
        assertEquals("Album A", savedName(a));
    }

    @Test
    @DisplayName("AK-08.3: 51 Zeichen werden abgelehnt; Album heißt weiter „Album A“")
    void rejectsFiftyOneCharacters() {
        AlbumId a = saveAlbum("Album A");

        Result<?> result = useCase.execute(a, "a".repeat(51));

        assertEquals(Reason.ALBUM_NAME_TOO_LONG, errorOf(result));
        assertEquals("Album A", savedName(a));
    }

    @Test
    @DisplayName("AK-08.4: „Ski“ in „Urlaub“ umbenennen ergibt „Urlaub 1“")
    void appendsOneToTakenName() {
        saveAlbum("Urlaub");
        AlbumId ski = saveAlbum("Ski");

        Result<?> result = useCase.execute(ski, "Urlaub");

        assertTrue(result.isOk());
        assertEquals("Urlaub 1", savedName(ski));
    }

    @Test
    @DisplayName("AK-08.5: „Urlaub“ in „Urlaub“ umbenennen lässt den Namen unverändert (nur andere Alben zählen)")
    void renameToOwnNameKeepsName() {
        AlbumId urlaub = saveAlbum("Urlaub");

        Result<?> result = useCase.execute(urlaub, "Urlaub");

        assertTrue(result.isOk());
        assertEquals("Urlaub", savedName(urlaub));
    }

    @Test
    @DisplayName("A-06: „Urlaub“ in „urlaub“ umbenennen ergibt „urlaub“ ohne Zahl (nur andere Alben zählen)")
    void renameToOwnNameInOtherCaseKeepsNewSpelling() {
        AlbumId urlaub = saveAlbum("Urlaub");
        saveAlbum("Ski");

        Result<?> result = useCase.execute(urlaub, "urlaub");

        assertTrue(result.isOk());
        assertEquals("urlaub", savedName(urlaub));
    }

    @Test
    @DisplayName("AK-08.6: „Ski“ in „Urlaub“ umbenennen, wenn „Urlaub“ und „Urlaub 1“ existieren, ergibt „Urlaub 2“")
    void usesNextFreeNumber() {
        saveAlbum("Urlaub");
        saveAlbum("Urlaub 1");
        AlbumId ski = saveAlbum("Ski");

        Result<?> result = useCase.execute(ski, "Urlaub");

        assertTrue(result.isOk());
        assertEquals("Urlaub 2", savedName(ski));
    }

    @Test
    @DisplayName("AK-08.7: Name von N (49 Zeichen) + „ 1“ wäre zu lang; abgelehnt, Album heißt weiter „Ski“")
    void rejectsSuffixOverFiftyCharacters() {
        String fortyNine = "n".repeat(49);
        saveAlbum(fortyNine);
        AlbumId ski = saveAlbum("Ski");

        Result<?> result = useCase.execute(ski, fortyNine);

        assertEquals(Reason.ALBUM_NAME_TOO_LONG, errorOf(result));
        assertEquals("Ski", savedName(ski));
    }

    @Test
    @DisplayName("unbekannte Album-Id: ALBUM_NOT_FOUND, nichts gespeichert")
    void unknownAlbum() {
        saveAlbum("Album A");

        Result<?> result = useCase.execute(AlbumId.newId(), "Album B");

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(result));
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, Album heißt weiter „Album A“")
    void reportsSaveFailure() {
        AlbumId a = saveAlbum("Album A");
        repository.failOnSave();

        Result<?> result = useCase.execute(a, "Album B");

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals("Album A", savedName(a));
    }

    @Test
    @DisplayName("NFA-02: Lesen der Alben scheitert; LOAD_FAILED, Album heißt weiter „Album A“")
    void reportsLoadFailure() {
        AlbumId a = saveAlbum("Album A");
        repository.failOnFindAll();

        Result<?> result = useCase.execute(a, "Album B");

        assertEquals(Reason.LOAD_FAILED, errorOf(result));
        assertEquals("Album A", savedName(a));
    }
}
