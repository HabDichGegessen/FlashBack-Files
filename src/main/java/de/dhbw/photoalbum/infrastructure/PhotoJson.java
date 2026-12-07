package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Wandelt ein {@link Photo} in die Fotodatei nach ADR-005 und zurück: id, hash, format, sizeBytes, title,
 * description, tags. Derselbe Aufbau, den {@link AlbumFormatMigration} schreibt. Beim Lesen prüft
 * {@link Photo#restore(PhotoId, ContentHash, ImageFormat, long, String, String, List)} alle Regeln erneut.
 */
final class PhotoJson {

    private PhotoJson() {
    }

    static String write(Photo photo) {
        String tags = photo.tags().stream()
                .map(tag -> AlbumJson.quote(tag.value()))
                .collect(Collectors.joining(", "));
        return """
                {
                  "id": %s,
                  "hash": %s,
                  "format": %s,
                  "sizeBytes": %d,
                  "title": %s,
                  "description": %s,
                  "tags": [%s]
                }
                """.formatted(AlbumJson.quote(photo.id().toString()), AlbumJson.quote(photo.hash().hex()),
                AlbumJson.quote(photo.format().name()), photo.sizeBytes(), AlbumJson.quote(photo.title()),
                AlbumJson.quote(photo.description()), tags);
    }

    /** @throws IllegalArgumentException wenn der Text kein gültiges Foto beschreibt, auch bei verletzter Regel */
    static Photo read(String json) {
        try {
            Map<String, Object> root = AlbumJson.object(AlbumJson.parse(json));
            List<String> tags = new ArrayList<>();
            for (Object tag : AlbumJson.array(root.get("tags"))) {
                if (!(tag instanceof String value)) {
                    throw new IllegalArgumentException("tag is not text");
                }
                tags.add(value);
            }
            return Photo.restore(
                    PhotoId.of(AlbumJson.string(root, "id")),
                    new ContentHash(AlbumJson.string(root, "hash")),
                    ImageFormat.valueOf(AlbumJson.string(root, "format")),
                    AlbumJson.number(root, "sizeBytes"),
                    AlbumJson.string(root, "title"),
                    AlbumJson.string(root, "description"),
                    tags);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invalid photo file: " + e.getMessage(), e);
        }
    }
}
