package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;

import java.util.List;
import java.util.Optional;

/**
 * Port: was die Use Cases zum Speichern von Alben brauchen, in Fachsprache (ADR-001).
 * Enthält keine Geschäftsregeln, nur Speichern und Finden. Implementierungen liefern bei findById/findAll
 * frische Objekte, keine geteilten Referenzen, damit ein gescheiterter Use Case den gespeicherten Stand
 * nicht verändert (NFA-02).
 *
 * @throws StorageException bei technischen Fehlern (alle Methoden)
 */
public interface AlbumRepository {

    void save(Album album);

    Optional<Album> findById(AlbumId id);

    List<Album> findAll();

    /**
     * Gibt es gespeicherte Albumdaten, die sich nicht als Album lesen lassen und die {@link #findAll()} deshalb
     * übergeht? Der Abgleich beim Start löscht dann keine Kopie, weil sie zu einem solchen Album gehören könnte
     * (NFA-04, #172).
     */
    boolean hasUnreadableAlbums();

    void delete(AlbumId id);
}
