package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.AlbumRepository;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.application.usecase.ShowAlbumUseCase;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;
import de.dhbw.photoalbum.domain.PhotoTag;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-02 Album anzeigen: Albenübersicht über {@code listAlbums} (FA-06, AK-06.1), Album öffnen über {@code openAlbum}
 * und Bilder einzeln über {@code readPhoto} (FA-07, A-08). Ohne Dateisystem (NFA-03, ADR-001).
 */
class ShowAlbumUseCaseTest {

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photoData;
    private FakePhotoStorage storage;
    private ShowAlbumUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photoData = new InMemoryPhotoRepository();
        storage = new FakePhotoStorage();
        useCase = new ShowAlbumUseCase(repository, photoData, storage);
    }

    private void saveAlbum(String name) {
        repository.save(new Album(AlbumId.newId(), new AlbumName(name)));
    }

    private Album saveAlbumWithPhotos(Photo... photos) {
        Album album = Album.restore(AlbumId.newId(), new AlbumName("Album A"),
                Stream.of(photos).map(Photo::ref).toList());
        repository.save(album);
        for (Photo photo : photos) {
            storage.storeCopy(photo, Path.of("original.jpg"));
            photoData.save(photo);
        }
        return album;
    }

    private static List<String> namesOf(Result<List<Album>> result) {
        assertTrue(result.isOk());
        return ((Result.Ok<List<Album>>) result).value().stream().map(album -> album.name().value()).toList();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    private static <T> T valueOf(Result<T> result) {
        assertTrue(result.isOk());
        return ((Result.Ok<T>) result).value();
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
    @DisplayName("A-16: Übersicht nach Namen sortiert, deutsche Sortierung, Groß- und Kleinschreibung egal")
    void listsAlbumsSortedByName() {
        saveAlbum("Zoo");
        saveAlbum("Bern");
        saveAlbum("berlin");
        saveAlbum("Öl");
        saveAlbum("alpen");
        saveAlbum("Äpfel");

        assertEquals(List.of("alpen", "Äpfel", "berlin", "Bern", "Öl", "Zoo"), namesOf(useCase.listAlbums()));
    }

    @Test
    @DisplayName("Lesen scheitert: LOAD_FAILED statt einer Liste")
    void reportsLoadFailure() {
        saveAlbum("Alpen");
        repository.failOnFindAll();

        Result<List<Album>> result = useCase.listAlbums();

        assertEquals(Reason.LOAD_FAILED, assertInstanceOf(Result.Error.class, result).reason());
    }

    @Test
    @DisplayName("AK-07.1: Album A mit 3 Fotos öffnen; alle 3 Fotos werden angezeigt")
    void opensAlbumWithAllPhotos() {
        Photo a = TestPhotos.jpeg(1);
        Photo b = TestPhotos.jpeg(2);
        Photo c = TestPhotos.jpeg(3);
        Album album = saveAlbumWithPhotos(a, b, c);

        Album opened = valueOf(useCase.openAlbum(album.id()));

        assertEquals(3, opened.photoCount());
        for (PhotoRef photo : opened.photos()) {
            assertArrayEquals(storage.contentOf(photo.id()), valueOf(useCase.readPhoto(album.id(), photo.id())));
        }
    }

    @Test
    @DisplayName("AK-07.2: ein Foto ist nicht lesbar; Album ist geöffnet, 2 Fotos werden angezeigt, beim dritten ein Hinweis")
    void unreadablePhotoGetsHint() {
        Photo a = TestPhotos.jpeg(1);
        Photo b = TestPhotos.jpeg(2);
        Photo broken = TestPhotos.jpeg(3);
        Album album = saveAlbumWithPhotos(a, b, broken);
        storage.makeUnreadable(broken.id());

        Album opened = valueOf(useCase.openAlbum(album.id()));

        assertEquals(3, opened.photoCount());
        assertTrue(useCase.readPhoto(album.id(), a.id()).isOk());
        assertTrue(useCase.readPhoto(album.id(), b.id()).isOk());
        assertEquals(Reason.PHOTO_UNREADABLE, errorOf(useCase.readPhoto(album.id(), broken.id())));
    }

    @Test
    @DisplayName("openAlbum: unbekanntes Album ergibt ALBUM_NOT_FOUND")
    void openUnknownAlbum() {
        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(useCase.openAlbum(AlbumId.newId())));
    }

    @Test
    @DisplayName("openAlbum: Album lässt sich nicht lesen, LOAD_FAILED")
    void openAlbumReportsLoadFailure() {
        ShowAlbumUseCase withBrokenRepository = new ShowAlbumUseCase(new UnreadableRepository(), photoData,
                storage);

        assertEquals(Reason.LOAD_FAILED, errorOf(withBrokenRepository.openAlbum(AlbumId.newId())));
    }

    @Test
    @DisplayName("readPhoto: unbekanntes Album ergibt ALBUM_NOT_FOUND")
    void readPhotoOfUnknownAlbum() {
        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(useCase.readPhoto(AlbumId.newId(), PhotoId.newId())));
    }

    @Test
    @DisplayName("readPhoto: Album lässt sich nicht lesen, LOAD_FAILED statt Exception (ADR-003)")
    void readPhotoReportsLoadFailure() {
        Photo photo = TestPhotos.jpeg(1);
        Album album = saveAlbumWithPhotos(photo);
        repository.failOnFindById();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.readPhoto(album.id(), photo.id())));
    }

    @Test
    @DisplayName("readPhoto: Foto gehört nicht zum Album, PHOTO_NOT_FOUND")
    void readPhotoNotInAlbum() {
        Album album = saveAlbumWithPhotos(TestPhotos.jpeg(1));

        assertEquals(Reason.PHOTO_NOT_FOUND, errorOf(useCase.readPhoto(album.id(), PhotoId.newId())));
    }


    @Test
    @DisplayName("ADR-005: photosOf liefert die Fotos in der Reihenfolge des Albums, mit Titel aus den Fotodaten")
    void photosOfReturnsPhotoDataInAlbumOrder() {
        Photo a = Photo.restore(PhotoId.newId(), TestPhotos.hash(1), ImageFormat.JPEG, 1_000, "Strand", "");
        Photo b = TestPhotos.jpeg(2);
        Album album = saveAlbumWithPhotos(b, a);

        List<Photo> photos = valueOf(useCase.photosOf(album.id()));

        assertEquals(List.of(b.id(), a.id()), photos.stream().map(Photo::id).toList());
        assertEquals("Strand", photos.get(1).title());
    }

    @Test
    @DisplayName("photosOf: Fotodaten eines Fotos fehlen; die übrigen erscheinen (A-08)")
    void photosOfSkipsMissingPhotoData() {
        Photo a = TestPhotos.jpeg(1);
        Photo missing = TestPhotos.jpeg(2);
        Album album = saveAlbumWithPhotos(a, missing);
        photoData.delete(missing.id());

        assertEquals(List.of(a.id()), valueOf(useCase.photosOf(album.id())).stream().map(Photo::id).toList());
        assertEquals(Reason.PHOTO_UNREADABLE, errorOf(useCase.readPhoto(album.id(), missing.id())));
    }

    @Test
    @DisplayName("photosOf: Fotodaten lassen sich nicht lesen, LOAD_FAILED")
    void photosOfReportsLoadFailure() {
        Album album = saveAlbumWithPhotos(TestPhotos.jpeg(1));
        photoData.failOnRead();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.photosOf(album.id())));
    }

    @Test
    @DisplayName("AK-15.1 / AK-15.3 / AK-15.4: filtert nur dieses Album, ohne Unterschied bei Groß-/Kleinschreibung")
    void filtersAlbumPhotosByTagIgnoringCase() {
        Photo beach = Photo.restore(TestPhotos.jpeg(1).id(), TestPhotos.hash(1), ImageFormat.JPEG, 1_000,
                "", "", List.of("Strand"));
        Photo lowercaseBeach = Photo.restore(TestPhotos.jpeg(2).id(), TestPhotos.hash(2), ImageFormat.JPEG, 1_000,
                "", "", List.of("strand"));
        Photo mountain = Photo.restore(TestPhotos.jpeg(3).id(), TestPhotos.hash(3), ImageFormat.JPEG, 1_000,
                "", "", List.of("Berg"));
        Album album = saveAlbumWithPhotos(beach, lowercaseBeach, mountain);
        Album otherAlbum = Album.restore(AlbumId.newId(), new AlbumName("Album B"), List.of(
                Photo.restore(TestPhotos.jpeg(4).id(), TestPhotos.hash(4), ImageFormat.JPEG, 1_000,
                        "", "", List.of("Strand")).ref()));
        repository.save(otherAlbum);

        List<Photo> matches = valueOf(useCase.photosWithTag(album.id(), new PhotoTag("STRAND")));

        assertEquals(List.of(beach.id(), lowercaseBeach.id()), matches.stream().map(Photo::id).toList());
    }

    @Test
    @DisplayName("AK-15.2: alle 3 Fotos haben den Tag – alle 3 sind Treffer")
    void filterMatchesAllPhotosWhenAllHaveTheTag() {
        Photo first = Photo.restore(TestPhotos.jpeg(1).id(), TestPhotos.hash(1), ImageFormat.JPEG, 1_000,
                "", "", List.of("Strand"));
        Photo second = Photo.restore(TestPhotos.jpeg(2).id(), TestPhotos.hash(2), ImageFormat.JPEG, 1_000,
                "", "", List.of("Strand", "Berg"));
        Photo third = Photo.restore(TestPhotos.jpeg(3).id(), TestPhotos.hash(3), ImageFormat.JPEG, 1_000,
                "", "", List.of("Strand"));
        Album album = saveAlbumWithPhotos(first, second, third);

        List<Photo> matches = valueOf(useCase.photosWithTag(album.id(), new PhotoTag("Strand")));

        assertEquals(List.of(first.id(), second.id(), third.id()), matches.stream().map(Photo::id).toList());
    }

    @Test
    @DisplayName("AK-15.5: tagsOf liefert nur einmalige Tags des geöffneten Albums")
    void tagsOfReturnsUniqueTagsFromOpenedAlbum() {
        Photo beach = Photo.restore(TestPhotos.jpeg(1).id(), TestPhotos.hash(1), ImageFormat.JPEG, 1_000,
                "", "", List.of("Strand"));
        Photo lowercaseBeach = Photo.restore(TestPhotos.jpeg(4).id(), TestPhotos.hash(4), ImageFormat.JPEG, 1_000,
                "", "", List.of("strand"));
        Photo mountain = Photo.restore(TestPhotos.jpeg(3).id(), TestPhotos.hash(3), ImageFormat.JPEG, 1_000,
                "", "", List.of("Berg"));
        Album album = saveAlbumWithPhotos(beach, lowercaseBeach, mountain);
        Photo other = Photo.restore(TestPhotos.jpeg(2).id(), TestPhotos.hash(2), ImageFormat.JPEG, 1_000,
                "", "", List.of("Ski"));
        Album otherAlbum = Album.restore(AlbumId.newId(), new AlbumName("Album B"), List.of(other.ref()));
        repository.save(otherAlbum);
        photoData.save(other);

        List<PhotoTag> tags = valueOf(useCase.tagsOf(album.id()));

        assertEquals(List.of(new PhotoTag("Strand"), new PhotoTag("Berg")), tags);
    }

    @Test
    @DisplayName("AK-15.5: tagsOf meldet LOAD_FAILED, wenn Fotodaten nicht gelesen werden können")
    void tagsOfReportsLoadFailure() {
        Album album = saveAlbumWithPhotos(TestPhotos.jpeg(1));
        photoData.failOnRead();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.tagsOf(album.id())));
    }

    @Test
    @DisplayName("tagsOf: unbekanntes Album ergibt ALBUM_NOT_FOUND")
    void tagsOfUnknownAlbum() {
        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(useCase.tagsOf(AlbumId.newId())));
    }

    /** Repository, dessen Alben sich nicht lesen lassen. */
    private static final class UnreadableRepository implements AlbumRepository {

        @Override
        public void save(Album album) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Album> findById(AlbumId id) {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public List<Album> findAll() {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public boolean hasUnreadableAlbums() {
            throw new StorageException("simulated: cannot read", null);
        }

        @Override
        public void delete(AlbumId id) {
            throw new UnsupportedOperationException();
        }
    }
}
