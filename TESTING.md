# Testkonzept – Photo Album

Dieses Dokument beschreibt die Teststrategie und die Umsetzung der Akzeptanzkriterien aus [REQUIREMENTS.md](REQUIREMENTS.md). Die KI-Funktion ist gemäß [ARCHITECTURE.md, Abschnitt 11](ARCHITECTURE.md#11-ki-komponente) nur entworfen und nicht implementiert.

## 1. Teststrategie

| Stufe | Zweck und Umfang |
|---|---|
| Unit | Domänenregeln und Use Cases ohne Oberfläche oder Dateisystem; Fakes `InMemoryAlbumRepository`, `FakeImageInspector` und `FakePhotoStorage` (ADR-001). Regeltests sollen unter 30 Sekunden laufen (NFA-03). |
| Integration | Use Cases mit den echten Datei-Adaptern in isolierten `@TempDir`-Verzeichnissen. |
| System | App-Abläufe über die Oberfläche; manuell und mit Beobachtungen protokolliert. |
| Abnahme | Akzeptanzkriterien gegen die fachlichen Abläufe prüfen. |

Verwendet werden JUnit 5 und JaCoCo; Voraussetzung ist JDK 21 mit `JAVA_HOME` auf dieses JDK. Die komplette Testsuite samt Coverage-Bericht läuft mit:

```sh
./mvnw verify
```

Unter Windows lautet der entsprechende Befehl `.\mvnw.cmd verify`. Der JaCoCo-Bericht liegt nach erfolgreichem `verify` unter `target/site/jacoco/index.html`. Jeder automatisierte Akzeptanztest nennt seine AK-ID im Testnamen oder in `@DisplayName`; Fehlerfälle prüfen zusätzlich den unveränderten gespeicherten Zustand.

## 2. Blackbox-Verfahren

### 2.1 Äquivalenzklassen und Grenzwertanalyse

Die Längen werden nach dem Entfernen der Leerzeichen am Rand gezählt. Emojis zählen gemäß A-04/A-15 als ein Zeichen. Bei doppelten Albumnamen wird „ 1“ bzw. die nächste freie Zahl angehängt; wird dadurch die Obergrenze überschritten, wird abgelehnt (A-06).

**Äquivalenzklassen für Albumnamen** (FA-06, FA-08; A-04, A-06)

| Klasse | Beschreibung | Repräsentant | Erwartetes Ergebnis | Testmethode |
|---|---|---|---|---|
| ÄK1 gültig | 1–50 Zeichen | `Urlaub 2026` | Name wird akzeptiert | `AlbumNameTest.acceptsOneCharacter`, `AlbumNameTest.acceptsFiftyCharacters` |
| ÄK2 ungültig | leer | `""` | abgelehnt; kein Album gespeichert | `AlbumNameTest.rejectsBlankName` |
| ÄK3 ungültig | nur Leerzeichen | `" "` | abgelehnt; kein Album gespeichert | `AlbumNameTest.rejectsBlankName` |
| ÄK4 ungültig | mehr als 50 Zeichen | 51 × `a` | abgelehnt; Zustand unverändert | `AlbumNameTest.rejectsFiftyOneCharacters` |
| ÄK5 ungültig | `null` | `null` | abgelehnt, kein Absturz | `AlbumNameTest.rejectsNull` |
| ÄK6 gültig | Leerzeichen am Rand | `" Party "` | wird als `Party` gespeichert | `AlbumNameTest.stripsSurroundingWhitespace` |
| ÄK7 gültig | Emoji im Namen | `Urlaub 🏖️` | akzeptiert; Emoji zählt als ein Zeichen | `AlbumNameTest.countsEmojiAsOneCharacter` |
| ÄK8 gültig | Name ist bereits vergeben | `Urlaub`, `urlaub`, `Urlaub 1` | Zahl wird eindeutig ergänzt; Groß-/Kleinschreibung wird ignoriert | `AlbumNameTest.appendsOneToTakenName`, `comparesIgnoringCase`, `appendsToEnteredName`, `usesNextFreeNumber`; entsprechende Tests in `CreateAlbumUseCaseTest` und `RenameAlbumUseCaseTest` |
| ÄK9 gültig | Umbenennen in den eigenen Namen | `Urlaub` → `Urlaub` | Name bleibt unverändert | `AlbumNameTest.renameToOwnNameKeepsName`, `RenameAlbumUseCaseTest.renameToOwnNameKeepsName` |

**Grenzwerte**

| Regel | Grenze/Werte | Erwartetes Ergebnis | Testmethode |
|---|---|---|---|
| Albumname | 0 (leer oder nur Leerzeichen) | abgelehnt, kein Album gespeichert | `AlbumNameTest.rejectsBlankName`, `CreateAlbumUseCaseTest.rejectsBlankName` |
| Albumname | 1 | gültig | `AlbumNameTest.acceptsOneCharacter` |
| Albumname | 49 | gültig | `AlbumNameTest.acceptsFortyNineCharacters` |
| Albumname | 50 | gültig | `AlbumNameTest.acceptsFiftyCharacters` |
| Albumname | 51 | abgelehnt; Zustand unverändert | `AlbumNameTest.rejectsFiftyOneCharacters`, `CreateAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| Albumname | `" Party "`; Emoji | getrimmt gültig; Emoji zählt als ein Zeichen | `AlbumNameTest.stripsSurroundingWhitespace`, `AlbumNameTest.countsEmojiAsOneCharacter` |
| Albumname doppelt | 48 Zeichen + „ 1“ = 50 | angelegt | `AlbumNameTest.acceptsSuffixUpToFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsSuffixAtFiftyCharacterLimit` |
| Albumname doppelt | 49 Zeichen + „ 1“ = 51 | abgelehnt; gespeicherte Namen unverändert | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `CreateAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| Albumname doppelt | gleiche Schreibweise, andere Groß-/Kleinschreibung, Zahl im Namen, nächste freie Zahl | eindeutiger Name gemäß A-06 | `AlbumNameTest.comparesIgnoringCase`, `AlbumNameTest.appendsToEnteredName`, `AlbumNameTest.usesNextFreeNumber`, entsprechende Tests in `CreateAlbumUseCaseTest` |
| Fotos je Album | 99 → 100 | das 100. Foto wird angenommen | `AlbumTest.acceptsHundredthPhoto`, `AddPhotoUseCaseTest.acceptsHundredthPhoto` |
| Fotos je Album | 100 → 101 | abgelehnt; Album bleibt bei 100 | `AlbumTest.rejectsHundredAndFirstPhoto`, `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| Titel | 0, 1, 99, 100 Zeichen | gültig; optionaler leerer Titel bleibt leer | `PhotoTest.acceptsEmptyTitleAndDescription`, `PhotoTest.acceptsTitleInsideLengthBoundaries`, `PhotoTest.acceptsHundredCharacterTitle` |
| Titel | 101 Zeichen | abgelehnt; alter Titel bleibt erhalten | `PhotoTest.rejectsTooLongTitle`, `PhotoTest.rejectsTitleWithTooManyEmojis` |
| Beschreibung | 0, 1, 499, 500 Zeichen | gültig; Titel bleibt unverändert | `PhotoTest.acceptsEmptyTitleAndDescription`, `PhotoTest.acceptsDescriptionInsideLengthBoundaries`, `PhotoTest.acceptsFiveHundredCharacterDescription` |
| Beschreibung | 501 Zeichen | abgelehnt; vorheriger Titel und Beschreibung bleiben erhalten | `PhotoTest.rejectsTooLongDescriptionAtomically`, `DescribePhotoUseCaseTest.rejectsTooLongDescription` |

### 2.2 Entscheidungstabelle „Foto hinzufügen“

Die Bedingungen werden in der Reihenfolge aus A-13 geprüft. Nur der erste Fehler wird gemeldet. „–“ bedeutet, dass die Prüfung nach einem vorherigen Fehler nicht mehr stattfindet.

| Bedingung/Ergebnis | R1 | R2 | R3 | R4 | R5 | R6 | R7 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Datei lesbar | Nein | Ja | Ja | Ja | Ja | Ja | Ja |
| Format JPEG/PNG | – | Nein | Ja | Ja | Ja | Ja | Ja |
| höchstens 50 MB | – | – | Nein | Ja | Ja | Ja | Ja |
| Inhalt noch nicht im Album | – | – | – | Nein | Ja | Ja | Ja |
| Album hat weniger als 100 Fotos | – | – | – | – | Nein | Ja | Ja |
| Speichern klappt | – | – | – | – | – | Nein | Ja |
| Keine Bildkopie bleibt nach fehlgeschlagenem Speichern übrig (ADR-003) | – | – | – | – | – | Ja | – |
| Ergebnis | nicht lesbar | Formatfehler | zu groß | Duplikat | Album voll | Speicherfehler | Foto hinzugefügt |
| Album unverändert | Ja | Ja | Ja | Ja | Ja | Ja | – |
| Testmethode | `rejectsUnreadableFile` | `rejectsUnsupportedFormat` | `rejectsOneByteOverFiftyMegabytes` | `rejectsDuplicateWithOtherFileName` | `rejectsWhenAlbumIsFull` | `saveFailureLeavesNoTrace` | `addsValidPhoto` |
| AK | AK-02.3 | AK-02.2, AK-02.4, AK-02.7 | AK-02.6 | AK-03.2, AK-03.4 | AK-04.3 | AK-NFA-02.1 | AK-02.1, AK-03.1, AK-04.1 |

Zusätzliche Reihenfolgefälle: PDF mit 60 MB ergibt nur den Formatfehler (AK-02.8); bei vollem Album mit Duplikat wird nur das Duplikat gemeldet (A-13). Siehe `AddPhotoUseCaseTest.reportsFormatBeforeSize` und `AddPhotoUseCaseTest.reportsDuplicateBeforeFullAlbum`.

## 3. Traceability: Akzeptanzkriterium → Test

Die Art kennzeichnet den Akzeptanztest als Normal-, Fehler-, Grenz- oder Abbruchfall. Manuelle Ergebnisse gelten erst als dokumentiert, wenn ein Protokoll mit Datum, Tester:in und Commit-Version vorliegt.

| AK | Art | Verfahren | Testmethode / Status |
|---|---|---|---|
| AK-01.1 | Normal | Systemtest | ausstehend; Testprotokoll mit Datum, Tester:in und Commit-Version fehlt |
| AK-01.2 | Fehler | Systemtest | ausstehend; Testprotokoll mit Datum, Tester:in und Commit-Version fehlt |
| AK-02.1 | Normal | Entscheidungstabelle | `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-02.2 | Fehler | Entscheidungstabelle | `AddPhotoUseCaseTest.rejectsUnsupportedFormat` |
| AK-02.3 | Fehler | Entscheidungstabelle, Security | `AddPhotoUseCaseTest.rejectsUnreadableFile`, `FileInputSecurityTest.rejectsMissingFile` |
| AK-02.4 | Fehler | Entscheidungstabelle, Security | `FileImageInspectorTest.textFileWithJpgExtensionIsUnknown`, `FileInputSecurityTest.rejectsTextRenamedAsJpg` |
| AK-02.5 | Grenze | Grenzwertanalyse | `AddPhotoUseCaseTest.acceptsExactlyFiftyMegabytes`, `PhotoTest.acceptsExactlyMaxSize` |
| AK-02.6 | Grenze | Grenzwertanalyse, Security | `AddPhotoUseCaseTest.rejectsOneByteOverFiftyMegabytes`, `FileInputSecurityTest.rejectsSparsePngOverMaximumSize` |
| AK-02.7 | Fehler | Äquivalenzklasse, Security | `PhotoTest.rejectsUnknownFormat`, `FileInputSecurityTest.rejectsGifFile` |
| AK-02.8 | Fehler | Entscheidungstabelle | `PhotoTest.reportsFormatBeforeSize`, `AddPhotoUseCaseTest.reportsFormatBeforeSize` |
| AK-03.1 | Normal | Entscheidungstabelle | `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-03.2 | Fehler | Entscheidungstabelle, Integration | `AlbumTest.rejectsDuplicateContent`, `AlbumPersistenceIntegrationTest.duplicateIsDetectedAfterRestart` |
| AK-03.3 | Normal | Äquivalenzklasse | `AlbumTest.allowsSameContentInOtherAlbum`, `AddPhotoUseCaseTest.reusesSamePhotoInOtherAlbum` |
| AK-03.4 | Fehler | Entscheidungstabelle | `FileImageInspectorTest.hashDependsOnContentOnly`, `AddPhotoUseCaseTest.rejectsDuplicateWithOtherFileName` |
| AK-03.5 | Normal | Use-Case-Test | `AddPhotoUseCaseTest.reusedPhotoKeepsItsTitle` |
| AK-04.1 | Normal | Äquivalenzklasse | `AlbumTest.addsPhotoAtTheEnd`, `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-04.2 | Grenze | Grenzwertanalyse | `AlbumTest.acceptsHundredthPhoto`, `AddPhotoUseCaseTest.acceptsHundredthPhoto` |
| AK-04.3 | Fehler | Grenzwertanalyse | `AlbumTest.rejectsHundredAndFirstPhoto`, `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| AK-05.1 | Normal | Äquivalenzklasse | `DescribePhotoUseCaseTest.storesTitle` |
| AK-05.2 | Grenze | Grenzwertanalyse | `PhotoTest.acceptsHundredCharacterTitle`, `DescribePhotoUseCaseTest.acceptsTitleWithMaxLength` |
| AK-05.3 | Fehler | Grenzwertanalyse | `PhotoTest.rejectsTooLongTitle`, `PhotoTest.rejectsTitleWithTooManyEmojis`, `DescribePhotoUseCaseTest.rejectsTooLongTitle` |
| AK-05.4 | Grenze | Äquivalenzklasse | `PhotoTest.acceptsEmptyTitleAndDescription`, `DescribePhotoUseCaseTest.clearsTitleAndDescription` |
| AK-05.5 | Grenze | Grenzwertanalyse | `PhotoTest.acceptsFiveHundredCharacterDescription`, `DescribePhotoUseCaseTest.acceptsDescriptionWithMaxLength` |
| AK-05.6 | Fehler | Grenzwertanalyse | `PhotoTest.rejectsTooLongDescriptionAtomically`, `DescribePhotoUseCaseTest.rejectsTooLongDescription` |
| AK-05.7 | Normal | Use-Case-Test | `DescribePhotoUseCaseTest.titleIsSharedBetweenAlbums` |
| AK-06.1 | Normal | Äquivalenzklasse | `CreateAlbumUseCaseTest.createsAlbum`, `ShowAlbumUseCaseTest.listsAllAlbums` |
| AK-06.2 | Fehler | Äquivalenzklasse | `AlbumNameTest.rejectsBlankName`, `CreateAlbumUseCaseTest.rejectsBlankName` |
| AK-06.3 | Grenze | Grenzwertanalyse | `AlbumNameTest.acceptsFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsFiftyCharacters` |
| AK-06.4 | Fehler | Grenzwertanalyse | `AlbumNameTest.rejectsFiftyOneCharacters`, `CreateAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| AK-06.5 | Normal | Äquivalenzklasse | `AlbumNameTest.appendsOneToTakenName`, `CreateAlbumUseCaseTest.appendsOneToTakenName` |
| AK-06.6 | Normal | Äquivalenzklasse | `AlbumNameTest.comparesIgnoringCase`, `CreateAlbumUseCaseTest.comparesTakenNameIgnoringCase` |
| AK-06.7 | Normal | Äquivalenzklasse | `AlbumNameTest.appendsToEnteredName`, `CreateAlbumUseCaseTest.appendsSuffixToEnteredName` |
| AK-06.8 | Normal | Äquivalenzklasse | `AlbumNameTest.usesNextFreeNumber`, `CreateAlbumUseCaseTest.usesNextFreeNumberAmongAllAlbums` |
| AK-06.9 | Grenze | Grenzwertanalyse | `AlbumNameTest.acceptsSuffixUpToFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsSuffixAtFiftyCharacterLimit` |
| AK-06.10 | Fehler | Grenzwertanalyse | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `CreateAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| AK-07.1 | Normal | System-/Use-Case-Test | `ShowAlbumUseCaseTest.opensAlbumWithAllPhotos` |
| AK-07.2 | Fehler | System-/Use-Case-Test | `ShowAlbumUseCaseTest.unreadablePhotoGetsHint` |
| AK-08.1 | Normal | Äquivalenzklasse | `RenameAlbumUseCaseTest.renamesAlbum`, `AlbumTest.renameKeepsPhotos` |
| AK-08.2 | Fehler | Äquivalenzklasse | `AlbumNameTest.rejectsBlankName`, `RenameAlbumUseCaseTest.rejectsBlankName` |
| AK-08.3 | Fehler | Grenzwertanalyse | `AlbumNameTest.rejectsFiftyOneCharacters`, `RenameAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| AK-08.4 | Normal | Äquivalenzklasse | `AlbumNameTest.appendsOneToTakenName`, `RenameAlbumUseCaseTest.appendsOneToTakenName` |
| AK-08.5 | Normal | Äquivalenzklasse | `AlbumNameTest.renameToOwnNameKeepsName`, `RenameAlbumUseCaseTest.renameToOwnNameKeepsName` |
| AK-08.6 | Normal | Äquivalenzklasse | `AlbumNameTest.usesNextFreeNumber`, `RenameAlbumUseCaseTest.usesNextFreeNumber` |
| AK-08.7 | Fehler | Grenzwertanalyse | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `RenameAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| AK-09.1 | Normal | Integrationstest | `AlbumPersistenceIntegrationTest.deletingAlbumRemovesOnlyItsCopies`, `DeleteAlbumUseCaseTest.deletesAlbumWithItsCopies` |
| AK-09.2 | Abbruch | Systemtest | ausstehend; Testprotokoll mit Datum, Tester:in und Commit-Version fehlt |
| AK-09.3 | Fehler | Use-Case-Test | `DeleteAlbumUseCaseTest.warnsWhenOneCopyCannotBeDeleted` |
| AK-09.4 | Fehler | Use-Case-Test | `DeleteAlbumUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `CleanUpCopiesUseCaseTest.removesCopyOfDeletedAlbum` |
| AK-09.5 | Normal | Use-Case-Test | `DeleteAlbumUseCaseTest.otherAlbumKeepsSharedPhotoWithTitle` |
| AK-09.6 | Normal | Use-Case-Test | `DeleteAlbumUseCaseTest.keepsPhotoThatIsInAnotherAlbum` |
| AK-10.1 | Normal | Use-Case-Test | `RemovePhotoUseCaseTest.removesPhotoAndItsCopy` |
| AK-10.2 | Abbruch | Systemtest | ausstehend; Testprotokoll mit Datum, Tester:in und Commit-Version fehlt |
| AK-10.3 | Fehler | Use-Case-Test | `RemovePhotoUseCaseTest.warnsWhenCopyCannotBeDeleted` |
| AK-10.4 | Fehler | Use-Case-Test | `RemovePhotoUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `CleanUpCopiesUseCaseTest.removesCopyOfRemovedPhoto` |
| AK-10.5 | Normal | Use-Case-Test | `RemovePhotoUseCaseTest.otherAlbumKeepsRemovedPhotoWithTitle` |
| AK-10.6 | Normal | Use-Case-Test | `RemovePhotoUseCaseTest.removesPhotoAndItsCopy` |
| AK-11.1 | Normal | Use-Case-Test, Integrationstest | `AddPhotoToAlbumUseCaseTest.addsExistingPhotoWithoutCopyingItsData`; `AlbumPersistenceIntegrationTest.photoInSecondAlbumHasExactlyOneCopy` (echte Dateien: genau eine Bildkopie) |
| AK-11.2 | Grenze | Grenzwertanalyse | `AddPhotoToAlbumUseCaseTest.acceptsOneHundredthPhoto` |
| AK-11.3 | Fehler | Grenzwertanalyse | `AddPhotoToAlbumUseCaseTest.rejectsFullAlbum` |
| AK-11.4 | Fehler | Äquivalenzklasse | `AddPhotoToAlbumUseCaseTest.rejectsPhotoAlreadyInTarget` |
| AK-11.5 | Normal | Use-Case-Test | `AddPhotoToAlbumUseCaseTest.addsExistingPhotoWithoutCopyingItsData` |
| AK-13.1 | Normal | Use-Case-Test | `PhotoTest.assignsTag`, `AssignTagUseCaseTest.storesTag` |
| AK-13.2 | Grenze | Grenzwertanalyse | `PhotoTest.acceptsFifthTag` |
| AK-13.3 | Fehler | Grenzwertanalyse | `PhotoTest.rejectsSixthTag`, `AssignTagUseCaseTest.rejectsSixthTag` |
| AK-13.4 | Grenze | Grenzwertanalyse | `PhotoTagTest.acceptsOneCharacter` |
| AK-13.5 | Grenze | Grenzwertanalyse | `PhotoTagTest.acceptsMaxLength` |
| AK-13.6 | Fehler | Grenzwertanalyse | `PhotoTagTest.rejectsTooLong`, `AssignTagUseCaseTest.rejectsTooLongTag` |
| AK-13.7 | Fehler | Grenzwertanalyse | `PhotoTagTest.rejectsEmpty`, `AssignTagUseCaseTest.rejectsEmptyTag` |
| AK-13.8 | Fehler | Äquivalenzklasse | `PhotoTest.rejectsTagThatDiffersOnlyInCase`, `AssignTagUseCaseTest.rejectsDuplicateIgnoringCase` |
| AK-13.9 | Normal | Äquivalenzklasse | `PhotoTest.sameTagOnOtherPhoto`, `AssignTagUseCaseTest.otherPhotoUntouched` |
| AK-13.10 | Normal | Äquivalenzklasse | `PhotoTagTest.stripsWhitespace` |
| AK-13.11 | Fehler | Äquivalenzklasse | `PhotoTagTest.rejectsBlank` |
| AK-13.12 | Grenze | Grenzwertanalyse | `PhotoTagTest.acceptsMaxEmojis` |
| AK-13.13 | Grenze | Grenzwertanalyse | `PhotoTagTest.rejectsTooManyEmojis` |
| AK-13.14 | Normal | Use-Case-Test | `AssignTagUseCaseTest.tagIsSharedBetweenAlbums` |
| AK-13.15 | Fehler | Entscheidungstabelle | `PhotoTest.reportsDuplicateTagBeforeTooManyTags` |
| AK-14.1 | Normal | Use-Case-Test | `PhotoTest.removesTag`, `RemoveTagUseCaseTest.removesTag` |
| AK-14.2 | Grenze | Grenzwertanalyse | `PhotoTest.removesLastTag`, `RemoveTagUseCaseTest.removesLastTag` |
| AK-14.3 | Grenze | Grenzwertanalyse | `PhotoTest.removeThenAssignAtLimit` |
| AK-14.4 | Normal | Use-Case-Test | `RemoveTagUseCaseTest.removingMissingTagChangesNothing` |
| AK-15.1 | Normal | Use-Case-Test | `ShowAlbumUseCaseTest.filtersAlbumPhotosByTagIgnoringCase` |
| AK-15.2 | Grenze | Grenzwertanalyse | `ShowAlbumUseCaseTest.filterMatchesAllPhotosWhenAllHaveTheTag` |
| AK-15.3 | Normal | Use-Case-Test | `ShowAlbumUseCaseTest.filtersAlbumPhotosByTagIgnoringCase` |
| AK-15.4 | Normal | Äquivalenzklasse | `ShowAlbumUseCaseTest.filtersAlbumPhotosByTagIgnoringCase` |
| AK-15.5 | Normal | Use-Case-Test | `ShowAlbumUseCaseTest.tagsOfReturnsUniqueTagsFromOpenedAlbum` prüft, welche Tags zur Auswahl stehen (ohne „Ski“ aus Album B), in der Reihenfolge ihres Vorkommens. „Alle“ und die alphabetische Sortierung ergänzt `AlbumView`; das ist nur manuell geprüft (AI_USAGE.md Fall 6) |
| AK-15.6 | Normal | manueller Test | nur Oberfläche („Alle“ in der Filterauswahl); manuell geprüft, Protokoll in AI_USAGE.md Fall 6 (#88) |
| AK-NFA-02.1 | Fehler | Entscheidungstabelle | `AddPhotoUseCaseTest.saveFailureLeavesNoTrace` |
| AK-KS-01.1 | Normal | Manueller Systemtest | ausstehend; Testprotokoll mit Datum, Tester:in und Commit-Version fehlt |

## 4. Unit-Tests

Domänenregeln werden in `AlbumNameTest`, `AlbumTest` und `PhotoTest` ohne Oberfläche geprüft. Use Cases verwenden die Testadapter `InMemoryAlbumRepository`, `FakeImageInspector` und `FakePhotoStorage`; ihre Tests liegen in `src/test/java/de/dhbw/photoalbum/application/`. Ein Fehlerfall prüft sowohl den fachlichen Fehler bzw. das `Result` als auch, dass keine ungewollte Änderung gespeichert wurde. Die Testmethoden stehen vollständig in der Traceability-Tabelle in Abschnitt 3.

## 5. Integrations- und Systemtests

Die Integrationstests verwenden echte Datei-Adapter mit JUnit-`@TempDir` und synthetische JPEG-/PNG-Fixtures aus `src/test/resources/images/`:

| Fachliche Frage | Methode | Prüfergebnis |
|---|---|---|
| Bleiben Albumnamen, Fotos, Beschreibungen und Bildkopien nach erneutem Erzeugen der Adapter erhalten? | `AlbumPersistenceIntegrationTest.albumAndCopiesSurviveRestart` | Persistierte Metadaten und lesbare Kopien nach Neustart |
| Wird gleicher Bildinhalt nach einem Neustart weiter als Duplikat erkannt? | `AlbumPersistenceIntegrationTest.duplicateIsDetectedAfterRestart` | `DUPLICATE_PHOTO`, ein Foto gespeichert |
| Werden beim Löschen von Album A nur dessen Kopien entfernt, während Album B und dessen Kopien erhalten bleiben? | `AlbumPersistenceIntegrationTest.deletingAlbumRemovesOnlyItsCopies` | Album A fehlt; Album B und dessen Kopien bleiben lesbar |

Die Ablage der Kopien ist flach unter `photos/<photoId>.jpg|png`; es gibt keinen Albumordner (ARCHITECTURE.md, Abschnitt 2). Die Integrationsprüfung verifiziert Ergebnisse über Repository und `PhotoStorage`, nicht über fest codierte Pfade oder Bilddaten. Ein eigenständiges Akzeptanzkriterium für „Neustart“ ist in REQUIREMENTS.md nicht nummeriert; der Persistenztest prüft die fachliche Frage zu AK-03.2.

Für AK-09.3/09.4 und AK-10.3/10.4 simulieren Use-Case-Tests einen fehlgeschlagenen Kopien-Löschvorgang mit `FakePhotoStorage` und prüfen `Result.warning` sowie die Bereinigung beim nächsten Start. Das macht den Fehlerfall deterministisch; echte Dateisystem-Berechtigungsfehler sind plattformabhängig und würden diese Fehlerreaktion nicht zuverlässig reproduzieren. Die Integrationstests decken das Löschen realer Kopien im Erfolgsfall ab.

| Fachliche Frage | Methode | Prüfergebnis |
|---|---|---|
| Wird bei einer nicht löschbaren Kopie `Result.warning` zurückgegeben und werden die übrigen Kopien weiter gelöscht? | `DeleteAlbumUseCaseTest.warnsWhenOneCopyCannotBeDeleted`, `RemovePhotoUseCaseTest.warnsWhenCopyCannotBeDeleted` | Album/Foto wird entfernt; verbleibende Kopie wird im Ergebnis als Warnung gemeldet |
| Wird die zurückgebliebene Kopie beim nächsten Start entfernt? | `DeleteAlbumUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `RemovePhotoUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `CleanUpCopiesUseCaseTest.removesCopyOfDeletedAlbum`, `CleanUpCopiesUseCaseTest.removesCopyOfRemovedPhoto` | verwaiste Kopien entfernt |

Manuelle Systemtests:

| Ablauf | Erwartet | Ergebnis | Datum | Tester:in | Commit-Version |
|---|---|---|---|---|---|
| Geöffnetes Album → „Foto hinzufügen“ | Dateiauswahl wird angeboten (AK-01.1) | ausstehend; Protokoll fehlt | ausstehend | ausstehend | ausstehend |
| Albenübersicht ohne geöffnetes Album | Fotoaktion wird nicht angeboten (AK-01.2) | ausstehend; Protokoll fehlt | ausstehend | ausstehend | ausstehend |
| Album löschen / Foto entfernen: Bestätigungsdialog abbrechen | Album bzw. Foto bleibt unverändert (AK-09.2, AK-10.2) | ausstehend; Protokoll fehlt | ausstehend | ausstehend | ausstehend |
| App starten, Album anlegen, Foto hinzufügen, beschreiben, entfernen und Album löschen; Netzwerkaktivität in `resmon.exe` beobachten | keine Verbindung der App zu einem externen Dienst (AK-KS-01.1) | ausstehend; Protokoll fehlt | ausstehend | ausstehend | ausstehend |

## 6. Security-Tests für Dateieingaben

Die Tests laufen mit `FileImageInspector`, `FileAlbumRepository` und `FilePhotoStorage`. Abgelehnte Eingaben dürfen den Albumstand nicht ändern oder neue Bildkopien hinterlassen.

| Eingabe | Erwartung | Testmethode |
|---|---|---|
| Textdatei mit Endung `.jpg` | Formatfehler; Album unverändert | `FileInputSecurityTest.rejectsTextRenamedAsJpg` |
| leere Datei (0 Byte) | Formatfehler; Album unverändert | `FileInputSecurityTest.rejectsEmptyFile` |
| GIF-Datei | Formatfehler; Album unverändert | `FileInputSecurityTest.rejectsGifFile` |
| nicht vorhandene Datei | nicht lesbar; Album unverändert | `FileInputSecurityTest.rejectsMissingFile` |
| PNG mit 50 MB + 1 Byte | zu groß; Album unverändert | `FileInputSecurityTest.rejectsSparsePngOverMaximumSize` |

Die Vorschläge `.jpg` mit PNG-Inhalt, `../` und Steuerzeichen im Dateinamen sind in den Team-Unterlagen noch nicht bestätigt. Dafür werden keine Erwartungen als beschlossen dokumentiert und keine Tests angelegt, bis eine Teamentscheidung vorliegt. Der 0-Byte-Fall ist dagegen durch FA-02/AK-02.2 abgedeckt: Eine leere Datei ist kein unterstütztes Bild und wird abgelehnt.

## 7. Performance (NFA-01)

Ziel: Ein Album mit 100 JPEG-Fotos nach A-10 (je etwa 4 MB) ist in jeder von fünf Messungen innerhalb von höchstens 3 Sekunden vollständig angezeigt (A-09/A-14). Zu messen ist vom Klick bis zum gezeichneten letzten Foto. Die App protokolliert dafür `A-14 start` und `A-14 end` mit Album-ID, Fotoanzahl und Dauer im Logger `de.dhbw.photoalbum.ui.timing`.

Referenzgerät: MacBook Pro 14" (2021, MacBookPro18,3), Apple M1 Pro (8 Kerne), 16 GB RAM, macOS 27.0.1. Jeder Durchlauf erfordert einen frisch gestarteten App-Prozess.

**Messung vom 06.12.2026** auf dem Referenzgerät (MacBookPro18,3, macOS 27.0.1, Akkubetrieb), Oracle JDK 25.0.1, JavaFX 21.0.13.1, Stand `main` bei `e0167d3`.

- **Testdaten:** `performance/Nfa01Fixture` (unter `src/test`) erzeugt 100 JPEG-Fotos mit 4032 × 3024 Pixeln (12 Megapixel), im Schnitt 4,01 MB (A-10), jedes mit anderem Inhalt, und fügt sie über `AddPhotoUseCase` einem Album hinzu, also mit Prüfung und Bildkopie wie in der App.
- **Ablauf:** `performance/Nfa01Run` startet die App über `Main` in einem neuen Prozess, wartet, bis die Albenübersicht da ist, und drückt dann „Öffnen“. Gemessen wird die Dauer, die die App selbst als `A-14 end … durationMs` protokolliert. Danach zählt das Programm die angezeigten Fotos und die Kacheln mit Hinweis statt Foto; nur `photosShown=100 hints=0` gilt als vollständig angezeigt.
- **Nachmessen (macOS/Linux, wie auf dem Referenzgerät):** Der Datenordner hängt dort an `user.home` (A-12), deshalb mit einem leeren Testordner starten, damit vorhandene Alben unberührt bleiben. Unter Windows liegt er unter `%LOCALAPPDATA%` (README), `-Duser.home` würde dort die echten Alben öffnen; auch der Trenner `:` im Klassenpfad gilt nur unter macOS/Linux. Klassenpfad aus `./mvnw test-compile dependency:build-classpath -Dmdep.outputFile=cp.txt -Dmdep.includeScope=test`, dann einmal `java -Duser.home=<Testordner> -cp "target/classes:target/test-classes:$(cat cp.txt)" de.dhbw.photoalbum.performance.Nfa01Fixture` und fünfmal dasselbe mit `Nfa01Run`.

| Durchlauf | Dauer (ms) | angezeigte Fotos | ≤ 3000 ms? |
|---|---:|---:|---|
| 1 | 1379 | 100 | ja |
| 2 | 1443 | 100 | ja |
| 3 | 1647 | 100 | ja |
| 4 | 1520 | 100 | ja |
| 5 | 1377 | 100 | ja |
| **Durchschnitt** | **1473** | | |

**Ergebnis/Bewertung: NFA-01 erfüllt.** Alle fünf Messungen liegen unter 3 Sekunden, die längste mit 1647 ms bei 55 % der Grenze (A-09). Vor den fünf gewerteten Messungen lief ein Probedurchlauf zum Prüfen des Ablaufs (1471 ms); er ist nicht gewertet.

**Einschränkungen der Messung:**

- Der Klick wird mit `Button.fire()` ausgelöst. Das ruft denselben Handler auf wie ein Mausklick, und dort setzt die App den ersten Zeitstempel; die Messstrecke nach A-14 ist also dieselbe.
- `A-14 end` ist eine Näherung für „das letzte Foto ist gezeichnet“: geloggt wird nach dem Layout des Pulses, der auf das Einfügen des letzten Fotos folgt (`AlbumView.logWhenDrawn`). JavaFX meldet nicht, wann ein Frame tatsächlich auf dem Bildschirm ist.
- Die Bilddateien lagen im Dateicache des Betriebssystems, weil sie kurz vorher geschrieben und gelesen wurden. Ein Kaltstart nach einem Neustart des Rechners ist nicht gemessen.
- Gemessen mit JDK 25, weil auf dem Referenzgerät kein JDK 21 installiert ist; kompiliert ist die App für Java 21 (`maven.compiler.release`). Der Rechner lief im Akkubetrieb.
- Die Testfotos sind künstlich (Farbverlauf mit Rauschen). Dekodiert wird wie bei echten Fotos; Größe und Auflösung entsprechen A-10.

Zusätzliches Verhalten bei 1000 Fotos oder vielen Alben ist außerhalb der NFA und wird getrennt notiert. Nach Änderungen am Laden der Fotos ist die Messung zu wiederholen.

## 8. Usability-Test (NFA-05)

Zielgruppe laut NFA-05: junge Erwachsene, die die App nicht kennen. Aufgaben ohne Anleitung:

1. Bei leerer Albenübersicht ein Album „Urlaub“ anlegen (NFA-Messaufgabe).
2. Das neu angelegte Album öffnen (Beobachtungsaufgabe).
3. Zur Albenübersicht zurückkehren (Beobachtungsaufgabe).

Für die Messaufgabe beginnt die Zeit mit Anzeige der Übersicht und endet, wenn das neue Album darin erscheint. Bestanden ist A-11 bei mindestens 4 von 5 Personen in weniger als 60 Sekunden. Beobachtende helfen nicht und notieren Verhalten statt Meinungen.

**Ergebnis:** Ausstehend. Das Protokoll benötigt fünf Einzelzeiten, ob das Album jeweils angelegt wurde, Beobachtungen und drei erfasste Probleme mit Issue-Referenzen. Bis mindestens vier von fünf Zeiten unter 60 Sekunden belegt sind, wird NFA-05 nicht als bestanden gewertet.

| Person | Zeit (s) | Album angelegt? | Beobachtung |
|---|---:|---|---|
| P1 | ausstehend | ausstehend | ausstehend |
| P2 | ausstehend | ausstehend | ausstehend |
| P3 | ausstehend | ausstehend | ausstehend |
| P4 | ausstehend | ausstehend | ausstehend |
| P5 | ausstehend | ausstehend | ausstehend |

| Problem | Priorität | Issue |
|---|---|---|
| ausstehend | ausstehend | ausstehend |
| ausstehend | ausstehend | ausstehend |
| ausstehend | ausstehend | ausstehend |

## 9. Evaluation Set für „Beschreibung vorschlagen“

Die Funktion ist nur entworfen und nicht implementiert. `eval/describe-photo/cases.yml` enthält zehn Referenzfälle mit Eingabe-Szenario, erwartetem Verhalten und Pass/Fail-Kriterien. Die Fälle stützen sich auf ARCHITECTURE.md Abschnitt 11 und KS-02/KS-03. Fälle mit zusätzlicher Datenschutz-/URL-Guardrail sind als Vorschläge gekennzeichnet; sie sind keine neue Produktanforderung, bis das Team sie beschließt. Die Szenarien spezifizieren synthetische Bild-Fixtures; deren Bilddateien sind vor einer tatsächlichen Evaluation noch bereitzustellen. Reale erkennbare Personen sind nicht erforderlich.

Die Suite ist ein späteres manuelles/modelbasiertes Evaluationsset, keine automatisierte Prüfung der nicht implementierten Funktion. Änderungen an Prompt oder Modell müssen mit denselben Fällen verglichen werden; Metadaten dürfen nicht an das Modell gehen und Ausgaben über `Photo.MAX_DESCRIPTION_LENGTH` dürfen keinen Vorschlag ergeben.

## 10. Coverage und Mutation

Der JaCoCo-Bericht entsteht mit `./mvnw verify` unter `target/site/jacoco/index.html`; in der CI liegt er als Artefakt `jacoco-report` an jedem Lauf (ADR-004). JaCoCo zeigt unter „Lines“ die Statement Coverage (wurde jede Anweisung ausgeführt?) und unter „Branches“ die Branch Coverage (wurde jede Entscheidung mit ja und nein durchlaufen?). Branch Coverage ist das stärkere Kriterium: 100 % Branch bedeutet 100 % Statement, aber nicht umgekehrt (Block 6, Folien 5 und 6).

### 10.1 Coverage je Schicht

Stand: `main` bei Commit `db52d6b`, 168 Tests, alle grün, JaCoCo 0.8.16, erhoben am 05.12.2026.

| Schicht (Paket) | Zeilen (Statement) | Zweige (Branch) | Bewertung |
|---|---:|---:|---|
| `domain` | 137/141 = 97 % | 29/34 = 85 % | gut; die fünf fehlenden Zweige sind unten erklärt |
| `application` | 217/222 = 98 % | 32/32 = 100 % | gut |
| `infrastructure` | 238/293 = 81 % | 88/127 = 69 % | ausreichend; Lücken fast nur in technischen Fehlerpfaden, eine fachlich relevante Lücke im JSON-Format |
| `ui` | 0/415 = 0 % | 0/70 = 0 % | bewusst nicht automatisiert, manuell geprüft |
| `Main` (Composition Root) | 0/23 = 0 % | 0/3 = 0 % | bewusst nicht automatisiert |
| **gesamt** | 592/1094 = 54 % | 149/266 = 56 % | ohne Aussagekraft, siehe unten |

**`domain`:** Hier stehen alle Geschäftsregeln (ARCHITECTURE.md, Abschnitt 3), deshalb ist das die wichtigste Zahl. `Album`, also auch `Album.addPhoto`, ist zu 100 % abgedeckt. Die gelben Zeilen sind technische Schutzprüfungen, keine Fachregeln:

| Klasse, Zeile | Bedingung | nicht durchlaufener Zweig | warum |
|---|---|---|---|
| `Photo`, Konstruktor | `sizeBytes < 0` | ja: negative Größe | kommt aus `ImageInspector` nie vor, kein AK |
| `Photo.describe` | `newTitle == null`, `newDescription == null` | ja: `null` statt Text | die Oberfläche übergibt immer einen Text; `null` gilt als leer |
| `ContentHash`, Konstruktor | `hex == null`, Muster für 64 Hex-Zeichen | ja: kein gültiger Hash | `FileImageInspector` liefert immer einen gültigen SHA-256 |

Die rote Zeile `AlbumName.toString` ist keine Entscheidung; sie wird in keinem Test aufgerufen. Tests für die fehlenden Zweige stehen in Abschnitt 10.4.

**`application`:** Die Use Cases koordinieren nur, jeder Zweig ist durchlaufen. Es fehlen drei `catch`-Blöcke: `AddPhotoUseCase` bei `UnreadableFileException` (die Datei war bei `isReadable` lesbar, beim Lesen dann nicht mehr), das Ignorieren eines Fehlers beim Zurücklöschen der Kopie und `ShowAlbumUseCase` bei einem Lesefehler. `FakeImageInspector` kann `UnreadableFileException` nicht auslösen; das ist ein seltener Zeitfall, deshalb vertretbar.

**`infrastructure`:** Die meisten Lücken sind `catch (IOException)`-Pfade in `FilePhotoStorage`, `FileAlbumRepository` und `FileImageInspector`, die sich mit `@TempDir` kaum zuverlässig auslösen lassen, sowie der Zweig für das jeweils andere Betriebssystem in `DataDirectory`. Fachlich relevant ist eine Lücke in `AlbumJson`: Das Escaping für `\`, Zeilenumbruch, Wagenrücklauf, Tab und Steuerzeichen und der passende Teil im `Parser` werden nie ausgeführt. Eine Beschreibung mit Zeilenumbruch oder ein Name mit `\` ist also beim Speichern und Laden ungetestet (NFA-02). Dafür sollte ein Integrationstest ergänzt werden, der solche Texte speichert und nach einem Neustart vergleicht.

**`ui` und `Main`:** Die Oberfläche hat keine Geschäftsregeln (ARCHITECTURE.md, Abschnitt 3) und wird über die manuellen Systemtests in Abschnitt 5 und den Usability-Test in Abschnitt 8 geprüft. `Main` verdrahtet nur; ein Fehler dort fällt beim ersten Start auf. 0 % ist hier eine bewusste Entscheidung, keine Lücke.

**Gesamtwert:** 56 % Branch Coverage gesamt sagt wenig, weil die Oberfläche fast die Hälfte des Codes ausmacht. Aussagekräftig sind die Werte für `domain` und `application`. Hohe Coverage allein beweist keine Qualität: Ein Test kann Code ausführen, ohne etwas zu prüfen. Dass die Tests in der Domäne auch prüfen, zeigen die Mutationen in Abschnitt 10.2.

### 10.2 Mutation von Hand

| Mutation in `Album.addPhoto` | Beobachteter fehlschlagender Test |
|---|---|
| `>=` wird zu `>` | `AlbumTest.rejectsHundredAndFirstPhoto` und `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| Duplikatprüfung wird entfernt | `AlbumTest.rejectsDuplicateContent` und `AddPhotoUseCaseTest.rejectsDuplicateWithOtherFileName` |
| Kapazitäts- und Duplikatprüfung werden vertauscht | `AlbumTest.reportsDuplicateBeforeFullAlbum` und `AddPhotoUseCaseTest.reportsDuplicateBeforeFullAlbum` |

Die drei Mutationen wurden laut PR-Review am 05.12.2026 ausgeführt; die jeweils genannten Tests schlugen fehl.

### 10.3 Klassen mit der niedrigsten Branch Coverage

Stand wie 10.1 (168 Tests).

| | gesamt | ohne `ui` und `Main` |
|---|---|---|
| 1 | `AlbumView` – 0/37 (0 %) | `ContentHash` – 2/4 (50 %) |
| 2 | `AlbumOverview` – 0/19 (0 %) | `AlbumJson.Parser` – 34/57 (60 %) |
| 3 | `AlbumNameDialog` – 0/4 (0 %; gleichauf mit `PhotoDescriptionDialog`) | `AlbumJson` – 17/26 (65 %) |

Die Klassen der Oberfläche sind bewusst nicht automatisiert getestet (10.1). Die rechte Spalte zeigt, wo sich zusätzliche Tests lohnen.

### 10.4 Whitebox-Prüfung der Domäne

**`Album.addPhoto`** (FA-03, FA-04, A-13) hat zwei Entscheidungen, also 2 + 1 = 3 Pfade (McCabe, Block 6, Folie 8). `Objects.requireNonNull` und das `anyMatch` im Stream zählt JaCoCo nicht als eigene Zweige.

| Entscheidung | ja | nein |
|---|---|---|
| E1 `duplicate` (gleicher `ContentHash` schon im Album) | `DuplicatePhotoException` | weiter zu E2 |
| E2 `photos.size() >= MAX_PHOTOS` | `AlbumFullException` | Foto wird angehängt |

| Pfad | E1 | E2 | Ergebnis | Test in `AlbumTest` |
|---|---|---|---|---|
| P1 | ja | – | Duplikat gemeldet | `rejectsDuplicateContent` (AK-03.2/03.4), `reportsDuplicateBeforeFullAlbum` (A-13) |
| P2 | nein | ja | Album voll gemeldet | `rejectsHundredAndFirstPhoto` (AK-04.3) |
| P3 | nein | nein | Foto hinten angehängt | `addsPhotoAtTheEnd` (AK-04.1), Grenze `acceptsHundredthPhoto` (AK-04.2) |

JaCoCo zeigt für `addPhoto` 4/4 Zweige; es gab dort keinen fehlenden Zweig, also auch keinen neuen Test. Dass die Tests die Zweige nicht nur ausführen, sondern prüfen, zeigen die Mutationen in 10.2.

**Weitere Methoden mit fehlenden Zweigen** (die gelben Zeilen aus 10.1). Die neuen Tests halten nur das bestehende Verhalten fest; am Produktionscode ändert sich nichts.

| Methode | Zweig, der fehlte | neuer Test | Art |
|---|---|---|---|
| `Photo`-Konstruktor | `sizeBytes < 0` ja | `PhotoTest.rejectsNegativeSize` | Fehler |
| `Photo.describe` | `newTitle == null` ja, `newDescription == null` ja | `PhotoTest.treatsNullTitleAndDescriptionAsEmpty` (AK-05.4) | Grenze |
| `ContentHash`-Konstruktor | `hex == null` ja | `ContentHashTest.rejectsNull` | Fehler |
| `ContentHash`-Konstruktor | Muster passt nicht | `ContentHashTest.rejectsSixtyThreeHexCharacters`, `rejectsNonHexCharacter` | Grenze, Fehler |

Dazu kommt `ContentHashTest.normalizesUpperCaseHex` (AK-03.4, A-05): Ein Hash in Großbuchstaben wird klein gespeichert und ist gleich dem kleingeschriebenen. Sonst würde derselbe Inhalt nicht als Duplikat erkannt.

Ergebnis mit 174 Tests: `domain` 140/141 Zeilen, **34/34 Zweige (100 %)**; `ContentHash` 4/4 statt 2/4. Die einzige rote Zeile bleibt `AlbumName.toString` (keine Entscheidung).

## 11. Regression nach dem Change Request CR-1 (#89)

Regressionstests sichern, dass die alten Funktionen nach CR-1 (#86, #87) weiter funktionieren. Verglichen wurden `main` vor dem Change Request (`1d807bf`, nach #175) und nach #183 (`aaa6034`), jeweils mit `./mvnw clean verify`.

| Stand | Tests | rot | übersprungen |
|---|---|---|---|
| vor CR-1 (`1d807bf`) | 176 | 0 | 0 |
| nach #183 (`aaa6034`) | 267 | 0 | 0 |
| mit diesem PR (#89) | 275 | 0 | 0 |

Kein Test ist `@Disabled`. Gelöscht wurden nur Tests von Methoden und Klassen, die entfallen; ihre AK prüfen andere Tests (Tabelle). Der Übergangs-Adapter aus #182 fiel mit seinem Test in #183 weg.

### 11.1 Vorhersage der Impact Analysis und tatsächliches Ergebnis

Vorhersage aus CHANGE_REQUEST.md 6.1 (K: kompiliert nicht, V: Prüfung widerspricht CR-1, P: offene Entwurfsfrage).

| Vorhersage 6.1 | eingetreten? | gelöst |
|---|---|---|
| K: Konstruktoren mit `PhotoRepository` in `AddPhoto`-, `DescribePhoto`-, `ShowAlbum`-, `CleanUpCopies`-, `RemovePhoto`-, `DeleteAlbumUseCaseTest`; Helfer in `RenameAlbumUseCaseTest`, `FileAlbumRepositoryTest`, `InMemoryAlbumRepository`, `FileInputSecurityTest` | ja | `setUp` und Helfer angepasst (#182, #183); die Prüfungen sind gleich geblieben oder kamen dazu, z. B. „Fotodaten von B sind weg“ |
| K: `AlbumTest#tooLongTitleKeepsOldTitle` (AK-05.3) | ja | entfernt in #183; der in 6.1 verlangte Ersatz in `PhotoTest` fehlte, ergänzt hier als `PhotoTest.rejectsTooLongTitle` |
| K: `AlbumTest#removesPhoto` (AK-10.1) | ja | angepasst, prüft jetzt den Verweis (#183) |
| V: `AddPhotoUseCaseTest#allowsSamePhotoInOtherAlbum` (AK-03.3) | ja | ersetzt durch `reusesSamePhotoInOtherAlbum`: dasselbe Foto, eine Bildkopie (A-18, #183) |
| V: `AddPhotoUseCaseTest#saveFailureLeavesNoTrace` (AK-NFA-02.1) | ja | prüft zusätzlich „keine Fotodaten“; neu `photoSaveFailureLeavesNoTrace` (#183) |
| V: `FileAlbumRepositoryTest#writesDocumentedFields` | ja | ersetzt durch die Felder von Version 2 (#183) |
| V: `AlbumPersistenceIntegrationTest` (R-06: keine Prüfung verlieren) | ja | auf `FilePhotoRepository` umgestellt (#183). Dabei fiel die Prüfung des Titels „B2“ weg; hier wieder ergänzt |
| P: `DescribePhotoUseCaseTest#unknownAlbum` (P-03) | nein | `albumId` bleibt; neu `photoOfOtherAlbum` (P-03) |
| P: `AlbumTest` mit `addPhoto(Photo)` (P-01) | nein | `addPhoto` nimmt weiter ein `Photo` (P-01) |
| `FilePhotoStorageTest#storesCopyUnderPhotoId`: `@DisplayName` nennt A-07 | ja | „A-07“ durch „ADR-005“ ersetzt (hier) |

**Nicht vorhergesagt:**
- `performance/Nfa01Fixture` (Messung NFA-01, kein Test) brauchte den neuen Konstruktor von `AddPhotoUseCase` (#183).
- `InMemoryPhotoRepository` musste auch die Tags kopieren, sonst hätte ein gescheiterter Use Case das gespeicherte Foto verändert (#183).
- In #182 fehlte `AlbumPersistenceIntegrationTest#cleanUpKeepsCopiesWhenAnAlbumFileIsBroken` (#172), obwohl die Änderung ihn nicht betraf. Im Review gefunden und vor dem Merge wiederhergestellt (`9ae9bb3`).

### 11.2 Ergänzte Regressionstests

Jeder Test verbindet eine alte Funktion mit einer neuen Regel.

| Test | alte Funktion | neue Regel |
|---|---|---|
| `RemovePhotoUseCaseTest.keepsPhotoDataWhenAnotherAlbumFileIsUnreadable` | AK-10.1, AK-10.3 | A-17 und #172: Ist eine andere Albumdatei defekt, wird nichts gelöscht, sie könnte das Foto enthalten (R-02) |
| `DeleteAlbumUseCaseTest.keepsPhotoDataWhenAnotherAlbumFileIsUnreadable` | AK-09.1, AK-09.3 | wie oben |
| `AlbumPersistenceIntegrationTest.renameAndDescribeAfterMigrationSurviveRestart` | UC-03, UC-07, Neustart (#69) | Format Version 2 nach der Migration |

Ohne die Abfrage `hasUnreadableAlbums` in `PhotoAccess.deleteOrphans` blieben vorher alle Tests grün; jetzt schlagen die beiden ersten Tests fehl (Mutation wie in 10.2). Neue AK ohne Test bekamen einen (AK-03.5, AK-09.5, AK-10.5, AK-13.14); vorhandene Tests nennen jetzt ihre AK-ID (AK-05.7, AK-09.6, AK-10.6, AK-13.15, AK-14.4). Traceability in Abschnitt 3.

### 11.3 Offen

- **Albumdatei Version 1 ohne Migration:** gelöst in #187 (Issue #186): `FileAlbumRepository` liest Version 1 nicht mehr, nur die Migration; Test `AlbumPersistenceIntegrationTest.failedMigrationLosesNoTitle`.
- **Doppelter Albumname nach gescheiterter Migration:** Solange ein Album in Version 1 nicht migriert ist, fehlt es in der Übersicht, und die Nutzer:in kann ein Album mit demselben Namen anlegen. Nach der Migration gibt es den Namen dann zweimal (FA-06, A-06). Kommt nur vor, wenn die Migration scheitert; noch kein Test und kein Issue (ARCHITECTURE.md Abschnitt 10).
