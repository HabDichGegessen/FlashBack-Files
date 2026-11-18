package de.dhbw.photoalbum.domain;

import java.util.Objects;
import java.util.UUID;

/** Technische Identität eines Fotos innerhalb eines Albums. */
public record PhotoId(UUID value) {

    public PhotoId {
        Objects.requireNonNull(value, "value");
    }

    public static PhotoId newId() {
        return new PhotoId(UUID.randomUUID());
    }

    public static PhotoId of(String text) {
        return new PhotoId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
