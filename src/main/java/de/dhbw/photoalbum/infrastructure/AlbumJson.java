package de.dhbw.photoalbum.infrastructure;

import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoId;
import de.dhbw.photoalbum.domain.PhotoRef;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wandelt ein {@link Album} in das JSON-Format aus ARCHITECTURE.md, Abschnitt 2, und zurück: Version 2 nach ADR-005
 * mit Verweisen je Foto; Version 1 liest nur {@link AlbumFormatMigration} (#186). Eigene kleine Umwandlung
 * ohne Bibliothek, weil das Format nur wenige feste Felder hat. Beim Lesen baut {@link Album#restore} das Album auf,
 * die Domäne prüft dabei alle Regeln erneut; eine unbekannte {@code formatVersion} wird abgelehnt (5.3).
 */
final class AlbumJson {

    /** ADR-005: Albumdatei mit Verweisen {@code id} und {@code hash} je Foto. */
    static final int FORMAT_VERSION = 2;

    private AlbumJson() {
    }

    static String write(Album album) {
        StringBuilder out = new StringBuilder();
        out.append("{\n");
        out.append("  \"formatVersion\": ").append(FORMAT_VERSION).append(",\n");
        out.append("  \"id\": ").append(quote(album.id().toString())).append(",\n");
        out.append("  \"name\": ").append(quote(album.name().value())).append(",\n");
        out.append("  \"photos\": [");
        List<PhotoRef> photos = album.photos();
        for (int i = 0; i < photos.size(); i++) {
            PhotoRef photo = photos.get(i);
            out.append(i == 0 ? "\n" : ",\n");
            out.append("    {\n");
            out.append("      \"id\": ").append(quote(photo.id().toString())).append(",\n");
            out.append("      \"hash\": ").append(quote(photo.hash().hex())).append("\n");
            out.append("    }");
        }
        out.append(photos.isEmpty() ? "]\n" : "\n  ]\n");
        out.append("}\n");
        return out.toString();
    }

    /**
     * Liest eine Albumdatei in Version 2. Version 1 wird abgelehnt wie eine defekte Datei: Die App darf sie nicht
     * lesen und danach als Version 2 ohne Fotodaten überschreiben; das darf nur die Migration (#186, 5.3, R-01).
     *
     * @throws IllegalArgumentException wenn der Text kein gültiges Album in Version 2 beschreibt (kein JSON, andere
     *                                  Version, Feld fehlt, falscher Typ oder ein Wert verletzt eine Regel der Domäne)
     */
    static Album read(String json) {
        return read(json, false);
    }

    /** Nur für {@link AlbumFormatMigration}: prüft eine Albumdatei in Version 1 mit allen Regeln (#186). */
    static Album readVersionOne(String json) {
        return read(json, true);
    }

    private static Album read(String json, boolean versionOne) {
        try {
            Map<String, Object> root = object(parse(json));
            Object version = root.get("formatVersion");
            boolean expected = versionOne ? !root.containsKey("formatVersion")
                    : version instanceof BigDecimal number && number.compareTo(BigDecimal.valueOf(FORMAT_VERSION)) == 0;
            if (!expected) {
                throw new IllegalArgumentException("unsupported formatVersion " + version);
            }
            List<PhotoRef> photos = new ArrayList<>();
            for (Object entry : array(root.get("photos"))) {
                Map<String, Object> p = object(entry);
                photos.add(versionOne ? embeddedPhoto(p).ref()
                        : new PhotoRef(PhotoId.of(string(p, "id")), new ContentHash(string(p, "hash"))));
            }
            return Album.restore(AlbumId.of(string(root, "id")), new AlbumName(string(root, "name")), photos);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invalid album file: " + e.getMessage(), e);
        }
    }

    /**
     * Version 1 (vor ADR-005): Fotos eingebettet. Nur für die Migration; das Album übernimmt nur die Verweise, alle
     * Regeln am Foto werden trotzdem geprüft.
     */
    private static Photo embeddedPhoto(Map<String, Object> p) {
        return Photo.restore(
                PhotoId.of(string(p, "id")),
                new ContentHash(string(p, "hash")),
                ImageFormat.valueOf(string(p, "format")),
                number(p, "sizeBytes"),
                string(p, "title"),
                string(p, "description"));
    }

    /** Liest JSON in Map, List, String, BigDecimal, Boolean oder null; auch für {@link AlbumFormatMigration}. */
    static Object parse(String json) {
        return new Parser(json).parseDocument();
    }

    static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Object value) {
        if (!(value instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("expected object");
        }
        return (Map<String, Object>) value;
    }

    static List<?> array(Object value) {
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("expected array");
        }
        return list;
    }

    static String string(Map<String, Object> object, String field) {
        if (!(object.get(field) instanceof String value)) {
            throw new IllegalArgumentException("missing text field " + field);
        }
        return value;
    }

    static long number(Map<String, Object> object, String field) {
        if (!(object.get(field) instanceof BigDecimal value)) {
            throw new IllegalArgumentException("missing number field " + field);
        }
        return value.longValueExact();
    }

    /** Kleiner JSON-Leser: Objekte, Arrays, Texte, Zahlen, true, false, null. */
    private static final class Parser {

        private final String text;
        private int pos;

        Parser(String text) {
            this.text = text;
        }

        Object parseDocument() {
            Object value = parseValue();
            skipWhitespace();
            if (pos != text.length()) {
                throw error("unexpected content");
            }
            return value;
        }

        private Object parseValue() {
            skipWhitespace();
            if (pos >= text.length()) {
                throw error("unexpected end");
            }
            char c = text.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> result = new LinkedHashMap<>();
            pos++;
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return result;
            }
            while (true) {
                skipWhitespace();
                if (!peek('"')) {
                    throw error("expected field name");
                }
                String key = parseString();
                skipWhitespace();
                expect(':');
                result.put(key, parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else {
                    expect('}');
                    return result;
                }
            }
        }

        private List<Object> parseArray() {
            List<Object> result = new ArrayList<>();
            pos++;
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return result;
            }
            while (true) {
                result.add(parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else {
                    expect(']');
                    return result;
                }
            }
        }

        private String parseString() {
            pos++;
            StringBuilder out = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (pos >= text.length()) {
                    break;
                }
                char escaped = text.charAt(pos++);
                switch (escaped) {
                    case '"', '\\', '/' -> out.append(escaped);
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        if (pos + 4 > text.length()) {
                            throw error("incomplete unicode escape");
                        }
                        out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> throw error("invalid escape");
                }
            }
            throw error("unterminated string");
        }

        private BigDecimal parseNumber() {
            int start = pos;
            while (pos < text.length() && "+-0123456789.eE".indexOf(text.charAt(pos)) >= 0) {
                pos++;
            }
            if (start == pos) {
                throw error("unexpected character");
            }
            return new BigDecimal(text.substring(start, pos));
        }

        private Object literal(String word, Object value) {
            if (!text.startsWith(word, pos)) {
                throw error("unexpected character");
            }
            pos += word.length();
            return value;
        }

        private void skipWhitespace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private boolean peek(char c) {
            return pos < text.length() && text.charAt(pos) == c;
        }

        private void expect(char c) {
            if (!peek(c)) {
                throw error("expected '" + c + "'");
            }
            pos++;
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at position " + pos);
        }
    }
}
