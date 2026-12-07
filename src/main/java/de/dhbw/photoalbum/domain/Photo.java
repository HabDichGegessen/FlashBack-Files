package de.dhbw.photoalbum.domain;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Ein Foto in einem Album. Kennt seinen Inhalts-Hash, nicht die Pixel und nicht den Dateipfad
 * (Abstraktion, Block 3 Folie 11). Prüft Format und Größe (A-03, A-01) sowie Titel und Beschreibung
 * (AE-02, AE-04, AE-05, A-15) und seine Tags (FA-13, FA-14).
 *
 * <p>Titel, Beschreibung und Tags werden nur über das {@link Album} geändert, damit das Album
 * die einzige Tür zu seinen Fotos bleibt.
 */
public final class Photo {

    /** A-01: höchstens 50 MB (gerechnet als 50 × 1024 × 1024 Byte). */
    public static final long MAX_SIZE_BYTES = 50L * 1024 * 1024;
    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_DESCRIPTION_LENGTH = 500;
    public static final Set<ImageFormat> ALLOWED_FORMATS = EnumSet.of(ImageFormat.JPEG, ImageFormat.PNG);
    /** FA-13, NFA-03: höchstens 5 Tags je Foto. */
    public static final int MAX_TAGS = 5;

    private final PhotoId id;
    private final ContentHash hash;
    private final ImageFormat format;
    private final long sizeBytes;
    private String title;
    private String description;
    private final List<PhotoTag> tags = new ArrayList<>();

    public Photo(PhotoId id, ContentHash hash, ImageFormat format, long sizeBytes) {
        this.id = Objects.requireNonNull(id, "id");
        this.hash = Objects.requireNonNull(hash, "hash");
        this.format = Objects.requireNonNull(format, "format");
        if (sizeBytes < 0) {
            throw new IllegalArgumentException("sizeBytes must not be negative");
        }
        // A-13: erst Format, dann Größe. Eine PDF mit 60 MB meldet also nur das Format (AK-02.8).
        if (!ALLOWED_FORMATS.contains(format)) {
            throw new UnsupportedImageFormatException(format);
        }
        if (sizeBytes > MAX_SIZE_BYTES) {
            throw new ImageTooLargeException(sizeBytes, MAX_SIZE_BYTES);
        }
        this.sizeBytes = sizeBytes;
        this.title = "";
        this.description = "";
    }

    /** Für Repositories: stellt ein gespeichertes Foto wieder her und prüft dabei dieselben Regeln. */
    public static Photo restore(PhotoId id, ContentHash hash, ImageFormat format, long sizeBytes,
                                String title, String description) {
        Photo photo = new Photo(id, hash, format, sizeBytes);
        photo.describe(title, description);
        return photo;
    }

    /**
     * Wie {@link #restore(PhotoId, ContentHash, ImageFormat, long, String, String)}, zusätzlich mit Tags und denselben
     * Tag-Regeln (P-02, Teamentscheidung, als A-22 vorgeschlagen in #169).
     */
    public static Photo restore(PhotoId id, ContentHash hash, ImageFormat format, long sizeBytes,
                                String title, String description, List<String> tags) {
        Photo photo = restore(id, hash, format, sizeBytes, title, description);
        Objects.requireNonNull(tags, "tags").forEach(tag -> photo.assignTag(new PhotoTag(tag)));
        return photo;
    }

    /**
     * AE-02, AE-04, AE-05, A-15: Titel höchstens 100, Beschreibung höchstens 500 Zeichen, beide optional; ein Emoji
     * zählt als ein Zeichen. Erst beide Werte prüfen, dann zuweisen: kein halb geänderter Zustand (NFA-02).
     */
    public void describe(String newTitle, String newDescription) {
        String t = newTitle == null ? "" : newTitle.strip();
        String d = newDescription == null ? "" : newDescription.strip();
        int titleLength = Characters.count(t);
        if (titleLength > MAX_TITLE_LENGTH) {
            throw new TitleTooLongException(titleLength, MAX_TITLE_LENGTH);
        }
        int descriptionLength = Characters.count(d);
        if (descriptionLength > MAX_DESCRIPTION_LENGTH) {
            throw new DescriptionTooLongException(descriptionLength, MAX_DESCRIPTION_LENGTH);
        }
        this.title = t;
        this.description = d;
    }

    /**
     * FA-13: weist einen Tag zu. Erst Duplikat, dann Anzahl (Teamentscheidung, als A-22 vorgeschlagen in #169;
     * analog zu A-13). Bei einem Fehler bleibt das Foto unverändert (AK-13.3, AK-13.8).
     */
    public void assignTag(PhotoTag tag) {
        Objects.requireNonNull(tag, "tag");
        if (tags.contains(tag)) {
            throw new DuplicateTagException(tag);
        }
        if (tags.size() >= MAX_TAGS) {
            throw new TooManyTagsException(MAX_TAGS);
        }
        tags.add(tag);
    }

    /**
     * FA-14: entfernt einen Tag, ohne Unterschied bei Groß- und Kleinschreibung. Hat das Foto den Tag nicht,
     * ändert sich nichts (Teamentscheidung, als A-22 vorgeschlagen in #169;
     * CR-1.3 nennt dafür keinen Ablehnungsgrund).
     */
    public void removeTag(PhotoTag tag) {
        tags.remove(Objects.requireNonNull(tag, "tag"));
    }

    /** Tags in der Reihenfolge, in der sie zugewiesen wurden; unveränderliche Kopie. */
    public List<PhotoTag> tags() {
        return List.copyOf(tags);
    }

    public PhotoId id() {
        return id;
    }

    public ContentHash hash() {
        return hash;
    }

    public ImageFormat format() {
        return format;
    }

    public long sizeBytes() {
        return sizeBytes;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    /** Verweis, den ein Album auf dieses Foto hält (ADR-005). */
    public PhotoRef ref() {
        return new PhotoRef(id, hash);
    }

    public boolean hasSameContentAs(Photo other) {
        return hash.equals(other.hash);
    }
}
