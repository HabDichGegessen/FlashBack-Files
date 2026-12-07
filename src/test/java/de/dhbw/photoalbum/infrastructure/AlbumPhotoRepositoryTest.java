package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Übergangs-Adapter für #86 b1: der Port {@code PhotoRepository} über die Albumdateien (Format Version 1). */
class AlbumPhotoRepositoryTest {

    @TempDir
    Path dir;

    private FileAlbumRepository albums;
    private AlbumPhotoRepository photos;
    private Photo strand;
    private Photo berg;
    private Album album;

    @BeforeEach
    void setUp() {
        albums = new FileAlbumRepository(dir);
        photos = new AlbumPhotoRepository(albums);
        strand = photo(1, "Strand");
        berg = photo(2, "Berg");
        album = Album.restore(AlbumId.newId(), new AlbumName("Urlaub"), List.of(strand, berg));
        albums.save(album);
    }

    private static Photo photo(int content, String title) {
        return Photo.restore(PhotoId.newId(), new ContentHash(String.format("%064x", content)), ImageFormat.JPEG,
                1_000, title, "");
    }

    @Test
    @DisplayName("findById liest das Foto aus der Albumdatei, jedes Mal als neues Objekt (NFA-02)")
    void findsPhotoInAlbum() {
        Photo found = photos.findById(strand.id()).orElseThrow();

        assertEquals("Strand", found.title());
        assertNotSame(found, photos.findById(strand.id()).orElseThrow());
        assertTrue(photos.findById(PhotoId.newId()).isEmpty());
    }

    @Test
    @DisplayName("save schreibt den neuen Stand in das Album, das das Foto enthält; Reihenfolge bleibt")
    void saveUpdatesAlbum() {
        Photo changed = photos.findById(berg.id()).orElseThrow();
        changed.describe("Gipfel", "Blick ins Tal");

        photos.save(changed);

        Album reloaded = new FileAlbumRepository(dir).findById(album.id()).orElseThrow();
        assertEquals(List.of("Strand", "Gipfel"), reloaded.photos().stream().map(Photo::title).toList());
        assertEquals("Blick ins Tal", reloaded.photos().get(1).description());
    }

    @Test
    @DisplayName("save eines Fotos ohne Album: StorageException (in Format Version 1 gibt es kein Foto ohne Album)")
    void saveWithoutAlbumFails() {
        assertThrows(StorageException.class, () -> photos.save(photo(3, "Neu")));
    }

    @Test
    @DisplayName("findByHash findet das Foto mit diesem Inhalt (A-18)")
    void findsByHash() {
        assertEquals(List.of(strand.id()), photos.findByHash(strand.hash()).stream().map(Photo::id).toList());
    }

    @Test
    @DisplayName("delete und deleteAllExcept nehmen die Fotos aus den Alben")
    void deleteRemovesFromAlbums() {
        photos.deleteAllExcept(Set.of(strand.id(), berg.id()));
        assertEquals(2, albums.findById(album.id()).orElseThrow().photoCount());

        photos.delete(berg.id());
        assertEquals(List.of(strand.id()),
                albums.findById(album.id()).orElseThrow().photos().stream().map(Photo::id).toList());

        photos.deleteAllExcept(Set.of());
        assertEquals(0, albums.findById(album.id()).orElseThrow().photoCount());
    }
}
