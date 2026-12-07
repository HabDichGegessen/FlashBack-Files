# ARCHITECTURE.md · Photo Album

Architektur und Entwurf des Photo Album (Software Engineering II.1, Block 3). Grundlage sind die Anforderungen in [REQUIREMENTS.md](REQUIREMENTS.md). Stand nach dem Change Request CR-1 ([CHANGE_REQUEST.md](CHANGE_REQUEST.md), ADR-005, #90): Ein Foto ist ein eigenes Objekt, ein Album verweist nur noch darauf.

## 1. Komponentenübersicht

![Komponentenübersicht Photo Album](docs/design/komponentenuebersicht.svg)

| Schicht | Paket | Klassen | Verantwortlichkeit |
|---|---|---|---|
| Oberfläche | `ui` | Albenübersicht, Albumansicht mit Tags, Filter nach Tag und Aufnahme in ein weiteres Album, Dialoge zum Erstellen, Umbenennen, Beschreiben und Löschen (JavaFX) | zeigt an, nimmt Eingaben entgegen, fragt vor dem Löschen nach, zeigt die Meldung aus dem `Result`; enthält keine Regel und kennt keine Speicherung |
| Anwendung | `application` | 11 Use Cases, 4 Ports; dazu die Hilfsklassen `AlbumAccess` und `PhotoAccess` (nur im Paket sichtbar) | koordiniert den Ablauf eines Use Case, legt über Ports fest, was von außen gebraucht wird, übersetzt Fehler in ein `Result` |
| Domäne | `domain` | `Album`, `AlbumName`, `Photo`; Werttypen `AlbumId`, `PhotoId`, `PhotoRef`, `PhotoTag`, `ContentHash`, `ImageFormat` | alle Geschäftsregeln; kennt weder Oberfläche noch Dateien |
| Infrastruktur | `infrastructure` | `FileAlbumRepository`, `FilePhotoRepository`, `FileImageInspector`, `FilePhotoStorage`, `AlbumFormatMigration` | setzt die Ports um; austauschbar, in Tests ersetzt |

**Use Cases:** je Pflichtfunktion einer, dazu die Use Cases aus CR-1 und der Abgleich der Kopien beim Start.

| Use Case | Klasse |
|---|---|
| UC-01 Album erstellen | `CreateAlbumUseCase` |
| UC-02 Album anzeigen | `ShowAlbumUseCase` |
| UC-03 Album umbenennen | `RenameAlbumUseCase` |
| UC-04 Album löschen (Fotos ohne Album werden mitgelöscht, A-17) | `DeleteAlbumUseCase` |
| UC-05 Foto hinzufügen | `AddPhotoUseCase` |
| UC-06 Foto entfernen (ein Foto ohne Album wird gelöscht, A-17) | `RemovePhotoUseCase` |
| UC-07 Foto beschreiben | `DescribePhotoUseCase` |
| UC-08 Foto in weiteres Album aufnehmen | `AddPhotoToAlbumUseCase` |
| UC-10 Fotos taggen | `AssignTagUseCase`, `RemoveTagUseCase` |
| UC-11 Fotos nach Tag filtern | `ShowAlbumUseCase.tagsOf`, `photosWithTag` |
| – Abgleich der Kopien und Fotodaten beim Start (ADR-005, NFA-04, AK-09.4, AK-10.4) | `CleanUpCopiesUseCase` |

UC-09 entfällt (A-17). Vor dem Abgleich schreibt `AlbumFormatMigration` alte Albumdateien auf Format Version 2 um (Abschnitt 2); sie ist kein Use Case, sondern Teil der Infrastruktur, und wird wie alles andere von `Main` aufgerufen.

**Abhängigkeitsrichtung:** Alle Abhängigkeiten zeigen nach innen zur Domäne. Oberfläche → Anwendung → Domäne; Infrastruktur → Anwendung (implementiert die Ports) und → Domäne (speichert `Album` und `Photo`). Die Domäne kennt keine andere Schicht, die Anwendung kennt nur die Ports und nie die Adapter. Alle Objekte werden an einer Stelle erzeugt und übergeben (Composition Root, ADR-001).

**Entwurfsziele:** Die Architektur folgt aus den nichtfunktionalen Anforderungen.

| Anforderung | Ziel | Folge im Entwurf |
|---|---|---|
| NFA-03 Wartbarkeit | jeder Grenzwert an genau einer Stelle; Regeln ohne Oberfläche und Dateien testbar | Regeln nur in der Domäne; Speicher und Dateien hinter Ports (ADR-001) |
| NFA-02 Zuverlässigkeit | keine halben Zustände | erst prüfen, dann speichern; scheitert das Speichern, werden Kopie und Fotodaten wieder gelöscht (ADR-003, 6.1) |
| NFA-04 Datenschutz | nach dem Löschen keine Bilddaten mehr | eine Kopie je Foto; sie wird mit den Fotodaten gelöscht, sobald das Foto in keinem Album mehr liegt (A-17); übrige Kopien und Fotodaten werden beim nächsten Start entfernt (ADR-005, AK-09.4, AK-10.4) |
| KS-01 Datenschutz | nichts verlässt ohne Bestätigung das Gerät | Ablage im lokalen, nicht synchronisierten Anwendungsordner (A-12); keine Schnittstelle nach außen |
| NFA-01 Performance | 100 Fotos in höchstens 3 s, gemessen nach A-14 | die Domäne kennt keine Pixel, nur den Hash; ob Vorschaubilder nötig sind, zeigt die Messung (Abschnitt 10) |

**Warum diese Architektur und keine andere?**

| Alternative | Warum verworfen |
|---|---|
| Alles in der Oberfläche | Regeln nur über die Oberfläche testbar; jede weitere Oberfläche müsste die Regeln kopieren – widerspricht NFA-03 |
| Klassische drei Schichten (Oberfläche → Logik → Datenzugriff) | die Logik hinge von der Speicherung ab und wäre nur mit Dateien testbar; bei uns legt die Anwendung über Ports fest, was sie braucht |
| Ein Modul ohne Schichten | ohne Grenzen ist bei späteren Änderungen (Change Request) unklar, was betroffen ist |

Preis: mehr Klassen und Interfaces, dazu Code zum Umwandeln zwischen Domänenobjekten und Dateien.

## 2. Ports und Adapter

| Port | bietet an | Adapter | im Test | benutzt von |
|---|---|---|---|---|
| `AlbumRepository` | speichern, finden, alle finden, löschen, melden ob eine Albumdatei defekt ist (`hasUnreadableAlbums`, #172) | `FileAlbumRepository` – Albumdaten als JSON-Datei je Album (Datenablage unten) | `InMemoryAlbumRepository` | allen Use Cases |
| `PhotoRepository` | speichern, finden, nach Hash suchen (`findByHash`, A-18), löschen, übrige Fotodaten abgleichen (`deleteAllExcept`) – Titel, Beschreibung und Tags eines Fotos (ADR-005) | `FilePhotoRepository` – eine JSON-Datei je Foto | `InMemoryPhotoRepository` | `AddPhotoUseCase`, `AddPhotoToAlbumUseCase`, `RemovePhotoUseCase`, `DeleteAlbumUseCase`, `ShowAlbumUseCase`, `DescribePhotoUseCase`, `AssignTagUseCase`, `RemoveTagUseCase`, `CleanUpCopiesUseCase` |
| `ImageInspector` | lesbar?, Format, Größe, SHA-256 einer Datei der Nutzer:in – nur Fakten, entschieden wird in Domäne und Use Case | `FileImageInspector` | Fake mit festen Werten | `AddPhotoUseCase` |
| `PhotoStorage` | Kopie ablegen, lesen, löschen, übrige Kopien abgleichen (`deleteCopiesExcept`) – eine Kopie je Foto über die `PhotoId`, auch wenn das Foto in mehreren Alben liegt (ADR-005) | `FilePhotoStorage` | Fake | `AddPhotoUseCase`, `DeleteAlbumUseCase`, `ShowAlbumUseCase`, `RemovePhotoUseCase`, `CleanUpCopiesUseCase` |

Hier stehen nur Ports, die gebaut werden; der entworfene Port DescriptionSuggester steht in Abschnitt 11. Die Adapter legen alles im lokalen, nicht synchronisierten Anwendungsordner ab (A-12). Originale der Nutzer:in werden nur gelesen (A-02).

**Datenablage (Format Version 2, ADR-005):** Je Album eine JSON-Datei mit Verweisen, je Foto eine JSON-Datei mit seinen Daten, die Bildkopien flach daneben.

```
<Datenordner>/albums/<albumId>.json
<Datenordner>/photo-data/<photoId>.json
<Datenordner>/photos/<photoId>.<jpg|png>
```

```json
{
  "formatVersion": 2,
  "id": "2474739f-1a9c-4e32-8920-f4f99af51581",
  "name": "Urlaub 2026",
  "photos": [
    {
      "id": "b14b9c78-370c-4a20-ac08-79758adec5d0",
      "hash": "64c2963a90dc59d44120df2225352276d6ba90db99bbbfe0403cc98709013da6"
    }
  ]
}
```

```json
{
  "id": "b14b9c78-370c-4a20-ac08-79758adec5d0",
  "hash": "64c2963a90dc59d44120df2225352276d6ba90db99bbbfe0403cc98709013da6",
  "format": "JPEG",
  "sizeBytes": 4194304,
  "title": "Strand",
  "description": "",
  "tags": ["Urlaub"]
}
```

| Punkt | Festlegung |
|---|---|
| Felder | wie in `Album`, `PhotoRef` und `Photo`; `id` ist eine UUID (`AlbumId`, `PhotoId`), `hash` der SHA-256 als 64 Hex-Zeichen, `format` `JPEG` oder `PNG`. Das Album hält je Foto nur `id` und `hash`; Titel, Beschreibung und Tags stehen einmal in der Fotodatei und gelten in jedem Album, in dem das Foto liegt (CR-1.1) |
| `formatVersion` | eine Albumdatei ohne das Feld ist Version 1 (Fotos eingebettet, vor ADR-005). Sie liest nur die Migration; bis dahin gilt sie für die App wie eine defekte Datei und wird nicht überschrieben (#186). Eine unbekannte Version wird nicht gelesen; in beiden Fällen löscht der Abgleich beim Start nichts (CHANGE_REQUEST.md 5.3) |
| Fotodaten | unter `photo-data/`, nicht unter `photos/`, weil `deleteCopiesExcept` dort jede Datei löscht, die nicht `<photoId>.<jpg\|png>` heißt. Eine defekte Fotodatei gilt als nicht vorhanden; ist es die des vorhandenen Fotos, findet A-18 es nicht, und „Foto hinzufügen“ legt ein neues Foto an. Verloren geht nichts, die Datei bleibt (#181) |
| Bildkopien | eine je Foto, benannt nach der `PhotoId`, Endung aus `ImageFormat.fileExtension()`; `PhotoStorage` braucht keine `AlbumId`. Liegt dieselbe Datei schon als Foto vor, wird dieses aufgenommen, ohne zweite Kopie (A-18) |
| Datenordner | lokal und nicht synchronisiert (A-12); Windows z. B. `%LOCALAPPDATA%\PhotoAlbum`, macOS `~/Library/Application Support/PhotoAlbum` |
| Schreiben | jede Datei über eine temporäre Datei und anschließendes Ersetzen, damit bei einem Absturz der alte Stand bleibt (NFA-02) |
| Migration | `AlbumFormatMigration` läuft einmal beim Start, vor dem Abgleich (R-01): Aus jedem eingebetteten Foto wird eine Fotodatei mit derselben `PhotoId`, danach wird die Albumdatei als Version 2 geschrieben. Die Bildkopien bleiben, wo sie sind. Eine unterbrochene Migration läuft beim nächsten Start erneut mit demselben Ergebnis. Gleicher Inhalt in mehreren Alben wird nicht zusammengelegt (CHANGE_REQUEST.md 5.3). Bleibt eine Albumdatei unverändert oder scheitert die Migration, läuft der Abgleich nicht |
| Löschen | `AlbumRepository.delete` entfernt nur die Albumdatei. Fotodaten und Kopie eines Fotos löscht der Use Case nur, wenn das Foto danach in keinem Album mehr liegt (A-17), und nur, wenn keine Albumdatei defekt ist (R-02); bleibt etwas liegen, `Result.warning` (6.2, AK-09.3). Beim Start entfernt `CleanUpCopiesUseCase` über `deleteAllExcept` und `deleteCopiesExcept` alle Fotodaten und Kopien, auf die kein Album verweist (ADR-005, P-05) |

| Alternative | Warum verworfen |
|---|---|
| eine gemeinsame Datei für alle Alben | eine defekte Datei betrifft alle Alben, jede Änderung schreibt alles neu |
| ein Ordner je Album mit den Kopien darin | `PhotoStorage` bräuchte in jeder Methode eine `AlbumId`; das ändert die Ports aus ADR-001 und ADR-002 |
| Datenordner im Home-Verzeichnis | kann in einem synchronisierten Ordner liegen (A-12) |

## 3. Wo wohnen die Geschäftsregeln?

Die GR-IDs sind in `REQUIREMENTS.md` nicht ausgeschrieben. Diese Zuordnung verbindet GR-01 bis GR-05 aus den Domäneninvarianten mit ihren A-/AE-Quellen und ordnet die ergänzenden Regeln A-06 und AE-03 als GR-06 und GR-07 ein. GR-08 und GR-09 sind die Tag-Regeln aus CR-1; GR-07 gilt seit CR-1 nach A-17.

| Regel | Quelle | Klasse/Methode | Test(s) |
|---|---|---|---|
| GR-01: Albumname nach Trim 1–50 Zeichen | A-04 | `AlbumName` / Konstruktor | `AlbumNameTest.rejectsBlankName`, `acceptsFiftyCharacters`, `rejectsFiftyOneCharacters`, `countsEmojiAsOneCharacter`; `CreateAlbumUseCaseTest.rejectsFiftyOneCharacters`; `RenameAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| GR-02: höchstens 100 Fotos je Album | AE-01 | `Album.addPhoto` | `AlbumTest.acceptsHundredthPhoto`, `rejectsHundredAndFirstPhoto`; `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| GR-03: kein identisches Foto (gleicher SHA-256) im selben Album | A-05 | `Album.addPhoto` | `AlbumTest.rejectsDuplicateContent`, `allowsSameContentInOtherAlbum`; `AddPhotoUseCaseTest.rejectsDuplicateWithOtherFileName` |
| GR-04: nur JPEG/PNG und höchstens 50 MB | A-03, A-01 | `Photo` / Konstruktor | `PhotoTest.rejectsUnknownFormat`, `acceptsExactlyMaxSize`, `rejectsOneByteOverMaxSize`; `AddPhotoUseCaseTest.rejectsUnsupportedFormat`, `rejectsOneByteOverFiftyMegabytes` |
| GR-05: Titel ≤ 100, Beschreibung ≤ 500 Zeichen, beide optional; gelten in jedem Album des Fotos (CR-1.1) | AE-02, AE-04, AE-05, A-15 | `Photo.describe` | `PhotoTest.rejectsTooLongTitle`, `acceptsHundredCharacterTitle`, `acceptsFiveHundredCharacterDescription`, `rejectsTooLongDescriptionAtomically`, `acceptsEmptyTitleAndDescription`, `acceptsTitleWithMaxEmojis`, `rejectsTitleWithTooManyEmojis`, `acceptsDescriptionWithMaxEmojis`, `rejectsDescriptionWithTooManyEmojis`; `DescribePhotoUseCaseTest.rejectsTooLongTitle`, `rejectsTooLongDescription` |
| GR-06: Albumname eindeutig, sonst nächste Zahl anhängen | A-06 | `AlbumName.madeUniqueAmong`; `CreateAlbumUseCase.execute`, `RenameAlbumUseCase.execute` | `AlbumNameTest.appendsOneToTakenName`, `usesNextFreeNumber`; `CreateAlbumUseCaseTest.appendsOneToTakenName`, `rejectsSuffixOverFiftyCharacters`; `RenameAlbumUseCaseTest.appendsOneToTakenName`, `rejectsSuffixOverFiftyCharacters` |
| GR-07: Album löschen bzw. Foto entfernen löscht Fotodaten und Bildkopie jedes Fotos, das danach in keinem Album mehr liegt; Fotos in einem anderen Album bleiben | AE-03, A-17 | `DeleteAlbumUseCase.execute`, `RemovePhotoUseCase.execute` → `PhotoAccess.deleteOrphans` | `DeleteAlbumUseCaseTest.deletesAlbumWithItsCopies`, `keepsEverythingWhenAlbumCannotBeDeleted`, `keepsPhotoThatIsInAnotherAlbum`, `keepsPhotoDataWhenAnotherAlbumFileIsUnreadable`; `RemovePhotoUseCaseTest.removesPhotoAndItsCopy`, `otherAlbumKeepsRemovedPhotoWithTitle` |
| GR-08: Tag nach Trim 1–20 Zeichen, ein Emoji zählt als ein Zeichen; Vergleich ohne Groß-/Kleinschreibung | CR-1.3, A-19, A-20 | `PhotoTag` / Konstruktor, `equals` | `PhotoTagTest.acceptsOneCharacter`, `acceptsMaxLength`, `rejectsTooLong`, `rejectsEmpty`, `rejectsBlank`, `stripsWhitespace`, `acceptsMaxEmojis`, `rejectsTooManyEmojis`; `ShowAlbumUseCaseTest.filtersAlbumPhotosByTagIgnoringCase` |
| GR-09: höchstens 5 Tags je Foto, jeder Tag nur einmal; erst Duplikat, dann Anzahl prüfen; einen fehlenden Tag entfernen ist kein Fehler | CR-1.3, A-22 | `Photo.assignTag`, `Photo.removeTag` | `PhotoTest.acceptsFifthTag`, `rejectsSixthTag`, `rejectsTagThatDiffersOnlyInCase`, `reportsDuplicateTagBeforeTooManyTags`; `AssignTagUseCaseTest.rejectsSixthTag`; `RemoveTagUseCaseTest.removingMissingTagChangesNothing` |

Fehlerfalltests prüfen den unveränderten Zustand: Albumname- und Use-Case-Tests vergleichen die gespeicherten Namen, GR-02/03 prüfen die Fotoanzahl, und die Use-Case-Tests zu abgelehnten Bildformaten bzw. zu großen Bildern prüfen Album und Bildkopien. GR-05 prüft, dass Titel und Beschreibung bei einem Fehler unverändert bleiben. Bei GR-07 lässt ein fehlgeschlagenes Löschen des Albums Album und Kopien unverändert. Das Löschen von Fotodaten und Bildkopien liegt im Use Case, weil die Domäne keine Speicherung kennt und nur dort alle Alben bekannt sind; die Kopienverwaltung folgt NFA-04 und ADR-005. GR-09 prüft bei einem Fehler, dass die Tags des Fotos unverändert bleiben.

In welcher Reihenfolge die Regeln beim Hinzufügen geprüft werden, steht in 6.1 (A-13).

**Keine Geschäftsregeln:** A-02 (Systemgrenze) · A-12 (wo gespeichert wird → ADR-005) · A-08 (wie angezeigt wird) · A-18 (vorhandenes Foto aufnehmen: Ablauf in `AddPhotoUseCase`; die Regel „kein Duplikat im Album“ bleibt GR-03) · A-21 (Auswahl des Filters: `ShowAlbumUseCase.tagsOf`) · Rückfrage vor dem Löschen (Oberfläche).

## 4. CRC-Karten

![CRC-Karten Photo Album](docs/design/crc-karten.svg)

Grundlage sind UC-05 Foto hinzufügen, UC-07 Foto beschreiben und alle Geschäftsregeln; die Karte `DeleteAlbumUseCase` ist beim Abgleich mit dem Sequenzdiagramm „Album löschen“ dazugekommen. Mit CR-1 kamen die Karten `PhotoTag` und `PhotoRepository` dazu; `Album` hält nur noch Verweise, Titel, Beschreibung und Tags stehen auf der Karte `Photo`. Jede Geschäftsregel steht auf genau einer Karte; die Namensregeln (A-04, A-06) stehen auf der Karte `AlbumName`, die Tag-Regeln auf `PhotoTag` (A-19, A-20) und `Photo` (A-22).

`AddPhotoUseCase` hat 7 Verantwortlichkeiten und 6 Mitarbeiter und liegt damit über der Faustregel (mehr als 5 Verantwortlichkeiten oder mehr als 3 Mitarbeiter → Karte teilen). Er wird bewusst nicht geteilt: Er koordiniert nur, jede Prüfung und Speicherung liegt bei einer eigenen Klasse. Mit CR-1 kamen die Suche nach einem vorhandenen Foto (A-18) und das Speichern der Fotodaten dazu.

## 5. Klassendiagramm

![Klassendiagramm Photo Album](docs/design/klassendiagramm.svg)

Domäne, Anwendung und Ports aus den CRC-Karten, dazu die Adapter der Infrastruktur. Gezeigt sind die drei Use Cases mit CRC-Karte, `CleanUpCopiesUseCase`, aus CR-1 `AddPhotoToAlbumUseCase` und `AssignTagUseCase`, dazu `Result` und, als „nur Entwurf“, `SuggestDescriptionUseCase`; dazu nur entscheidungsrelevante Methoden. Die übrigen Use Cases stehen in Abschnitt 1; die Hilfsklassen `AlbumAccess` und `PhotoAccess` sind nicht gezeichnet.

| Element | Bedeutung | Quelle |
|---|---|---|
| `AlbumName(value)`, `AlbumName.madeUniqueAmong(otherNames)` | prüft den Namen (1–50 Zeichen nach Trim, ein Emoji zählt als ein Zeichen) und hängt bei einem vorhandenen Namen eine Zahl an; die Namen der anderen Alben holt der Use Case über `findAll()` | A-04, A-06 |
| `Album(id, name)`, `Album.rename(newName)` | nehmen einen `AlbumName`, der schon geprüft ist | A-04 |
| `Album.addPhoto` | prüft erst auf Duplikat, dann auf höchstens 100 Fotos | A-05, AE-01, A-13 |
| `Album.contains`, `Album.removePhoto` | das Album prüft und entfernt nur den Verweis; das Foto selbst bleibt (A-17 entscheidet der Use Case) | CR-1.2, A-17 |
| `Photo.describe` | Titel ≤ 100, Beschreibung ≤ 500 Zeichen, beide optional; gilt in jedem Album des Fotos | AE-02, AE-04, AE-05, A-15, CR-1.1 |
| `PhotoTag(value)`, `Photo.assignTag`, `Photo.removeTag` | Tag 1–20 Zeichen nach Trim, Vergleich ohne Groß-/Kleinschreibung; höchstens 5 Tags, erst Duplikat, dann Anzahl; fehlenden Tag entfernen ändert nichts | CR-1.3, A-19, A-20, A-22 |
| `Photo(id, hash, format, sizeBytes)` | prüft erst JPEG/PNG, dann höchstens 50 MB; gespeichert wird nur der Hash (`ContentHash`) | A-03, A-01, A-13 |
| Konstanten in `AlbumName` (`MAX_LENGTH`), `Album` (`MAX_PHOTOS`), `Photo` (`MAX_SIZE_BYTES`, `ALLOWED_FORMATS`, `MAX_TITLE_LENGTH`, `MAX_DESCRIPTION_LENGTH`, `MAX_TAGS`) und `PhotoTag` (`MAX_LENGTH`) | jeder Grenzwert steht an genau einer Stelle | NFA-03, A-01, A-03, A-04, AE-01, AE-02, AE-04, CR-1.3 |
| `Album 1 ◆— 0..100 PhotoRef` → `Photo` | Komposition nur noch für die Verweise (Id und Hash); das Foto ist ein eigenes Objekt und kann in mehreren Alben liegen. Gelöscht wird es erst, wenn kein Album mehr darauf verweist | AE-01, CR-1.1, A-17, ADR-005 |
| `Photo 1 ◆— 0..5 PhotoTag` | die Tags gehören zum Foto und gelten in jedem Album | CR-1.3 |
| `PhotoRepository` | Fotodaten (Titel, Beschreibung, Tags) einmal je Foto; `findByHash` für A-18 | ADR-005, A-18 |
| `PhotoStorage` | eine Kopie je Foto, abgelegt über die `PhotoId`, auch wenn das Foto in mehreren Alben liegt | ADR-005 |
| `AlbumRepository.hasUnreadableAlbums` | ist eine Albumdatei defekt oder noch nicht migriert, löscht kein Use Case Fotos ohne Album | #172, #186, R-02 |
| `PhotoRepository.deleteAllExcept`, `PhotoStorage.deleteCopiesExcept`, `CleanUpCopiesUseCase` | löscht beim Start alle Fotodaten und Kopien, auf die kein Album verweist | ADR-005, NFA-04, AK-09.4, AK-10.4 |
| `directory` | lokaler, nicht synchronisierter Anwendungsordner | A-12 |
| benutzt / realisiert | der Use Case kennt nur das Interface; der Adapter setzt den Port um | ADR-001 |
| `Result` | Rückgabe jedes Use Case mit `ok`, `warning(Grund)`, `error(Grund)`; die Oberfläche zeigt nur die Meldung daraus | ADR-003 |

**Fehlerbehandlung (ADR-003):** Verstößt eine Aktion gegen eine Regel, wirft die Domäne eine Exception. Der Use Case fängt sie und gibt der Oberfläche ein `Result` zurück:

| Result | bedeutet | Quelle |
|---|---|---|
| `Result.ok` | Aktion ausgeführt | – |
| `Result.warning(Grund)` | Aktion ausgeführt, aber nicht vollständig | NFA-04, AK-09.3, AK-10.3 |
| `Result.error(Grund)` | Aktion abgelehnt oder Speichern gescheitert; gespeicherter Stand unverändert | NFA-02 |

Im Code ist `Result` generisch (`Result<T>`) und der Grund ein `Reason`-Enum; im Diagramm ist es vereinfacht.

## 6. Sequenzdiagramme

### 6.1 Foto hinzufügen (UC-05)

![Sequenzdiagramm Foto hinzufügen](docs/design/sequenz-foto-hinzufuegen.svg)

Grundlage: UC-05 · FA-01 bis FA-04 · A-05, A-13, A-18 · NFA-02 · AK-02.8, AK-03.5, AK-NFA-02.1

**Prüfreihenfolge (A-13):**

| Nr. | Prüfung | wer | Quelle |
|---|---|---|---|
| 1 | Datei lesbar | `AddPhotoUseCase` (Fakten von `ImageInspector`) | FA-02 |
| 2 | JPEG oder PNG | `Photo` | A-03 |
| 3 | höchstens 50 MB | `Photo` | A-01 |
| 4 | nicht schon im Album | `Album` | A-05 |
| 5 | weniger als 100 Fotos | `Album` | AE-01 |

Die erste fehlgeschlagene Prüfung beendet den Ablauf; gemeldet wird nur ihr Grund (AK-02.8). Gezeichnet ist der Fehlerpfad „Duplikat“, die übrigen Ablehnungen laufen genauso. Vor Prüfung 4 sucht der Use Case über `findByHash` ein vorhandenes Foto mit gleichem Inhalt (A-18); gibt es eins, prüft `Album.addPhoto` dieses Foto, und gespeichert wird nur das Album.

| Punkt | Festlegung |
|---|---|
| erst prüfen, dann speichern | `storeCopy` und beide `save` stehen nur im Zweig „kein Fehler“; bei einer Ablehnung wird nichts abgelegt und nichts gespeichert (NFA-02) |
| Reihenfolge beim neuen Foto | Bildkopie → Fotodatei → Albumdatei. Die Albumdatei zuletzt, damit kein Album auf ein Foto ohne Daten verweist |
| Speichern scheitert | der Use Case löscht in umgekehrter Reihenfolge, was schon gespeichert ist (`PhotoRepository.delete`, `deleteCopy`), und gibt `Result.error` zurück (NFA-02, AK-NFA-02.1); was dabei liegen bleibt, entfernt der Abgleich beim Start |
| vorhandenes Foto (A-18) | keine zweite Kopie und keine neue Fotodatei; nur `save(album)` (AK-03.5) |
| Konsistenz | jede Nachricht ist eine Methode im Klassendiagramm |

### 6.2 Album löschen (UC-04)

![Sequenzdiagramm Album löschen](docs/design/sequenz-album-loeschen.svg)

Grundlage: UC-04 · FA-09 · AE-03 · A-17 · NFA-04 · AK-09.1 bis AK-09.6

| Punkt | Festlegung |
|---|---|
| Rückfrage | entscheidet die Oberfläche; bei Abbruch wird der Use Case nicht aufgerufen (AK-09.2). So bleiben Use Case und Domäne ohne Oberfläche testbar (NFA-03). |
| Reihenfolge | Verweise holen → Album löschen → prüfen, welche Fotos in keinem übrigen Album mehr liegen → deren Fotodaten und Kopien löschen. Andersherum könnte ein Fehler ein Album übrig lassen, dessen Fotos schon fehlen. So ist das Album auch dann gelöscht, wenn danach etwas nicht gelöscht werden kann (AK-09.3). |
| Foto in einem anderen Album | bleibt mit Fotodaten und Kopie erhalten (A-17, AK-09.5, AK-09.6). Dafür liest der Use Case alle übrigen Alben (`findAll`, `PhotoAccess.deleteOrphans`) |
| Albumdatei defekt | meldet `hasUnreadableAlbums` eine defekte oder noch nicht migrierte Albumdatei, löscht der Use Case kein Foto, weil sie es enthalten könnte, und gibt `Result.warning` zurück (#172, R-02) |
| Kopie lässt sich nicht löschen | der Use Case macht mit den übrigen Fotos weiter und gibt `Result.warning` zurück; die Oberfläche zeigt die Albenübersicht ohne das Album und einen Hinweis (AK-09.3). Reste entfernt der Abgleich beim nächsten Start (ADR-005, NFA-04, AK-09.4). Beim Entfernen eines Fotos gilt dasselbe (AK-10.3 bis AK-10.6). |

## 7. Entwurfsmuster

Ein Muster wird nur für ein benanntes Problem eingesetzt; jedes eingesetzte Muster hat ein ADR.

| Muster | eingesetzt | Problem bzw. Grund |
|---|---|---|
| Repository | ja | Speicher austauschbar, Regeln ohne Dateien testbar (NFA-03) → ADR-001 |
| Adapter | ja | die `File…`-Klassen übersetzen die Ports auf das Dateisystem → ADR-001 |
| Strategy | nein | keine austauschbaren Varianten (z. B. ist keine Sortierung gefordert) |
| Factory Method | nein | die Auswahl der Implementierung muss nicht konfigurierbar sein; die Composition Root reicht (ADR-001) |
| Observer | nein | eine Ansicht je Aktion; der Use Case gibt ein `Result` zurück |
| Template Method | nein | kein fester Ablauf mit variablem Schritt (z. B. ist kein Vorschaubild je Format gefordert) |
| Singleton | nein | versteckte globale Abhängigkeit, schlecht testbar; Composition Root statt Singleton |

## 8. Architekturentscheidungen

| ADR | Entscheidung | verworfen |
|---|---|---|
| [ADR-001](docs/adr/ADR-001-repository.md) Speicher hinter Interfaces | Ports in der Anwendung, `File…`-Adapter in der Infrastruktur, InMemory und Fakes in Tests, Composition Root | direkter Dateizugriff im Use Case · Factory |
| [ADR-002](docs/adr/ADR-002-kopie-je-album.md) Kopie je Album – **ersetzt durch ADR-005** (CR-1) | eigene Kopie je Album im lokalen Anwendungsordner (A-07, A-12); übrige Kopien beim Start entfernen | gemeinsame Kopie je Foto · nur Verweis auf das Original · Liste gescheiterter Kopien |
| [ADR-003](docs/adr/ADR-003-fehlerbehandlung.md) Fehlerbehandlung | Exception in der Domäne, `Result` an die Oberfläche (ok, warning, error); erst prüfen, dann speichern | Exceptions bis in die Oberfläche · `true`/`false` oder Fehlercodes · `Result.ok` mit Hinweis |
| [ADR-004](docs/adr/ADR-004-build-werkzeug.md) Build mit Maven Wrapper | Maven mit Wrapper, feste Versionen, JaCoCo-Report in der CI | Gradle · Maven ohne Wrapper |
| [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md) Foto als eigenes Objekt | `Photo` mit eigener Speicherung (`PhotoRepository`), das Album hält nur Verweise, eine Bildkopie je Foto; Fotos ohne Album werden gelöscht (A-17); Migration der Albumdateien beim Start | Foto weiter in `album.json` einbetten und in allen Alben nachziehen · Kopie über den Hash benennen, Foto weiter je Album · eine gemeinsame `photos.json` · Fotodaten unter `photos/` |

Weitere Festlegungen: Oberfläche mit JavaFX · Album- und Fotodaten als JSON-Datei je Album bzw. je Foto (Abschnitt 2, Datenablage).

## 9. Konsistenzprüfung

| geprüft | Ergebnis |
|---|---|
| Sequenz „Album löschen“ ↔ CRC-Karten: Gehört jede Nachricht zu einer Verantwortlichkeit? | Karte `DeleteAlbumUseCase` fehlte → ergänzt; die übrigen Nachrichten passen |
| Klassendiagramm ↔ CRC-Karten | `Album.describePhoto` und `PhotoStorage.readCopy` fehlten auf den Karten → ergänzt |
| Sequenz „Foto hinzufügen“ ↔ Klassendiagramm: Ist jede Nachricht eine Methode? | ja, keine Inkonsistenz |
| Klassendiagramm ↔ ADR-002: Ist der Abgleich beim Start abgebildet? | fehlte → `deleteCopiesExcept` und `CleanUpCopiesUseCase` ergänzt |
| CR-1 (#90): Klassendiagramm, CRC-Karten und Sequenzdiagramme ↔ Code nach #183 bis #187 | `Album.describePhoto` entfällt, `Album` hält `PhotoRef`; neu `PhotoRepository`, `PhotoTag`, `hasUnreadableAlbums`, `AddPhotoToAlbumUseCase`, `AssignTagUseCase` → alle drei Diagramme und die Karten angepasst |
| CR-1: Sequenz „Foto hinzufügen“ ↔ Klassendiagramm: Ist jede Nachricht eine Methode? | ja; neu `findByHash`, `PhotoRepository.save` und `delete` |
| CR-1: Sequenz „Album löschen“ ↔ CRC-Karte `DeleteAlbumUseCase` | `hasUnreadableAlbums` und `findAll` stehen auf der Karte („prüft, welche Fotos in keinem Album mehr liegen“) |

## 10. Bekannte Schwächen

| Schwäche | Warum in Kauf genommen / Gegenmaßnahme |
|---|---|
| Jedes Foto liegt zweimal auf der Festplatte: als Original und als Kopie der App (seit ADR-005 nur noch einmal, auch in mehreren Alben) | dafür funktioniert ein Album unabhängig vom Original (A-02) |
| Löschen und Entfernen lesen alle Albumdateien, um Fotos ohne Album zu finden | nötig für A-17; für eine Desktop-App mit wenigen Alben angemessen (ADR-005) |
| Ist eine Albumdatei defekt oder noch nicht migriert, löscht die App keine Fotos ohne Album, und das Album fehlt ohne eigenen Hinweis in der Übersicht | so geht kein Foto verloren (R-02, #172, #186); der Grund steht im Log. In dieser Zeit kann die Nutzer:in ein Album mit demselben Namen anlegen; nach der Migration gibt es den Namen dann zweimal (FA-06, A-06) |
| Nach der Migration kann es mehrere Fotos mit gleichem Inhalt geben | Titel aus verschiedenen Alben bleiben erhalten; A-18 nimmt das Foto mit der kleinsten `PhotoId` (Abschnitt 2) |
| Scheitert das Löschen einer Kopie, bleibt sie bis zum nächsten Start liegen | NFA-04 lässt das zu; die Nutzer:in bekommt einen Hinweis (`Result.warning`, AK-09.3, AK-10.3), der Abgleich beim Start entfernt die Kopie (ADR-005, AK-09.4, AK-10.4) |
| Die ganze Bilddatei (bis 50 MB) wird für den SHA-256 gelesen | nötig für „identisch“ (A-05); die Dauer wird beim Performance-Test für NFA-01 gemessen (A-14) |
| Fotos werden ohne Vorschaubilder geladen | ob das für NFA-01 reicht, zeigt der Performance-Test |
| Die Ports benutzen Dateipfade (`Path`) | für eine Desktop-App mit lokalen Dateien angemessen; ein eigener Typ brächte nur Umwandlungscode – die Domäne bleibt frei davon |

## 11. KI-Komponente

Die Funktion „Beschreibung vorschlagen“ ist nur entworfen (Won't), deshalb nur im Klassendiagramm und nicht in der Komponentenübersicht (REQUIREMENTS 2.1 und 9). Sie ist eine einzelne Anfrage an ein Sprachmodell und kein Agent mit Tools (KS-02); der Agent in REQUIREMENTS 9.1 beschreibt nur das Angriffsszenario. `SuggestDescriptionUseCase.execute(albumId, photoId)` lädt das Album über `AlbumRepository` und das Foto über `PhotoRepository`, holt seine Kopie über `PhotoStorage.readCopy` und fragt den Port `DescriptionSuggester` (`suggest(image: byte[]): String`) an; der Adapter `LlmDescriptionSuggester` setzt ihn auf einen KI-Dienst um (Adapter wie in ADR-001). Guardrails: Der Adapter entfernt die Metadaten, begrenzt die Dauer der Anfrage und gibt nur Text zurück (KS-02); der Use Case prüft die Länge mit `Photo.MAX_DESCRIPTION_LENGTH` und gibt bei zu langem Text keinen Vorschlag zurück (KS-03, NFA-03); die Oberfläche fragt vor dem Senden nach (KS-01), kennzeichnet den Text als Vorschlag und speichert ihn erst nach Bestätigung über `DescribePhotoUseCase` (KS-03). Der Adapter würde jede Anfrage protokollieren (REQUIREMENTS 9.2); wie genau, und das Verhalten bei Ausfall des Dienstes, werden erst festgelegt, wenn die Funktion gebaut wird.
