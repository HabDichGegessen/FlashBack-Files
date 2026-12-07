package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.RemoveTagUseCase;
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
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-10 Tag entfernen (FA-14), ohne Dateisystem (ADR-001). AK-14.3 und das Lesen des Albums stehen schon in
 * {@code PhotoTest} und {@code AssignTagUseCaseTest}; beide Use Cases laden das Album auf dieselbe Weise.
 */
class RemoveTagUseCaseTest {

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photos;
    private RemoveTagUseCase useCase;

    private AlbumId albumId;
    private PhotoId photoA;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photos = new InMemoryPhotoRepository();
        useCase = new RemoveTagUseCase(repository, photos);
    }

    private void givenPhotoA(String... tags) {
        Photo a = TestPhotos.jpeg(1);
        a = Photo.restore(a.id(), a.hash(), a.format(), a.sizeBytes(), "", "", List.of(tags));
        Album album = Album.restore(AlbumId.newId(), new AlbumName("Urlaub"), List.of(a.ref()));
        repository.save(album);
        photos.save(a);
        albumId = album.id();
        photoA = a.id();
    }

    private List<String> savedTags() {
        return photos.findById(photoA).orElseThrow().tags().stream().map(PhotoTag::value).toList();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-14.1: „Strand“ wird entfernt, „Sommer“ bleibt gespeichert")
    void removesTag() {
        givenPhotoA("Strand", "Sommer");

        assertTrue(useCase.execute(albumId, photoA, "Strand").isOk());
        assertEquals(List.of("Sommer"), savedTags());
    }

    @Test
    @DisplayName("AK-14.2: einziger Tag wird entfernt; Foto A hat keine Tags")
    void removesLastTag() {
        givenPhotoA("Strand");

        assertTrue(useCase.execute(albumId, photoA, "Strand").isOk());
        assertTrue(savedTags().isEmpty());
    }

    @Test
    @DisplayName("AK-14.4 (A-22): Tag, den das Foto nicht hat; ok, nichts ändert sich")
    void removingMissingTagChangesNothing() {
        givenPhotoA("Strand");

        assertTrue(useCase.execute(albumId, photoA, "Sommer").isOk());
        assertEquals(List.of("Strand"), savedTags());
    }

    @Test
    @DisplayName("unbekannte Foto-Id: PHOTO_NOT_FOUND")
    void unknownPhoto() {
        givenPhotoA("Strand");

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(useCase.execute(albumId, PhotoId.newId(), "Strand")));
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, „Strand“ bleibt")
    void keepsOldStateWhenSaveFails() {
        givenPhotoA("Strand");
        photos.failOnSave();

        assertEquals(Reason.SAVE_FAILED, errorOf(useCase.execute(albumId, photoA, "Strand")));
        assertEquals(List.of("Strand"), savedTags());
    }
}
