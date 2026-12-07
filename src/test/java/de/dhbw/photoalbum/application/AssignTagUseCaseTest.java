package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.AssignTagUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoTag;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-10 Tag zuweisen (FA-13), ohne Dateisystem (ADR-001). Die Regeln selbst stehen in {@code PhotoTagTest} und
 * {@code PhotoTest}; hier wird geprüft, dass der Use Case speichert, den Grund aus dem {@link Result} meldet und bei
 * jedem Fehler das Foto unverändert lässt (NFA-02, ADR-003).
 */
class AssignTagUseCaseTest {

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photos;
    private AssignTagUseCase useCase;

    private AlbumId albumId;
    private PhotoId photoA;
    private PhotoId photoB;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photos = new InMemoryPhotoRepository();
        useCase = new AssignTagUseCase(repository, photos);
    }

    /** Album mit Foto A (Tags je nach Test) und Foto B ohne Tags. */
    private void givenPhotoA(String... tags) {
        Photo a = TestPhotos.jpeg(1);
        a = Photo.restore(a.id(), a.hash(), a.format(), a.sizeBytes(), "", "", List.of(tags));
        Photo b = TestPhotos.jpeg(2);
        Album album = Album.restore(AlbumId.newId(), new AlbumName("Urlaub"), List.of(a.ref(), b.ref()));
        repository.save(album);
        photos.save(a);
        photos.save(b);
        albumId = album.id();
        photoA = a.id();
        photoB = b.id();
    }

    private List<String> savedTags(PhotoId id) {
        return photos.findById(id).orElseThrow().tags().stream().map(PhotoTag::value).toList();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-13.1: Foto A ohne Tags bekommt „Strand“; der Tag ist gespeichert")
    void storesTag() {
        givenPhotoA();

        Result<?> result = useCase.execute(albumId, photoA, "Strand");

        assertTrue(result.isOk());
        assertEquals(List.of("Strand"), savedTags(photoA));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.3: sechster Tag; TOO_MANY_TAGS, Foto A hat weiter 5 Tags")
    void rejectsSixthTag() {
        givenPhotoA("a", "b", "c", "d", "e");

        assertEquals(Reason.TOO_MANY_TAGS, errorOf(useCase.execute(albumId, photoA, "f")));
        assertEquals(List.of("a", "b", "c", "d", "e"), savedTags(photoA));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.6: Tag mit 21 Zeichen; TAG_TOO_LONG, Foto A hat weiter keine Tags")
    void rejectsTooLongTag() {
        givenPhotoA();

        assertEquals(Reason.TAG_TOO_LONG, errorOf(useCase.execute(albumId, photoA, "t".repeat(PhotoTag.MAX_LENGTH + 1))));
        assertTrue(savedTags(photoA).isEmpty());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.7: leerer Tag; TAG_EMPTY, Foto A hat weiter keine Tags")
    void rejectsEmptyTag() {
        givenPhotoA();

        assertEquals(Reason.TAG_EMPTY, errorOf(useCase.execute(albumId, photoA, "")));
        assertTrue(savedTags(photoA).isEmpty());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.8: „strand“ bei vorhandenem „Strand“; DUPLICATE_TAG, nur „Strand“ bleibt")
    void rejectsDuplicateIgnoringCase() {
        givenPhotoA("Strand");

        assertEquals(Reason.DUPLICATE_TAG, errorOf(useCase.execute(albumId, photoA, "strand")));
        assertEquals(List.of("Strand"), savedTags(photoA));
    }

    @Test
    @DisplayName("AK-13.9: Foto B bekommt „Strand“; Foto A bleibt unverändert")
    void otherPhotoUntouched() {
        givenPhotoA("Strand");

        assertTrue(useCase.execute(albumId, photoB, "Strand").isOk());
        assertEquals(List.of("Strand"), savedTags(photoB));
        assertEquals(List.of("Strand"), savedTags(photoA));
    }

    @Test
    @DisplayName("unbekannte Foto-Id: PHOTO_NOT_FOUND")
    void unknownPhoto() {
        givenPhotoA();

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(useCase.execute(albumId, PhotoId.newId(), "Strand")));
    }

    @Test
    @DisplayName("unbekannte Album-Id: ALBUM_NOT_FOUND")
    void unknownAlbum() {
        givenPhotoA();

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(useCase.execute(AlbumId.newId(), photoA, "Strand")));
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, Foto A hat weiter keine Tags")
    void keepsOldStateWhenSaveFails() {
        givenPhotoA();
        photos.failOnSave();

        assertEquals(Reason.SAVE_FAILED, errorOf(useCase.execute(albumId, photoA, "Strand")));
        assertTrue(savedTags(photoA).isEmpty());
    }

    @Test
    @DisplayName("Album lässt sich nicht lesen: LOAD_FAILED")
    void albumCannotBeRead() {
        givenPhotoA();
        repository.failOnFindById();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.execute(albumId, photoA, "Strand")));
    }

    @Test
    @DisplayName("AK-13.14: Foto A liegt in Album A und Album B; „Strand“ in Album A zugewiesen, hängt auch in Album B")
    void tagIsSharedBetweenAlbums() {
        givenPhotoA();
        Album albumB = new Album(AlbumId.newId(), new AlbumName("Album B"));
        albumB.addPhoto(photos.findById(photoA).orElseThrow());
        repository.save(albumB);

        assertTrue(useCase.execute(albumId, photoA, "Strand").isOk());

        assertTrue(repository.findById(albumB.id()).orElseThrow().contains(photoA));
        assertEquals(List.of("Strand"), savedTags(photoA));
    }
}
