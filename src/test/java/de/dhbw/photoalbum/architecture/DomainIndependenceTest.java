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
 * NFA-03 als Test: Die Domäne importiert weder UI noch Dateisystem noch äußere Schichten.
 * Bewusst ohne Zusatzbibliothek (z. B. ArchUnit), weil eine Textprüfung für diese eine Regel reicht.
 */
class DomainIndependenceTest {

    private static final Path DOMAIN = Path.of("src/main/java/de/dhbw/photoalbum/domain");
    private static final List<String> FORBIDDEN = List.of(
            "import javafx.", "import java.io.", "import java.nio.file.",
            "import de.dhbw.photoalbum.application", "import de.dhbw.photoalbum.infrastructure",
            "import de.dhbw.photoalbum.ui");

    @Test
    @DisplayName("NFA-03: keine verbotenen Importe im Paket domain")
    void domainHasNoForbiddenImports() throws IOException {
        List<String> violations;
        try (Stream<Path> files = Files.walk(DOMAIN)) {
            violations = files.filter(p -> p.toString().endsWith(".java"))
                    .flatMap(DomainIndependenceTest::forbiddenLines)
                    .toList();
        }
        assertEquals(List.of(), violations);
    }

    private static Stream<String> forbiddenLines(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .map(String::strip)
                    .filter(line -> FORBIDDEN.stream().anyMatch(line::startsWith))
                    .map(line -> file.getFileName() + ": " + line);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
