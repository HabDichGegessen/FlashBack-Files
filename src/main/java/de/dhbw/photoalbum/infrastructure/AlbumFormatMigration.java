package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.application.port.StorageException;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.PhotoId;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Migriert Albumdateien von Version 1 (ohne {@code formatVersion}, Fotos eingebettet) auf Version 2 (ADR-005,
 * CHANGE_REQUEST.md 5.3): Aus jedem Foto wird {@code photo-data/<photoId>.json} mit derselben {@code PhotoId},
 * danach wird die Albumdatei mit {@code id} und {@code hash} je Foto geschrieben. Jede Datei geht über eine
 * temporäre Datei (NFA-02); nach einem Abbruch bleibt die Albumdatei Version 1, und der nächste Lauf kommt zum
 * selben Ergebnis. {@code photos/} bleibt unberührt. Werte werden unverändert übernommen, Ids in der Schreibweise
 * von {@code PhotoId}, die auch die Bildkopie trägt. Version 2 bleibt; unbekannte Versionen und Dateien, die
 * {@link AlbumJson#readVersionOne} ablehnt, bleiben unverändert in {@link Outcome#untouched()}.
 * <p>
 * {@code Main} ruft sie beim Start vor dem Abgleich auf (R-01). Bis dahin liest die App keine Datei in Version 1 und
 * überschreibt sie deshalb auch nicht (#186).
 * Name und Schicht sind ein Vorschlag zu P-04.
 */
public final class AlbumFormatMigration {

    private static final int CURRENT_VERSION = 2;
    private static final String SUFFIX = ".json";

    private final Path albumsDirectory;
    private final Path photoDataDirectory;

    public AlbumFormatMigration(Path dataDirectory) {
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        this.albumsDirectory = dataDirectory.resolve("albums");
        this.photoDataDirectory = dataDirectory.resolve("photo-data");
    }

    /** Anzahl migrierter Albumdateien und die Dateien, die unverändert geblieben sind. */
    public record Outcome(int migrated, List<Path> untouched) { }

    /** @throws StorageException bei einem Lese- oder Schreibfehler; Migriertes bleibt Version 2, der Rest 1 */
    public Outcome migrate() {
        if (!Files.isDirectory(albumsDirectory)) {
            return new Outcome(0, List.of());
        }
        int migrated = 0;
        List<Path> untouched = new ArrayList<>();
        try (Stream<Path> files = Files.list(albumsDirectory)) {
            for (Path file : files.filter(AlbumFormatMigration::isAlbumFile).sorted().toList()) {
                FileResult result = migrateFile(file);
                if (result == FileResult.MIGRATED) {
                    migrated++;
                } else if (result == FileResult.UNTOUCHED) {
                    untouched.add(file);
                }
            }
        } catch (IOException e) {
            throw new StorageException("could not migrate albums", e);
        }
        return new Outcome(migrated, List.copyOf(untouched));
    }

    private enum FileResult { MIGRATED, CURRENT, UNTOUCHED }

    private FileResult migrateFile(Path file) throws IOException {
        Map<String, String> photoFiles = new LinkedHashMap<>();
        String albumJson;
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, Object> root = AlbumJson.object(AlbumJson.parse(text));
            if (root.containsKey("formatVersion")) {
                boolean current = root.get("formatVersion") instanceof BigDecimal version
                        && version.compareTo(BigDecimal.valueOf(CURRENT_VERSION)) == 0;
                return current ? FileResult.CURRENT : FileResult.UNTOUCHED;
            }
            AlbumJson.readVersionOne(text); // nur migrieren, was die Regeln erfüllt; sonst bleibt die Datei unberührt
            StringBuilder references = new StringBuilder();
            for (Object entry : AlbumJson.array(root.get("photos"))) {
                Map<String, Object> photo = AlbumJson.object(entry);
                String id = PhotoId.of(AlbumJson.string(photo, "id")).toString();
                photoFiles.put(id, photoJson(id, photo));
                references.append(references.isEmpty() ? "\n" : ",\n")
                        .append("    {\n      \"id\": ").append(AlbumJson.quote(id))
                        .append(",\n      \"hash\": ").append(AlbumJson.quote(AlbumJson.string(photo, "hash")))
                        .append("\n    }");
            }
            albumJson = "{\n  \"formatVersion\": " + CURRENT_VERSION + ",\n"
                    + "  \"id\": " + AlbumJson.quote(AlbumId.of(AlbumJson.string(root, "id")).toString()) + ",\n"
                    + "  \"name\": " + AlbumJson.quote(AlbumJson.string(root, "name")) + ",\n"
                    + "  \"photos\": [" + references + (references.isEmpty() ? "]\n" : "\n  ]\n") + "}\n";
        } catch (IllegalArgumentException e) {
            return FileResult.UNTOUCHED;
        }
        Files.createDirectories(photoDataDirectory);
        for (Map.Entry<String, String> photoFile : photoFiles.entrySet()) {
            writeAtomically(photoDataDirectory.resolve(photoFile.getKey() + SUFFIX), photoFile.getValue());
        }
        writeAtomically(file, albumJson);
        return FileResult.MIGRATED;
    }

    /** Fotodatei nach ADR-005; Fotos aus Version 1 haben keine Tags. */
    private static String photoJson(String id, Map<String, Object> photo) {
        return """
                {
                  "id": %s,
                  "hash": %s,
                  "format": %s,
                  "sizeBytes": %d,
                  "title": %s,
                  "description": %s,
                  "tags": []
                }
                """.formatted(AlbumJson.quote(id), AlbumJson.quote(AlbumJson.string(photo, "hash")),
                AlbumJson.quote(AlbumJson.string(photo, "format")), AlbumJson.number(photo, "sizeBytes"),
                AlbumJson.quote(AlbumJson.string(photo, "title")),
                AlbumJson.quote(AlbumJson.string(photo, "description")));
    }

    private static void writeAtomically(Path target, String content) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // bewusst ignoriert: gemeldet wird der eigentliche Fehler
            }
            throw e;
        }
    }

    private static boolean isAlbumFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(SUFFIX);
    }
}
