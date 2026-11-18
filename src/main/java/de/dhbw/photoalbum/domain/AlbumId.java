package de.dhbw.photoalbum.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Technische Identität eines Albums. Ein Album wird über seine ID gefunden, nicht über den Namen:
 * Der Name kann sich ändern (FA-08) und wird nur ohne Groß- und Kleinschreibung eindeutig gemacht (A-06).
 */
public record AlbumId(UUID value) {

    public AlbumId {
        Objects.requireNonNull(value, "value");
    }

    public static AlbumId newId() {
        return new AlbumId(UUID.randomUUID());
    }

    public static AlbumId of(String text) {
        return new AlbumId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
