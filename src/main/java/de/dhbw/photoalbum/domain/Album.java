package de.dhbw.photoalbum.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aggregatwurzel: Ein Album hält Verweise auf seine Fotos und prüft die Regeln, die sich auf die Fotomenge beziehen
 * (GR-02 Kapazität, GR-03 Duplikat). Information Expert: Das Album kennt seine Fotos, also zählt es selbst. Titel,
 * Beschreibung und Tags gehören seit ADR-005 zum {@link Photo}; dasselbe Foto kann in mehreren Alben liegen (CR-1.1).
 */
public final class Album {

    public static final int MAX_PHOTOS = 100;

    private final AlbumId id;
    private AlbumName name;
    private final List<PhotoRef> photos = new ArrayList<>();

    public Album(AlbumId id, AlbumName name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
    }

    /** Für Repositories: baut ein gespeichertes Album wieder auf und prüft dabei alle Invarianten. */
    public static Album restore(AlbumId id, AlbumName name, List<PhotoRef> photos) {
        Album album = new Album(id, name);
        photos.forEach(album::add);
        return album;
    }

    public void rename(AlbumName newName) {
        this.name = Objects.requireNonNull(newName, "newName");
    }

    /**
     * Fügt ein Foto hinzu (FA-03, FA-04, P-01). Reihenfolge der Prüfungen nach A-13 und A-22: erst Duplikat, dann
     * Kapazität. Ist beides verletzt, wird also nur das Duplikat gemeldet.
     */
    public void addPhoto(Photo photo) {
        add(Objects.requireNonNull(photo, "photo").ref());
    }

    private void add(PhotoRef ref) {
        boolean duplicate = photos.stream().anyMatch(p -> p.hash().equals(ref.hash()) || p.id().equals(ref.id()));
        if (duplicate) {
            throw new DuplicatePhotoException(ref.hash());
        }
        if (photos.size() >= MAX_PHOTOS) {
            throw new AlbumFullException(name.value(), MAX_PHOTOS);
        }
        photos.add(ref);
    }

    /** FA-10. Gibt den Verweis zurück; ob das Foto noch in einem anderen Album liegt, prüft die Anwendung (A-17). */
    public PhotoRef removePhoto(PhotoId photoId) {
        PhotoRef ref = photos.stream()
                .filter(p -> p.id().equals(photoId))
                .findFirst()
                .orElseThrow(() -> new PhotoNotFoundException(photoId));
        photos.remove(ref);
        return ref;
    }

    public boolean contains(PhotoId photoId) {
        return photos.stream().anyMatch(p -> p.id().equals(photoId));
    }

    public AlbumId id() {
        return id;
    }

    public AlbumName name() {
        return name;
    }

    /** Unveränderliche Kopie in der Reihenfolge des Hinzufügens; nur das Album ändert die Liste (Kapselung). */
    public List<PhotoRef> photos() {
        return List.copyOf(photos);
    }

    public int photoCount() {
        return photos.size();
    }
}
