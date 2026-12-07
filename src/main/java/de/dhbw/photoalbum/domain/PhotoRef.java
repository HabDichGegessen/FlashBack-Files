package de.dhbw.photoalbum.domain;

import java.util.Objects;

/**
 * Verweis eines Albums auf ein Foto (ADR-005): {@code PhotoId} und Inhalts-Hash. Mehr braucht das Album nicht, um
 * Duplikate (GR-03) und die Kapazität (GR-02) zu prüfen; Titel, Beschreibung und Tags gehören zum {@link Photo}.
 */
public record PhotoRef(PhotoId id, ContentHash hash) {

    public PhotoRef {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(hash, "hash");
    }
}
