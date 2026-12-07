package de.dhbw.photoalbum.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Abhängigkeitsrichtung nach ARCHITECTURE.md Abschnitt 1 und ADR-001: Die Oberfläche kennt die Adapter nicht, die
 * Anwendung kennt nur ihre Ports. Konkrete Adapter erzeugt allein {@code Main} (Composition Root). Textprüfung wie
 * in {@link DomainIndependenceTest}.
 */
class LayerDependencyTest {

    private static final Path BASE = Path.of("src/main/java/de/dhbw/photoalbum");

    @Test
    @DisplayName("ADR-001: ui importiert nichts aus infrastructure")
    void uiDoesNotImportInfrastructure() throws IOException {
        assertEquals(List.of(), forbiddenImports("ui", List.of("import de.dhbw.photoalbum.infrastructure")));
    }

    @Test
    @DisplayName("ADR-001: application importiert weder infrastructure noch ui noch JavaFX")
    void applicationDoesNotImportOuterLayers() throws IOException {
        assertEquals(List.of(), forbiddenImports("application", List.of(
                "import de.dhbw.photoalbum.infrastructure", "import de.dhbw.photoalbum.ui", "import javafx.")));
    }

    private static List<String> forbiddenImports(String layer, List<String> forbidden) throws IOException {
        try (Stream<Path> files = Files.walk(BASE.resolve(layer))) {
            return files.filter(p -> p.toString().endsWith(".java"))
                    .flatMap(file -> lines(file)
                            .map(String::strip)
                            .filter(line -> forbidden.stream().anyMatch(line::startsWith))
                            .map(line -> file.getFileName() + ": " + line))
                    .toList();
        }
    }

    private static Stream<String> lines(Path file) {
        try {
            return Files.readAllLines(file).stream();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
