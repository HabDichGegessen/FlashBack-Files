package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.DeleteAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-04 Album löschen (FA-09, NFA-04), ohne Dateisystem (NFA-03, ADR-001). AK-09.2 (Rückfrage abgebrochen) prüft die
 * Oberfläche: Bei Abbruch wird der Use Case nicht aufgerufen (ARCHITECTURE.md 6.2).
 */
class DeleteAlbumUseCaseTest {

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photoData;
    private FakePhotoStorage storage;
    private DeleteAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photoData = new InMemoryPhotoRepository();
        storage = new FakePhotoStorage();
        useCase = new DeleteAlbumUseCase(repository, photoData, storage);
    }

    /** Legt ein Album mit Fotos an und für jedes Foto eine Kopie, so wie es {@code AddPhotoUseCase} täte. */
    private Album saveAlbum(String name, int photoCount, int firstContent) {
        List<Photo> photos = new ArrayList<>();
        for (int i = 0; i < photoCount; i++) {
            photos.add(TestPhotos.jpeg(firstContent + i));
        }
        Album album = Album.restore(AlbumId.newId(), new AlbumName(name), photos.stream().map(Photo::ref).toList());
        repository.save(album);
        photos.forEach(photo -> storage.storeCopy(photo, Path.of("original.jpg")));
        photos.forEach(photoData::save);
        return album;
    }

    private static Set<PhotoId> idsOf(Album album) {
        return album.photos().stream().map(PhotoRef::id).collect(Collectors.toSet());
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    private static Reason warningOf(Result<?> result) {
        return assertInstanceOf(Result.Warning.class, result).reason();
    }

    @Test
    @DisplayName("AK-09.1: Album A wird samt seinen 3 Fotos gelöscht; Album B ist unverändert")
    void deletesAlbumWithItsCopies() {
        Album a = saveAlbum("Album A", 3, 1);
        Album b = saveAlbum("Album B", 2, 10);

        Result<?> result = useCase.execute(a.id());

        assertTrue(result.isOk());
        assertTrue(repository.findById(a.id()).isEmpty());
        assertEquals(2, repository.findById(b.id()).orElseThrow().photoCount());
        assertEquals(idsOf(b), storage.storedCopies());
        assertEquals(2, photoData.size());
    }

    @Test
    @DisplayName("AK-09.6 (A-17): ein Foto von A liegt auch in B; es bleibt mit Fotodaten und Kopie, die übrigen gehen")
    void keepsPhotoThatIsInAnotherAlbum() {
        Album a = saveAlbum("Album A", 3, 1);
        Album b = saveAlbum("Album B", 0, 10);
        PhotoId shared = a.photos().get(0).id();
        b.addPhoto(photoData.findById(shared).orElseThrow());
        repository.save(b);

        assertTrue(useCase.execute(a.id()).isOk());

        assertTrue(repository.findById(a.id()).isEmpty());
        assertEquals(List.of(shared), repository.findById(b.id()).orElseThrow().photos().stream().map(PhotoRef::id)
                .toList());
        assertEquals(Set.of(shared), storage.storedCopies());
        assertEquals(1, photoData.size());
        assertTrue(photoData.contains(shared));
    }

    @Test
    @DisplayName("Album ohne Fotos wird gelöscht")
    void deletesEmptyAlbum() {
        Album a = saveAlbum("Leer", 0, 1);

        assertTrue(useCase.execute(a.id()).isOk());
        assertTrue(repository.findById(a.id()).isEmpty());
    }

    @Test
    @DisplayName("AK-09.3: eine Kopie lässt sich nicht löschen; Album ist gelöscht, die übrigen Kopien auch, Hinweis")
    void warnsWhenOneCopyCannotBeDeleted() {
        Album a = saveAlbum("Album A", 3, 1);
        PhotoId stuck = a.photos().get(1).id();
        storage.failOnDeleteOf(stuck);

        Result<?> result = useCase.execute(a.id());

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(result));
        assertTrue(repository.findById(a.id()).isEmpty());
        assertEquals(Set.of(stuck), storage.storedCopies());
    }

    @Test
    @DisplayName("AK-09.4: die übrig gebliebene Kopie ist nach dem nächsten Start weg; Album B bleibt")
    void leftoverCopyIsRemovedOnNextStart() {
        Album a = saveAlbum("Album A", 3, 1);
        Album b = saveAlbum("Album B", 2, 10);
        PhotoId stuck = a.photos().get(0).id();
        storage.failOnDeleteOf(stuck);
        useCase.execute(a.id());

        storage.allowDeleteOf(stuck);
        Result<?> startUp = new CleanUpCopiesUseCase(repository, photoData, storage).execute();

        assertTrue(startUp.isOk());
        assertEquals(idsOf(b), storage.storedCopies());
    }

    @Test
    @DisplayName("unbekannte Album-Id: ALBUM_NOT_FOUND, nichts wird gelöscht")
    void unknownAlbumDeletesNothing() {
        Album b = saveAlbum("Album B", 2, 10);

        Result<?> result = useCase.execute(AlbumId.newId());

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(result));
        assertEquals(1, repository.size());
        assertEquals(idsOf(b), storage.storedCopies());
    }

    @Test
    @DisplayName("NFA-02: Albumdatei lässt sich nicht löschen; DELETE_FAILED, Album und alle Kopien bleiben")
    void keepsEverythingWhenAlbumCannotBeDeleted() {
        Album a = saveAlbum("Album A", 3, 1);
        repository.failOnDelete();

        Result<?> result = useCase.execute(a.id());

        assertEquals(Reason.DELETE_FAILED, errorOf(result));
        assertEquals(3, repository.findById(a.id()).orElseThrow().photoCount());
        assertEquals(idsOf(a), storage.storedCopies());
    }

    @Test
    @DisplayName("Album lässt sich nicht lesen: LOAD_FAILED, nichts wird gelöscht")
    void deletesNothingWhenAlbumCannotBeRead() {
        Album a = saveAlbum("Album A", 3, 1);
        repository.failOnFindById();

        Result<?> result = useCase.execute(a.id());

        assertEquals(Reason.LOAD_FAILED, errorOf(result));
        assertEquals(1, repository.size());
        assertEquals(idsOf(a), storage.storedCopies());
    }

    @Test
    @DisplayName("AK-09.5: Foto X mit Titel „Strand“ liegt in Album A und Album B; A gelöscht, "
            + "B enthält X weiter mit Titel")
    void otherAlbumKeepsSharedPhotoWithTitle() {
        Album a = saveAlbum("Album A", 1, 1);
        Photo x = photoData.findById(a.photos().get(0).id()).orElseThrow();
        x.describe("Strand", "");
        photoData.save(x);
        Album b = new Album(AlbumId.newId(), new AlbumName("Album B"));
        b.addPhoto(x);
        repository.save(b);

        assertTrue(useCase.execute(a.id()).isOk());

        assertTrue(repository.findById(a.id()).isEmpty());
        assertTrue(repository.findById(b.id()).orElseThrow().contains(x.id()));
        assertEquals("Strand", photoData.findById(x.id()).orElseThrow().title());
        assertEquals(Set.of(x.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("Regression AK-09.1 mit A-17 und #172: eine andere Albumdatei ist defekt; Album A wird gelöscht, "
            + "Fotodaten und Kopien bleiben bis zum nächsten Start, Warnung")
    void keepsPhotoDataWhenAnotherAlbumFileIsUnreadable() {
        Album a = saveAlbum("Album A", 2, 1);
        repository.addUnreadableAlbum();

        Result<?> result = useCase.execute(a.id());

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(result));
        assertTrue(repository.findById(a.id()).isEmpty());
        assertEquals(idsOf(a), storage.storedCopies());
        assertEquals(2, photoData.size());
    }
}
