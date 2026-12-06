package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.List;
import java.util.Optional;

/**
 * Port: Fotos werden eigene Objekte mit eigener Speicherung, ein Album verweist nur noch auf seine Fotos (ADR-005,
 * CR-1.1). Titel, Beschreibung und Tags gehören damit zum Foto und gelten in jedem Album, in dem es liegt (AK-05.7,
 * AK-13.14). Wie {@link AlbumRepository} ohne Geschäftsregeln und mit frischen Objekten bei jedem Lesen, damit ein
 * gescheiterter Use Case den gespeicherten Stand nicht verändert (NFA-02).
 *
 * @throws StorageException bei technischen Fehlern (alle Methoden)
 */
public interface PhotoRepository {

    /** Speichert das Foto neu oder überschreibt den bisherigen Stand mit derselben {@code PhotoId}. */
    void save(Photo photo);

    Optional<Photo> findById(PhotoId id);

    /** Alle gespeicherten Fotos, z. B. für den Abgleich der Bildkopien beim Start (NFA-04). */
    List<Photo> findAll();

    /** Löscht die Fotodaten; tut nichts, wenn es das Foto nicht gibt. Die Bildkopie löscht {@link PhotoStorage}. */
    void delete(PhotoId id);
}
