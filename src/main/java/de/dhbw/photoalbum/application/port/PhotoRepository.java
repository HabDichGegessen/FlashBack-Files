package de.dhbw.photoalbum.application.port;

import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Port: Fotos werden eigene Objekte mit eigener Speicherung, ein Album verweist nur noch auf seine Fotos (ADR-005,
 * CR-1.1). Titel, Beschreibung und Tags gehören damit zum Foto und gelten in jedem Album, in dem es liegt. Wie
 * {@link AlbumRepository} ohne Geschäftsregeln und mit neuen Objekten bei jedem Lesen, damit ein gescheiterter Use
 * Case den gespeicherten Stand nicht verändert (NFA-02).
 *
 * @throws StorageException bei technischen Fehlern (alle Methoden)
 */
public interface PhotoRepository {

    /** Speichert das Foto neu oder überschreibt den bisherigen Stand mit derselben {@code PhotoId}. */
    void save(Photo photo);

    Optional<Photo> findById(PhotoId id);

    /**
     * Alle Fotos mit diesem Inhalt (A-18, ADR-005). Nach der Migration können es mehrere sein; welches genommen wird
     * (die kleinste {@code PhotoId}), entscheidet der Use Case, nicht der Adapter (CHANGE_REQUEST.md 5.3).
     */
    List<Photo> findByHash(ContentHash hash);

    /** Löscht die Fotodaten; tut nichts, wenn es das Foto nicht gibt. Die Bildkopie löscht {@link PhotoStorage}. */
    void delete(PhotoId id);

    /**
     * Für den Abgleich beim Start (NFA-04, P-05): löscht alle Fotodaten außer {@code keep}, ohne die Fotodateien zu
     * lesen, analog zu {@link PhotoStorage#deleteCopiesExcept}. So geht bei einer defekten Fotodatei nichts verloren,
     * was noch in einem Album liegt (R-02).
     */
    void deleteAllExcept(Set<PhotoId> keep);
}
