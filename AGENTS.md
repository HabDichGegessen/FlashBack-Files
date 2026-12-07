# AGENTS.md – Regeln für KI-Coding-Agents in diesem Repository

> Wird von Coding Agents (z. B. Copilot, Codex, Cursor) automatisch gelesen; anderen Agents (z. B. Claude Code) wird die Datei zu Beginn genannt. Gilt auch für Menschen, die mit einem Agent arbeiten. Versioniert wie Code: Änderungen nur per PR mit Review.

## Projekt in einem Satz
Photo Album: Java-21-Desktop-App mit JavaFX und lokaler Datenhaltung. Anforderungen stehen in `REQUIREMENTS.md` (IDs FA-xx, NFA-xx, AK-xx.n, AE-xx, A-xx), der Entwurf in `ARCHITECTURE.md` und `docs/adr/`. Welche KI-Werkzeuge und Modelle wir nutzen, steht in `config/ai.yml`.

## Build & Test
- Build: `./mvnw verify` – muss grün sein, bevor ein PR geöffnet wird. Start der App: `./mvnw javafx:run`.
- Tests: JUnit 5 in `src/test/java`, Spiegel von `src/main/java` (Test zu `domain/Album` liegt in `domain/AlbumTest`).
- Tests leiten sich aus den Akzeptanzkriterien ab: je AK mindestens ein Test; Testname oder `@DisplayName` nennt die AK-ID.
- Use-Case-Tests laufen ohne Dateisystem mit den Test-Adaptern in `src/test/.../application/` (`InMemoryAlbumRepository`, `FakePhotoStorage`, `FakeImageInspector`); Adapter-Tests in `infrastructure` mit `@TempDir`.
- Coverage-Report: `target/site/jacoco/index.html`, in der CI als Artefakt `jacoco-report` (ADR-004).

## Architektur (siehe ARCHITECTURE.md, docs/adr/)
- Pakete unter `de.dhbw.photoalbum`: `ui -> application -> domain`; `infrastructure` implementiert die Ports aus `application` (ADR-001). `domain` importiert aus keiner anderen Schicht (`DomainIndependenceTest`).
- Geschäftsregeln NUR in `domain` (`Album`, `AlbumName`, `Photo`). Nie in `ui`, `application` oder `infrastructure`; Use Cases koordinieren nur.
- Jeder Grenzwert steht an genau einer Stelle (NFA-03): `Album.MAX_PHOTOS` (100), `AlbumName.MAX_LENGTH` (50), `Photo.MAX_TITLE_LENGTH` (100), `Photo.MAX_DESCRIPTION_LENGTH` (500), `Photo.MAX_SIZE_BYTES` (50 MB), `Photo.ALLOWED_FORMATS` (JPEG, PNG), `Photo.MAX_TAGS` (5), `PhotoTag.MAX_LENGTH` (20). Meldungen und Tests verwenden diese Konstanten statt fester Zahlen. Zeichen zählt nur `domain/Characters` (ein Emoji = ein Zeichen, A-04, A-15, A-19).
- Prüfreihenfolge beim Hinzufügen (A-13): lesbar → JPEG/PNG → höchstens 50 MB → kein Duplikat → weniger als 100 Fotos; gemeldet wird nur der Grund der ersten fehlgeschlagenen Prüfung.
- Use Cases geben `Result.ok`, `Result.warning(Grund)` oder `Result.error(Grund)` zurück (ADR-003) und lassen keine Exception bis zur Oberfläche durch, auch keine `StorageException` aus einem Port. Die Oberfläche zeigt nur die Meldung aus dem `Result`.
- Alle Objekte werden in `Main` erzeugt und übergeben (Composition Root, ADR-001); kein Singleton. `ui` und `application` importieren nie aus `infrastructure` (`LayerDependencyTest`).
- Beim Start ruft `Main` erst `AlbumFormatMigration` und nur nach einer fehlerfreien Migration einmal `CleanUpCopiesUseCase` auf (ADR-005); er entfernt Fotodaten und Bildkopien, auf die kein Album verweist.
- Keine neuen Dependencies oder Plugins ohne ADR; alle Versionen fest (ADR-004).

## Verboten
- Direkte Commits oder Pushes auf `main`; Änderungen an `.github/workflows` ohne Rückfrage.
- Löschen oder Abschwächen bestehender Tests (auch kein `@Disabled`, keine gelockerten Assertions, damit etwas grün wird).
- Secrets, absolute Pfade, `System.exit` und `Thread.sleep` in Produktionscode.
- **Projektspezifisch:**
  1. **Originaldateien der Nutzer:in nie verändern, verschieben oder löschen** (A-02). Kein `Files.delete`, `Files.move` oder Schreibzugriff auf einen Pfad, den die Nutzer:in ausgewählt hat. „Foto entfernen“ nimmt das Foto nur aus dem Album (FA-10); gelöscht werden nur die eigenen Kopien im Anwendungsordner (A-07, A-12).
  2. **Nichts entscheiden, was nicht festgelegt ist.** Was nicht in REQUIREMENTS.md, ARCHITECTURE.md oder einem ADR steht, wird nicht im Code entschieden, sondern als Frage im Issue oder PR gestellt.
  3. **IDs und Akzeptanzkriterien nie ändern, um Code passend zu machen.** Keine FA-, AK-, AE- oder A-Nummer umnummerieren oder löschen, keinen Grenzwert ändern; bei Widerspruch zwischen Code und AK gilt das AK.
  4. **Format und Duplikat nur aus dem Dateiinhalt bestimmen, nie aus Dateiname oder Endung.** `Photo.hash()` ist der SHA-256 über den Inhalt (A-05, AK-03.4), das `ImageFormat` kommt aus der Dateisignatur (AK-02.4). Nie `Photo.hash()` oder das Format aus dem Dateinamen ableiten.
  5. **Die KI-Funktion „Beschreibung vorschlagen“ ist nur entworfen** (Won't, ARCHITECTURE.md Abschnitt 11): keine Klassen dafür anlegen, auch nicht `SuggestDescriptionUseCase`, `DescriptionSuggester` oder `LlmDescriptionSuggester` aus dem Klassendiagramm.

## Kennzeichnung von KI-PRs
- Jeder PR mit KI-Anteil bekommt das Label `ai-assisted`; im PR-Text steht, welches Werkzeug was gemacht hat und was ein Mensch geändert oder geprüft hat.
- Substanzielle Einsatzfälle kommen in `AI_USAGE.md` (Felder nach Projektbeschreibung, Abschnitt 13: Aufgabe/Ziel, Werkzeug/Modell, Prompt, Ergebnis, kritische Bewertung, Entscheidung). Der Prompt liegt versioniert unter `prompts/`. Nicht jeder KI-PR braucht einen eigenen Eintrag.
- Neues Werkzeug oder Modell → `config/ai.yml` im selben PR ergänzen.
- Ein Issue, ein Branch, ein PR; Branch nach README: `<typ>/<kurz>(#<issue>)`.
- Review durch einen Menschen wie bei jedem PR (fachlich, Tests, Sicherheit); neue Tests werden gelesen, nicht nur gezählt.

## Definition of Done für einen PR
- Commit-Betreff nach README: `<typ>(<bereich>): <was im Imperativ> (FA-xx, #n)`, Englisch, höchstens 72 Zeichen.
- PR-Titel auf Deutsch mit Anforderungs-ID und Issue, z. B. „Album erstellen und Alben anzeigen (FA-06, #46)“; Beschreibung nach `.github/pull_request_template.md`, `Closes #n`.
- Tests für Normal-, Fehler- und Grenzfall der betroffenen AK.
- Doku aktualisiert (README, REQUIREMENTS.md, ARCHITECTURE.md, ADR), falls betroffen.
- CI grün, Review durch eine andere Person, unter 400 geänderten Zeilen.
