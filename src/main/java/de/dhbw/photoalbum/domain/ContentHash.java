package de.dhbw.photoalbum.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * SHA-256-Hash über den Dateiinhalt als 64 Hex-Zeichen. Zwei Fotos sind "identisch" (GR-03, Annahme A-05),
 * wenn ihr ContentHash gleich ist. Berechnet wird der Hash in der Infrastruktur (ImageInspector),
 * die Domäne vergleicht nur.
 */
public record ContentHash(String hex) {

    private static final Pattern SHA256_HEX = Pattern.compile("[0-9a-f]{64}");

    public ContentHash {
        if (hex == null) {
            throw new IllegalArgumentException("hex must not be null");
        }
        hex = hex.toLowerCase(Locale.ROOT);
        if (!SHA256_HEX.matcher(hex).matches()) {
            throw new IllegalArgumentException("not a SHA-256 hex string: " + hex);
        }
    }
}
