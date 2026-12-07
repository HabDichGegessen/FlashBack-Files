package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.DescribePhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-07 Foto beschreiben (FA-05), ohne Dateisystem (NFA-03, ADR-001). Die Längenregeln selbst stehen in
 * {@code PhotoTest}; hier wird geprüft, dass der Use Case speichert und bei jedem Fehler den alten Stand behält
 * (UC-07 4a/4b, NFA-02). Abbrechen (UC-07 3a) ist Sache der Oberfläche: Der Use Case wird dann nicht aufgerufen.
 */
class DescribePhotoUseCaseTest {

    private static final String TITLE_100 = "t".repeat(Photo.MAX_TITLE_LENGTH);
    private static final String TITLE_101 = "t".repeat(Photo.MAX_TITLE_LENGTH + 1);
    private static final String DESCRIPTION_500 = "d".repeat(Photo.MAX_DESCRIPTION_LENGTH);
    private static final String DESCRIPTION_501 = "d".repeat(Photo.MAX_DESCRIPTION_LENGTH + 1);

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photos;
    private DescribePhotoUseCase useCase;

    /** Album mit Foto A (Titel und Beschreibung je nach Test) und einem zweiten Foto B. */
    private AlbumId albumId;
    private PhotoId photoA;
    private PhotoId photoB;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photos = new InMemoryPhotoRepository();
        useCase = new DescribePhotoUseCase(repository, photos);
    }

    private void givenPhotoA(String title, String description) {
        Photo a = TestPhotos.jpeg(1);
        a = Photo.restore(a.id(), a.hash(), a.format(), a.sizeBytes(), title, description);
        Photo b = Photo.restore(PhotoId.newId(), TestPhotos.hash(2), a.format(), a.sizeBytes(), "Berge", "Wandern");
        Album album = Album.restore(AlbumId.newId(), new AlbumName("Urlaub"), List.of(a.ref(), b.ref()));
        repository.save(album);
        photos.save(a);
        photos.save(b);
        albumId = album.id();
        photoA = a.id();
        photoB = b.id();
    }

    private Photo saved(PhotoId id) {
        return photos.findById(id).orElseThrow();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-05.1: Foto A ohne Titel bekommt den Titel „Strand“; er ist gespeichert")
    void storesTitle() {
        givenPhotoA("", "");

        Result<?> result = useCase.execute(albumId, photoA, "Strand", "");

        assertTrue(result.isOk());
        assertEquals("Strand", saved(photoA).title());
    }

    @Test
    @DisplayName("AK-05.2: Titel mit genau 100 Zeichen ersetzt „Alt“")
    void acceptsTitleWithMaxLength() {
        givenPhotoA("Alt", "");

        assertTrue(useCase.execute(albumId, photoA, TITLE_100, "").isOk());
        assertEquals(TITLE_100, saved(photoA).title());
    }

    @Test
    @DisplayName("AK-05.3: Titel mit 101 Zeichen wird abgelehnt; Titel bleibt „Alt“")
    void rejectsTooLongTitle() {
        givenPhotoA("Alt", "");

        Result<?> result = useCase.execute(albumId, photoA, TITLE_101, "");

        assertEquals(Reason.TITLE_TOO_LONG, errorOf(result));
        assertEquals("Alt", saved(photoA).title());
    }

    @Test
    @DisplayName("AK-05.4: Titel und Beschreibung „Alt“ werden komplett gelöscht; Foto hat weder Titel noch Beschreibung")
    void clearsTitleAndDescription() {
        givenPhotoA("Alt", "Alt");

        assertTrue(useCase.execute(albumId, photoA, "", "").isOk());
        assertEquals("", saved(photoA).title());
        assertEquals("", saved(photoA).description());
    }

    @Test
    @DisplayName("AK-05.5: Beschreibung mit genau 500 Zeichen wird gespeichert; Titel bleibt leer")
    void acceptsDescriptionWithMaxLength() {
        givenPhotoA("", "");

        assertTrue(useCase.execute(albumId, photoA, "", DESCRIPTION_500).isOk());
        assertEquals(DESCRIPTION_500, saved(photoA).description());
        assertEquals("", saved(photoA).title());
    }

    @Test
    @DisplayName("AK-05.6: Beschreibung mit 501 Zeichen wird abgelehnt; Beschreibung bleibt „Alt“")
    void rejectsTooLongDescription() {
        givenPhotoA("", "Alt");

        Result<?> result = useCase.execute(albumId, photoA, "", DESCRIPTION_501);

        assertEquals(Reason.DESCRIPTION_TOO_LONG, errorOf(result));
        assertEquals("Alt", saved(photoA).description());
    }

    @Test
    @DisplayName("NFA-02: gültiger Titel, zu lange Beschreibung; auch der Titel bleibt „Alt“")
    void keepsValidTitleWhenDescriptionIsRejected() {
        givenPhotoA("Alt", "Alt");

        Result<?> result = useCase.execute(albumId, photoA, "Neu", DESCRIPTION_501);

        assertEquals(Reason.DESCRIPTION_TOO_LONG, errorOf(result));
        assertEquals("Alt", saved(photoA).title());
        assertEquals("Alt", saved(photoA).description());
    }

    @Test
    @DisplayName("nur Foto A wird geändert; Foto B im selben Album bleibt unverändert")
    void leavesOtherPhotoUntouched() {
        givenPhotoA("", "");

        useCase.execute(albumId, photoA, "Strand", "Sonnenuntergang");

        assertEquals("Berge", saved(photoB).title());
        assertEquals("Wandern", saved(photoB).description());
    }

    @Test
    @DisplayName("unbekannte Foto-Id: PHOTO_NOT_FOUND")
    void unknownPhoto() {
        givenPhotoA("Alt", "Alt");

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(useCase.execute(albumId, PhotoId.newId(), "Neu", "")));
    }

    @Test
    @DisplayName("unbekannte Album-Id: ALBUM_NOT_FOUND")
    void unknownAlbum() {
        givenPhotoA("Alt", "Alt");

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(useCase.execute(AlbumId.newId(), photoA, "Neu", "")));
    }

    @Test
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED, Titel und Beschreibung bleiben „Alt“")
    void keepsOldValuesWhenSaveFails() {
        givenPhotoA("Alt", "Alt");
        photos.failOnSave();

        Result<?> result = useCase.execute(albumId, photoA, "Neu", "Neu");

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals("Alt", saved(photoA).title());
        assertEquals("Alt", saved(photoA).description());
    }

    @Test
    @DisplayName("Album lässt sich nicht lesen: LOAD_FAILED")
    void albumCannotBeRead() {
        givenPhotoA("Alt", "Alt");
        repository.failOnFindById();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.execute(albumId, photoA, "Neu", "")));
    }

    @Test
    @DisplayName("AK-05.7 (ADR-005): Foto A liegt auch in einem zweiten Album; der neue Titel gilt dort ebenso")
    void titleIsSharedBetweenAlbums() {
        givenPhotoA("Alt", "");
        Album second = new Album(AlbumId.newId(), new AlbumName("Best of"));
        second.addPhoto(saved(photoA));
        repository.save(second);

        assertTrue(useCase.execute(second.id(), photoA, "Strand", "").isOk());
        assertEquals("Strand", saved(photoA).title());
    }

    @Test
    @DisplayName("P-03: Foto aus einem anderen Album: PHOTO_NOT_FOUND, Titel bleibt")
    void photoOfOtherAlbum() {
        givenPhotoA("Alt", "");
        Album other = new Album(AlbumId.newId(), new AlbumName("Leer"));
        repository.save(other);

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(useCase.execute(other.id(), photoA, "Neu", "")));
        assertEquals("Alt", saved(photoA).title());
    }

    @Test
    @DisplayName("Fotodaten lassen sich nicht lesen: LOAD_FAILED")
    void photoCannotBeRead() {
        givenPhotoA("Alt", "");
        photos.failOnRead();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.execute(albumId, photoA, "Neu", "")));
    }
}
