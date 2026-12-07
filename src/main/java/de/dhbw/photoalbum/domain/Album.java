package de.dhbw.photoalbum.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aggregatwurzel: Ein Album hält seine Fotos und prüft die Regeln, die sich auf die Fotomenge beziehen
 * (GR-02 Kapazität, GR-03 Duplikat). Information Expert: Das Album kennt seine Fotos, also zählt es selbst.
 */
public final class Album {

    public static final int MAX_PHOTOS = 100;

    private final AlbumId id;
    private AlbumName name;
    private final List<Photo> photos = new ArrayList<>();

    public Album(AlbumId id, AlbumName name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
    }

    /** Für Repositories: baut ein gespeichertes Album wieder auf und prüft dabei alle Invarianten. */
    public static Album restore(AlbumId id, AlbumName name, List<Photo> photos) {
        Album album = new Album(id, name);
        photos.forEach(album::addPhoto);
        return album;
    }

    public void rename(AlbumName newName) {
        this.name = Objects.requireNonNull(newName, "newName");
    }

    /**
     * Fügt ein Foto hinzu (FA-03, FA-04). Reihenfolge der Prüfungen nach A-13: erst Duplikat, dann Kapazität.
     * Ist beides verletzt, wird also nur das Duplikat gemeldet.
     */
    public void addPhoto(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        boolean duplicate = photos.stream().anyMatch(p -> p.hasSameContentAs(photo));
        if (duplicate) {
            throw new DuplicatePhotoException(photo.hash());
        }
        if (photos.size() >= MAX_PHOTOS) {
            throw new AlbumFullException(name.value(), MAX_PHOTOS);
        }
        photos.add(photo);
    }

    /** FA-10. Gibt das entfernte Foto zurück, damit die Anwendung dessen Bildkopie löschen kann. */
    public Photo removePhoto(PhotoId photoId) {
        Photo photo = findPhoto(photoId);
        photos.remove(photo);
        return photo;
    }

    /** FA-05. */
    public void describePhoto(PhotoId photoId, String title, String description) {
        findPhoto(photoId).describe(title, description);
    }

    /** FA-13. */
    public void assignTag(PhotoId photoId, PhotoTag tag) {
        findPhoto(photoId).assignTag(tag);
    }

    /** FA-14. */
    public void removeTag(PhotoId photoId, PhotoTag tag) {
        findPhoto(photoId).removeTag(tag);
    }

    /**
     * Ersetzt das Foto mit derselben {@code PhotoId} durch den neuen Stand (#86 b1, ADR-005): Übergang, solange das
     * Album seine Fotos noch selbst hält und Titel, Beschreibung und Tags über das {@code PhotoRepository} geändert
     * werden. Entfällt mit #86 b2, wenn das Album nur noch Verweise hält.
     */
    public void replacePhoto(Photo photo) {
        Objects.requireNonNull(photo, "photo");
        int index = photos.indexOf(findPhoto(photo.id()));
        photos.set(index, photo);
    }

    public boolean contains(PhotoId photoId) {
        return photos.stream().anyMatch(p -> p.id().equals(photoId));
    }

    private Photo findPhoto(PhotoId photoId) {
        return photos.stream()
                .filter(p -> p.id().equals(photoId))
                .findFirst()
                .orElseThrow(() -> new PhotoNotFoundException(photoId));
    }

    public AlbumId id() {
        return id;
    }

    public AlbumName name() {
        return name;
    }

    /** Unveränderliche Kopie: Niemand außer dem Album selbst kann die Liste ändern (Kapselung). */
    public List<Photo> photos() {
        return List.copyOf(photos);
    }

    public int photoCount() {
        return photos.size();
    }
}
