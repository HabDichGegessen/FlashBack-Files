package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static de.dhbw.photoalbum.domain.TestPhotos.albumWith;
import static de.dhbw.photoalbum.domain.TestPhotos.hash;
import static de.dhbw.photoalbum.domain.TestPhotos.jpeg;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlbumTest {

    @Test
    @DisplayName("AK-04.1: Foto wird hinzugefügt und hinten angehängt")
    void addsPhotoAtTheEnd() {
        Album album = albumWith(2);
        Photo third = jpeg(3);

        album.addPhoto(third);

        assertEquals(3, album.photoCount());
        assertEquals(third.id(), album.photos().get(2).id());
    }

    @Test
    @DisplayName("AK-03.2 / AK-03.4: inhaltsgleiches Foto wird abgelehnt, Album unverändert")
    void rejectsDuplicateContent() {
        Album album = albumWith(2);
        Photo sameContentAsFirst = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 3_000_000);

        assertThrows(DuplicatePhotoException.class, () -> album.addPhoto(sameContentAsFirst));
        assertEquals(2, album.photoCount());
    }

    @Test
    @DisplayName("AK-03.3: gleicher Inhalt in einem anderen Album ist erlaubt")
    void allowsSameContentInOtherAlbum() {
        Album urlaub = albumWith(1);
        Album bestOf = new Album(AlbumId.newId(), new AlbumName("Best of"));

        bestOf.addPhoto(new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 3_000_000));

        assertEquals(1, urlaub.photoCount());
        assertEquals(1, bestOf.photoCount());
    }

    @Test
    @DisplayName("AK-04.2: das 100. Foto wird noch angenommen")
    void acceptsHundredthPhoto() {
        Album album = albumWith(99);

        album.addPhoto(jpeg(100));

        assertEquals(Album.MAX_PHOTOS, album.photoCount());
    }

    @Test
    @DisplayName("AK-04.3: das 101. Foto wird abgelehnt, Album bleibt bei 100")
    void rejectsHundredAndFirstPhoto() {
        Album album = albumWith(100);

        assertThrows(AlbumFullException.class, () -> album.addPhoto(jpeg(101)));
        assertEquals(100, album.photoCount());
    }

    @Test
    @DisplayName("A-13: volles Album und Duplikat – nur das Duplikat wird gemeldet")
    void reportsDuplicateBeforeFullAlbum() {
        Album album = albumWith(100);

        assertThrows(DuplicatePhotoException.class, () -> album.addPhoto(jpeg(1)));
        assertEquals(100, album.photoCount());
    }

    @Test
    @DisplayName("AK-08.1: Umbenennen ändert den Namen, nicht die Fotos")
    void renameKeepsPhotos() {
        Album album = albumWith(5);

        album.rename(new AlbumName("Urlaub Kroatien"));

        assertEquals("Urlaub Kroatien", album.name().value());
        assertEquals(5, album.photoCount());
    }

    @Test
    @DisplayName("AK-10.1: Foto entfernen – das Foto ist nicht mehr enthalten")
    void removesPhoto() {
        Album album = albumWith(3);
        PhotoId second = album.photos().get(1).id();

        Photo removed = album.removePhoto(second);

        assertEquals(second, removed.id());
        assertEquals(2, album.photoCount());
        assertEquals(0, album.photos().stream().filter(p -> p.id().equals(second)).count());
    }

    @Test
    @DisplayName("Letztes Foto entfernen lässt ein leeres Album zurück")
    void removingLastPhotoLeavesEmptyAlbum() {
        Album album = albumWith(1);
        PhotoId only = album.photos().get(0).id();

        album.removePhoto(only);

        assertEquals(0, album.photoCount());
    }

    @Test
    @DisplayName("Unbekannte Foto-ID beim Entfernen: Fehler, Album unverändert")
    void removeUnknownPhotoFails() {
        Album album = albumWith(3);

        assertThrows(PhotoNotFoundException.class, () -> album.removePhoto(PhotoId.newId()));
        assertEquals(3, album.photoCount());
    }

    @Test
    @DisplayName("AK-05.3: Titel mit 101 Zeichen wird abgelehnt, alter Titel bleibt")
    void tooLongTitleKeepsOldTitle() {
        Album album = albumWith(1);
        PhotoId id = album.photos().get(0).id();
        album.describePhoto(id, "Alt", "");

        assertThrows(TitleTooLongException.class, () -> album.describePhoto(id, "x".repeat(101), "neu"));
        assertEquals("Alt", album.photos().get(0).title());
        assertEquals("", album.photos().get(0).description());
    }

    @Test
    @DisplayName("Kapselung: die Fotoliste von außen ist nicht änderbar")
    void photoListIsReadOnly() {
        Album album = albumWith(1);

        assertThrows(UnsupportedOperationException.class, () -> album.photos().clear());
        assertEquals(1, album.photoCount());
    }

    @Test
    @DisplayName("AK-13.1 / AK-14.1: Album weist einem seiner Fotos einen Tag zu und entfernt ihn wieder")
    void assignsAndRemovesTagOfOwnPhoto() {
        Album album = albumWith(2);
        PhotoId id = album.photos().get(1).id();

        album.assignTag(id, new PhotoTag("Strand"));
        assertEquals(List.of(new PhotoTag("Strand")), album.photos().get(1).tags());
        assertTrue(album.photos().get(0).tags().isEmpty());

        album.removeTag(id, new PhotoTag("Strand"));
        assertTrue(album.photos().get(1).tags().isEmpty());
    }

    @Test
    @DisplayName("unbekannte Foto-Id beim Taggen: PhotoNotFoundException, Album unverändert")
    void tagUnknownPhoto() {
        Album album = albumWith(1);

        assertThrows(PhotoNotFoundException.class, () -> album.assignTag(PhotoId.newId(), new PhotoTag("Strand")));
        assertThrows(PhotoNotFoundException.class, () -> album.removeTag(PhotoId.newId(), new PhotoTag("Strand")));
        assertTrue(album.photos().get(0).tags().isEmpty());
    }

    @Test
    @DisplayName("#86 b1: replacePhoto ersetzt das Foto mit derselben Id an seiner Stelle; contains kennt die Fotos")
    void replacesPhotoInPlace() {
        Album album = albumWith(3);
        Photo second = album.photos().get(1);
        Photo changed = Photo.restore(second.id(), second.hash(), second.format(), second.sizeBytes(), "Neu", "");

        album.replacePhoto(changed);

        assertEquals("Neu", album.photos().get(1).title());
        assertEquals(3, album.photoCount());
        assertTrue(album.contains(second.id()));
        assertFalse(album.contains(PhotoId.newId()));
        assertThrows(PhotoNotFoundException.class, () -> album.replacePhoto(TestPhotos.jpeg(99)));
    }
}
