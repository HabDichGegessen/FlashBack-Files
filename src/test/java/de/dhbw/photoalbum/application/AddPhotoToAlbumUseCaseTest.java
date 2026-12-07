package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.AddPhotoToAlbumUseCase;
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

class AddPhotoToAlbumUseCaseTest {

    private InMemoryAlbumRepository albums;
    private InMemoryPhotoRepository photos;
    private AddPhotoToAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        albums = new InMemoryAlbumRepository();
        photos = new InMemoryPhotoRepository();
        useCase = new AddPhotoToAlbumUseCase(albums, photos);
    }

    private Album saveAlbum(String name, Photo... contents) {
        Album album = Album.restore(AlbumId.newId(), new AlbumName(name),
                java.util.Arrays.stream(contents).map(Photo::ref).toList());
        albums.save(album);
        return album;
    }

    private Photo savePhoto(Photo photo) {
        photos.save(photo);
        return photo;
    }

    private int count(Album album) {
        return albums.findById(album.id()).orElseThrow().photoCount();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-11.1 / AK-11.5: Foto mit Titel und Beschreibung in weiteres Album aufnehmen")
    void addsExistingPhotoWithoutCopyingItsData() {
        Photo photo = TestPhotos.jpeg(1);
        photo.describe("Strand", "Sommer");
        photo.assignTag(new PhotoTag("Urlaub"));
        Album source = saveAlbum("Album A", photo);
        Album target = saveAlbum("Album B", TestPhotos.jpeg(2), TestPhotos.jpeg(3));
        savePhoto(photo);

        assertTrue(useCase.execute(source.id(), target.id(), photo.id()).isOk());

        assertEquals(1, count(source));
        assertEquals(3, count(target));
        Photo stored = photos.findById(photo.id()).orElseThrow();
        assertEquals("Strand", stored.title());
        assertEquals("Sommer", stored.description());
        assertEquals(List.of("Urlaub"), stored.tags().stream().map(PhotoTag::value).toList());
        assertEquals(1, photos.size());
    }

    @Test
    @DisplayName("AK-11.2: 100. Foto wird in das Album aufgenommen")
    void acceptsOneHundredthPhoto() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        Album target = saveAlbum("Ziel", java.util.stream.IntStream.range(0, Album.MAX_PHOTOS - 1)
                .mapToObj(TestPhotos::jpeg).toArray(Photo[]::new));
        savePhoto(photo);

        assertTrue(useCase.execute(source.id(), target.id(), photo.id()).isOk());
        assertEquals(Album.MAX_PHOTOS, count(target));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-11.3: volles Album; ALBUM_FULL und keine Änderung")
    void rejectsFullAlbum() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        Album target = saveAlbum("Ziel", java.util.stream.IntStream.range(0, Album.MAX_PHOTOS)
                .mapToObj(TestPhotos::jpeg).toArray(Photo[]::new));
        savePhoto(photo);

        assertEquals(Reason.ALBUM_FULL, errorOf(useCase.execute(source.id(), target.id(), photo.id())));
        assertEquals(Album.MAX_PHOTOS, count(target));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-11.4: Foto ist bereits im Zielalbum; DUPLICATE_PHOTO und keine Änderung")
    void rejectsPhotoAlreadyInTarget() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        Album target = saveAlbum("Ziel", photo);
        savePhoto(photo);

        assertEquals(Reason.DUPLICATE_PHOTO, errorOf(useCase.execute(source.id(), target.id(), photo.id())));
        assertEquals(1, count(target));
    }

    @Test
    @Tag("fehler")
    @DisplayName("NFA-02: Speichern scheitert; SAVE_FAILED und Zielalbum unverändert")
    void keepsTargetUnchangedWhenSaveFails() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        Album target = saveAlbum("Ziel");
        savePhoto(photo);
        albums.failOnSave();

        assertEquals(Reason.SAVE_FAILED, errorOf(useCase.execute(source.id(), target.id(), photo.id())));
        assertEquals(0, count(target));
    }

    @Test
    @Tag("fehler")
    @DisplayName("Foto gehört nicht zum Quellalbum; PHOTO_NOT_FOUND")
    void rejectsPhotoNotInSourceAlbum() {
        Album source = saveAlbum("Quelle");
        Album target = saveAlbum("Ziel");

        assertEquals(Reason.PHOTO_NOT_FOUND,
                errorOf(useCase.execute(source.id(), target.id(), PhotoId.newId())));
        assertEquals(0, count(target));
    }

    @Test
    @Tag("fehler")
    @DisplayName("ALBUM_NOT_FOUND: Zielalbum existiert nicht; Quellalbum bleibt unverändert")
    void rejectsUnknownTargetAlbum() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        savePhoto(photo);

        assertEquals(Reason.ALBUM_NOT_FOUND,
                errorOf(useCase.execute(source.id(), AlbumId.newId(), photo.id())));
        assertEquals(1, count(source));
        assertEquals(1, photos.size());
    }

    @Test
    @Tag("fehler")
    @DisplayName("LOAD_FAILED: Quellalbum kann nicht geladen werden")
    void reportsLoadFailure() {
        Photo photo = TestPhotos.jpeg(1000);
        Album source = saveAlbum("Quelle", photo);
        Album target = saveAlbum("Ziel");
        savePhoto(photo);
        albums.failOnFindById();

        assertEquals(Reason.LOAD_FAILED,
                errorOf(useCase.execute(source.id(), target.id(), photo.id())));
    }
}
