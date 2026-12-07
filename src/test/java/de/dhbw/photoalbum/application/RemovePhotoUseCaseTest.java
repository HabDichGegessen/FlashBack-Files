package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.CleanUpCopiesUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RemovePhotoUseCase;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-06 Foto entfernen (FA-10, NFA-04), ohne Dateisystem (NFA-03, ADR-001). AK-10.2 (Rückfrage abgebrochen) prüft
 * die Oberfläche: Bei Abbruch wird der Use Case nicht aufgerufen.
 */
class RemovePhotoUseCaseTest {

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photoData;
    private FakePhotoStorage storage;
    private RemovePhotoUseCase useCase;

    /** Album A mit 3 Fotos; Foto B ist das mittlere. */
    private Album albumA;
    private PhotoId photoB;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photoData = new InMemoryPhotoRepository();
        storage = new FakePhotoStorage();
        useCase = new RemovePhotoUseCase(repository, photoData, storage);
        albumA = saveAlbum("Album A", 3, 1);
        photoB = albumA.photos().get(1).id();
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

    private Set<PhotoId> savedPhotoIds(AlbumId id) {
        return repository.findById(id).orElseThrow().photos().stream().map(PhotoRef::id).collect(Collectors.toSet());
    }

    private Set<PhotoId> idsOf(Album album) {
        return album.photos().stream().map(PhotoRef::id).collect(Collectors.toSet());
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    private static Reason warningOf(Result<?> result) {
        return assertInstanceOf(Result.Warning.class, result).reason();
    }

    @Test
    @DisplayName("AK-10.1, AK-10.6: Foto B wird entfernt; Album hat 2 Fotos, die anderen sind unverändert, "
            + "Kopie und Fotodaten von B sind weg")
    void removesPhotoAndItsCopy() {
        Result<?> result = useCase.execute(albumA.id(), photoB);

        assertTrue(result.isOk());
        Set<PhotoId> remaining = savedPhotoIds(albumA.id());
        assertEquals(2, remaining.size());
        assertFalse(remaining.contains(photoB));
        assertEquals(remaining, storage.storedCopies());
        assertFalse(photoData.contains(photoB));
    }

    @Test
    @DisplayName("A-17, ADR-005: Foto B liegt auch in Album C; aus A entfernt, Fotodaten und Kopie bleiben")
    void keepsPhotoThatIsInAnotherAlbum() {
        Album albumC = new Album(AlbumId.newId(), new AlbumName("Album C"));
        albumC.addPhoto(photoData.findById(photoB).orElseThrow());
        repository.save(albumC);

        assertTrue(useCase.execute(albumA.id(), photoB).isOk());

        assertFalse(savedPhotoIds(albumA.id()).contains(photoB));
        assertTrue(savedPhotoIds(albumC.id()).contains(photoB));
        assertTrue(photoData.contains(photoB));
        assertTrue(storage.storedCopies().contains(photoB));
    }

    @Test
    @DisplayName("AK-10.1: ein anderes Album ist nicht betroffen")
    void leavesOtherAlbumsUntouched() {
        Album other = saveAlbum("Album C", 2, 10);

        useCase.execute(albumA.id(), photoB);

        assertEquals(idsOf(other), savedPhotoIds(other.id()));
        assertTrue(storage.storedCopies().containsAll(idsOf(other)));
    }

    @Test
    @DisplayName("AK-10.3: Kopie von B lässt sich nicht löschen; Foto ist trotzdem entfernt, Hinweis")
    void warnsWhenCopyCannotBeDeleted() {
        storage.failOnDeleteOf(photoB);

        Result<?> result = useCase.execute(albumA.id(), photoB);

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(result));
        assertEquals(2, savedPhotoIds(albumA.id()).size());
        assertFalse(savedPhotoIds(albumA.id()).contains(photoB));
        assertTrue(storage.storedCopies().contains(photoB));
    }

    @Test
    @DisplayName("AK-10.4: die übrig gebliebene Kopie von B ist nach dem nächsten Start weg; die übrigen bleiben")
    void leftoverCopyIsRemovedOnNextStart() {
        storage.failOnDeleteOf(photoB);
        useCase.execute(albumA.id(), photoB);

        storage.allowDeleteOf(photoB);
        Result<?> startUp = new CleanUpCopiesUseCase(repository, photoData, storage).execute();

        assertTrue(startUp.isOk());
        assertEquals(savedPhotoIds(albumA.id()), storage.storedCopies());
    }

    @Test
    @DisplayName("unbekannte Foto-Id: PHOTO_NOT_FOUND, nichts ändert sich")
    void unknownPhotoChangesNothing() {
        Result<?> result = useCase.execute(albumA.id(), PhotoId.newId());

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(result));
        assertEquals(idsOf(albumA), savedPhotoIds(albumA.id()));
        assertEquals(idsOf(albumA), storage.storedCopies());
    }

    @Test
    @DisplayName("unbekannte Album-Id: ALBUM_NOT_FOUND, nichts ändert sich")
    void unknownAlbumChangesNothing() {
        Result<?> result = useCase.execute(AlbumId.newId(), photoB);

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(result));
        assertEquals(idsOf(albumA), savedPhotoIds(albumA.id()));
        assertEquals(idsOf(albumA), storage.storedCopies());
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, Album hat weiter 3 Fotos und alle Kopien")
    void keepsEverythingWhenSaveFails() {
        repository.failOnSave();

        Result<?> result = useCase.execute(albumA.id(), photoB);

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(idsOf(albumA), savedPhotoIds(albumA.id()));
        assertEquals(idsOf(albumA), storage.storedCopies());
    }

    @Test
    @DisplayName("Album lässt sich nicht lesen: LOAD_FAILED, nichts ändert sich")
    void changesNothingWhenAlbumCannotBeRead() {
        repository.failOnFindById();

        Result<?> result = useCase.execute(albumA.id(), photoB);

        assertEquals(Reason.LOAD_FAILED, errorOf(result));
        assertEquals(idsOf(albumA), storage.storedCopies());
    }

    @Test
    @DisplayName("AK-10.5: Foto B mit Titel „Strand“ liegt auch in Album C; aus A entfernt, "
            + "C enthält es weiter mit Titel")
    void otherAlbumKeepsRemovedPhotoWithTitle() {
        Photo b = photoData.findById(photoB).orElseThrow();
        b.describe("Strand", "");
        photoData.save(b);
        Album albumC = new Album(AlbumId.newId(), new AlbumName("Album C"));
        albumC.addPhoto(b);
        repository.save(albumC);

        assertTrue(useCase.execute(albumA.id(), photoB).isOk());

        assertFalse(savedPhotoIds(albumA.id()).contains(photoB));
        assertTrue(savedPhotoIds(albumC.id()).contains(photoB));
        assertEquals("Strand", photoData.findById(photoB).orElseThrow().title());
    }

    @Test
    @DisplayName("Regression AK-10.1 mit A-17 und #172: eine andere Albumdatei ist defekt; Foto B wird entfernt, "
            + "Fotodaten und Kopie bleiben bis zum nächsten Start, Warnung")
    void keepsPhotoDataWhenAnotherAlbumFileIsUnreadable() {
        repository.addUnreadableAlbum();

        Result<?> result = useCase.execute(albumA.id(), photoB);

        assertEquals(Reason.IMAGE_DATA_NOT_FULLY_REMOVED, warningOf(result));
        assertFalse(savedPhotoIds(albumA.id()).contains(photoB));
        assertTrue(photoData.contains(photoB));
        assertTrue(storage.storedCopies().contains(photoB));
    }
}
