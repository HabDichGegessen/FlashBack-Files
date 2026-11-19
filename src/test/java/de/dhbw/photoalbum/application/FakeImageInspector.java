package de.dhbw.photoalbum.application;

import de.dhbw.photoalbum.application.port.ImageInspector;
import de.dhbw.photoalbum.application.port.UnreadableFileException;
import de.dhbw.photoalbum.domain.ContentHash;
import de.dhbw.photoalbum.domain.ImageFormat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Test-Adapter: liefert vorher festgelegte Fakten je Pfad; unbekannte Pfade gelten als nicht lesbar. */
public final class FakeImageInspector implements ImageInspector {

    private record Facts(ImageFormat format, long sizeInBytes, ContentHash hash) {
    }

    private final Map<Path, Facts> files = new HashMap<>();

    public FakeImageInspector with(Path file, ImageFormat format, long sizeInBytes, ContentHash hash) {
        files.put(file, new Facts(format, sizeInBytes, hash));
        return this;
    }

    @Override
    public boolean isReadable(Path file) {
        return files.containsKey(file);
    }

    @Override
    public ImageFormat format(Path file) {
        return facts(file).format();
    }

    @Override
    public long sizeInBytes(Path file) {
        return facts(file).sizeInBytes();
    }

    @Override
    public ContentHash sha256(Path file) {
        return facts(file).hash();
    }

    private Facts facts(Path file) {
        Facts facts = files.get(file);
        if (facts == null) {
            throw new UnreadableFileException("simulated: not readable " + file, null);
        }
        return facts;
    }
}
