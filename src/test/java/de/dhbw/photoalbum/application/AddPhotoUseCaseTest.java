package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.Reason;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.TestPhotos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den Ablauf aus dem Sequenzdiagramm „Foto hinzufügen“, ohne Dateisystem (NFA-03, ADR-001). */
class AddPhotoUseCaseTest {

    private static final long FIFTY_MB = 50L * 1024 * 1024;

    private static final Path STRAND = Path.of("strand.jpg");
    private static final Path STRAND_KOPIE = Path.of("strand_kopie.jpg");
    private static final Path KEIN_BILD = Path.of("notizen.txt");
    private static final Path PDF_60_MB = Path.of("bericht.pdf");
    private static final Path PNG_50_MB = Path.of("panorama.png");
    private static final Path PNG_ZU_GROSS = Path.of("riesig.png");
    private static final Path NEU = Path.of("neu.png");
    private static final Path ERSTES_FOTO = Path.of("erstes.jpg");

    private InMemoryAlbumRepository repository;
    private InMemoryPhotoRepository photos;
    private FakePhotoStorage storage;
    private AddPhotoUseCase useCase;
    private AlbumId albumId;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAlbumRepository();
        photos = new InMemoryPhotoRepository();
        storage = new FakePhotoStorage();
        FakeImageInspector inspector = new FakeImageInspector()
                .with(STRAND, ImageFormat.JPEG, 3_000_000, TestPhotos.hash(1001))
                .with(STRAND_KOPIE, ImageFormat.JPEG, 3_000_000, TestPhotos.hash(1001))
                .with(KEIN_BILD, ImageFormat.UNKNOWN, 50_000, TestPhotos.hash(2002))
                .with(PDF_60_MB, ImageFormat.UNKNOWN, 60L * 1024 * 1024, TestPhotos.hash(2003))
                .with(PNG_50_MB, ImageFormat.PNG, FIFTY_MB, TestPhotos.hash(2004))
                .with(PNG_ZU_GROSS, ImageFormat.PNG, FIFTY_MB + 1, TestPhotos.hash(2005))
                .with(NEU, ImageFormat.PNG, 200_000, TestPhotos.hash(3003))
                .with(ERSTES_FOTO, ImageFormat.JPEG, 3_000_000, TestPhotos.hash(1));
        useCase = new AddPhotoUseCase(repository, photos, inspector, storage);

        Album album = TestPhotos.albumWith(2);
        albumId = album.id();
        repository.save(album);
    }

    private int savedPhotoCount(AlbumId id) {
        return repository.findById(id).orElseThrow().photoCount();
    }

    private static Reason errorOf(Result<?> result) {
        return assertInstanceOf(Result.Error.class, result).reason();
    }

    @Test
    @DisplayName("AK-02.1 / AK-03.1: gültiges JPEG wird gespeichert und als Kopie abgelegt")
    void addsValidPhoto() {
        Result<?> result = useCase.execute(albumId, STRAND);

        assertTrue(result.isOk());
        assertEquals(3, savedPhotoCount(albumId));
        assertEquals(1, storage.storedCopies().size());
    }

    @Test
    @DisplayName("AK-02.2: Datei, die kein Bild ist, wird abgelehnt; Album unverändert")
    void rejectsUnsupportedFormat() {
        Result<?> result = useCase.execute(albumId, KEIN_BILD);

        assertEquals(Reason.FORMAT_NOT_SUPPORTED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("AK-02.3: nicht lesbare Datei wird abgelehnt; Album unverändert")
    void rejectsUnreadableFile() {
        Result<?> result = useCase.execute(albumId, Path.of("gibt-es-nicht.jpg"));

        assertEquals(Reason.FILE_UNREADABLE, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("AK-02.5: PNG mit genau 50 MB wird hinzugefügt")
    void acceptsExactlyFiftyMegabytes() {
        assertTrue(useCase.execute(albumId, PNG_50_MB).isOk());
        assertEquals(3, savedPhotoCount(albumId));
    }

    @Test
    @DisplayName("AK-02.6: PNG mit 50 MB + 1 Byte wird abgelehnt; Album unverändert")
    void rejectsOneByteOverFiftyMegabytes() {
        Result<?> result = useCase.execute(albumId, PNG_ZU_GROSS);

        assertEquals(Reason.FILE_TOO_LARGE, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
    }

    @Test
    @DisplayName("AK-02.8 (A-13): PDF mit 60 MB – nur der Hinweis auf das Format")
    void reportsFormatBeforeSize() {
        Result<?> result = useCase.execute(albumId, PDF_60_MB);

        assertEquals(Reason.FORMAT_NOT_SUPPORTED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
    }

    @Test
    @DisplayName("AK-03.4: inhaltsgleiche Datei mit anderem Namen wird abgelehnt; Anzahl unverändert")
    void rejectsDuplicateWithOtherFileName() {
        useCase.execute(albumId, STRAND);

        Result<?> result = useCase.execute(albumId, STRAND_KOPIE);

        assertEquals(Reason.DUPLICATE_PHOTO, errorOf(result));
        assertEquals(3, savedPhotoCount(albumId));
        assertEquals(1, storage.storedCopies().size());
    }

    @Test
    @DisplayName("AK-03.3, A-18: gleicher Inhalt in einem anderen Album übernimmt das vorhandene Foto, "
            + "keine zweite Kopie")
    void reusesSamePhotoInOtherAlbum() {
        PhotoId first = (PhotoId) assertInstanceOf(Result.Ok.class, useCase.execute(albumId, STRAND)).value();
        Album other = new Album(AlbumId.newId(), new AlbumName("Best of"));
        repository.save(other);

        Result<?> result = useCase.execute(other.id(), STRAND_KOPIE);

        assertEquals(first, assertInstanceOf(Result.Ok.class, result).value());
        assertTrue(repository.findById(other.id()).orElseThrow().contains(first));
        assertEquals(1, storage.storedCopies().size());
        assertEquals(1, photos.size());
    }

    @Test
    @DisplayName("A-18: zwei Fotos mit gleichem Inhalt (nach der Migration); übernommen wird die kleinste PhotoId")
    void reusesPhotoWithSmallestId() {
        Photo higher = new Photo(PhotoId.of("ffffffff-0000-4000-8000-000000000000"), TestPhotos.hash(3003),
                ImageFormat.PNG, 200_000);
        Photo lower = new Photo(PhotoId.of("00000000-0000-4000-8000-000000000000"), TestPhotos.hash(3003),
                ImageFormat.PNG, 200_000);
        photos.save(higher);
        photos.save(lower);

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(lower.id(), assertInstanceOf(Result.Ok.class, result).value());
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("NFA-02: Speichern der Fotodatei scheitert – Album unverändert, keine Bildkopie übrig")
    void photoSaveFailureLeavesNoTrace() {
        photos.failOnSave();

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("Fotodaten lassen sich nicht lesen: LOAD_FAILED, nichts gespeichert")
    void photosCannotBeRead() {
        photos.failOnRead();

        assertEquals(Reason.LOAD_FAILED, errorOf(useCase.execute(albumId, NEU)));
        assertEquals(2, savedPhotoCount(albumId));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("AK-04.2: das 100. Foto wird noch angenommen")
    void acceptsHundredthPhoto() {
        Album almostFull = TestPhotos.albumWith(99);
        repository.save(almostFull);

        assertTrue(useCase.execute(almostFull.id(), NEU).isOk());
        assertEquals(100, savedPhotoCount(almostFull.id()));
    }

    @Test
    @DisplayName("AK-04.3: volles Album lehnt ab; es bleibt bei 100, keine Kopie")
    void rejectsWhenAlbumIsFull() {
        Album full = TestPhotos.albumWith(100);
        repository.save(full);

        Result<?> result = useCase.execute(full.id(), NEU);

        assertEquals(Reason.ALBUM_FULL, errorOf(result));
        assertEquals(100, savedPhotoCount(full.id()));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("A-13: volles Album und Duplikat – nur das Duplikat wird gemeldet")
    void reportsDuplicateBeforeFullAlbum() {
        Album full = TestPhotos.albumWith(100);
        repository.save(full);

        Result<?> result = useCase.execute(full.id(), ERSTES_FOTO);

        assertEquals(Reason.DUPLICATE_PHOTO, errorOf(result));
    }

    @Test
    @DisplayName("AK-NFA-02.1: Speichern scheitert – Album unverändert, keine neue Bildkopie")
    void saveFailureLeavesNoTrace() {
        repository.failOnSave();

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
        assertTrue(storage.storedCopies().isEmpty());
        assertEquals(0, photos.size());
    }

    @Test
    @DisplayName("NFA-02, ADR-002: Speichern scheitert, Kopie lässt sich nicht löschen – SAVE_FAILED, "
            + "Album unverändert, Kopie bleibt bis zum Abgleich")
    void saveFailureWithUndeletableCopy() {
        repository.failOnSave();
        storage.failOnAnyDelete();

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
        // Die Kopie bleibt liegen; der Abgleich beim nächsten Start entfernt sie (ADR-002).
        assertEquals(1, storage.storedCopies().size());
    }

    @Test
    @DisplayName("NFA-02: Ablegen der Kopie scheitert – Album unverändert")
    void storeCopyFailureLeavesAlbumUnchanged() {
        storage.failOnStore();

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(Reason.SAVE_FAILED, errorOf(result));
        assertEquals(2, savedPhotoCount(albumId));
    }

    @Test
    @DisplayName("Album existiert nicht mehr")
    void unknownAlbum() {
        Result<?> result = useCase.execute(AlbumId.newId(), NEU);

        assertEquals(Reason.ALBUM_NOT_FOUND, errorOf(result));
    }

    @Test
    @DisplayName("Album lässt sich nicht lesen: LOAD_FAILED statt Exception, keine Kopie abgelegt (ADR-003)")
    void albumCannotBeRead() {
        repository.failOnFindById();

        Result<?> result = useCase.execute(albumId, NEU);

        assertEquals(Reason.LOAD_FAILED, errorOf(result));
        assertTrue(storage.storedCopies().isEmpty());
    }

    @Test
    @DisplayName("NFA-03: Meldungen enthalten die Grenzwerte aus der Domäne")
    void messagesUseDomainLimits() {
        assertEquals("Die Datei ist größer als 50 MB.", Reason.FILE_TOO_LARGE.message());
        assertEquals("Der Albumname darf nicht leer sein.", Reason.ALBUM_NAME_EMPTY.message());
    }

    @Test
    @DisplayName("AK-03.5 (A-18): Foto X mit Titel „Strand“ liegt in Album A; dieselbe Datei in Album B – "
            + "B enthält Foto X mit Titel, die Bilddatei liegt genau einmal")
    void reusedPhotoKeepsItsTitle() {
        PhotoId x = (PhotoId) assertInstanceOf(Result.Ok.class, useCase.execute(albumId, STRAND)).value();
        Photo photoX = photos.findById(x).orElseThrow();
        photoX.describe("Strand", "");
        photos.save(photoX);
        Album albumB = new Album(AlbumId.newId(), new AlbumName("Album B"));
        repository.save(albumB);

        assertTrue(useCase.execute(albumB.id(), STRAND_KOPIE).isOk());

        assertTrue(repository.findById(albumB.id()).orElseThrow().contains(x));
        assertEquals("Strand", photos.findById(x).orElseThrow().title());
        assertEquals(Set.of(x), storage.storedCopies());
    }
}
