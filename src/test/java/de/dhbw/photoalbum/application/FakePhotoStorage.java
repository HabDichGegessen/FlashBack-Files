package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.PhotoStorage;
import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Test-Adapter: merkt sich, welche Bildkopien „existieren“; kann ein Scheitern beim Ablegen, beim Lesen und Löschen
 * einer einzelnen Kopie und beim Abgleich simulieren.
 */
public final class FakePhotoStorage implements PhotoStorage {

    private final Set<PhotoId> storedCopies = new HashSet<>();
    private final Set<PhotoId> unreadableCopies = new HashSet<>();
    private final Set<PhotoId> undeletableCopies = new HashSet<>();
    private boolean failOnStore;
    private boolean failOnAnyDelete;
    private boolean failOnCleanUp;

    public void failOnStore() {
        this.failOnStore = true;
    }

    /** Die Kopie dieses Fotos lässt sich mit {@link #deleteCopy} nicht löschen (AK-09.3, AK-10.3). */
    public void failOnDeleteOf(PhotoId photoId) {
        undeletableCopies.add(photoId);
    }

    /** Keine Kopie lässt sich mit {@link #deleteCopy} löschen, auch eine, deren {@code PhotoId} der Test nicht kennt. */
    public void failOnAnyDelete() {
        this.failOnAnyDelete = true;
    }

    /** Die Kopie lässt sich wieder löschen, z. B. nach einem Neustart (AK-09.4, AK-10.4). */
    public void allowDeleteOf(PhotoId photoId) {
        undeletableCopies.remove(photoId);
    }

    public void failOnCleanUp() {
        this.failOnCleanUp = true;
    }

    public Set<PhotoId> storedCopies() {
        return Set.copyOf(storedCopies);
    }

    @Override
    public void storeCopy(Photo photo, Path file) {
        if (failOnStore) {
            throw new StorageException("simulated: disk full", null);
        }
        storedCopies.add(photo.id());
    }

    /** Die Kopie dieses Fotos lässt sich ab jetzt nicht mehr lesen (A-08, AK-07.2). */
    public void makeUnreadable(PhotoId photoId) {
        unreadableCopies.add(photoId);
    }

    /** Inhalt, den {@link #readCopy} für eine lesbare Kopie liefert. */
    public byte[] contentOf(PhotoId photoId) {
        return photoId.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public byte[] readCopy(Photo photo) {
        if (unreadableCopies.contains(photo.id())) {
            throw new StorageException("simulated: copy not readable", null);
        }
        return contentOf(photo.id());
    }

    @Override
    public void deleteCopy(Photo photo) {
        if (failOnAnyDelete || undeletableCopies.contains(photo.id())) {
            throw new StorageException("simulated: copy cannot be deleted", null);
        }
        storedCopies.remove(photo.id());
    }

    @Override
    public void deleteCopiesExcept(Set<PhotoId> keep) {
        if (failOnCleanUp) {
            throw new StorageException("simulated: copy cannot be deleted", null);
        }
        storedCopies.retainAll(keep);
    }
}
