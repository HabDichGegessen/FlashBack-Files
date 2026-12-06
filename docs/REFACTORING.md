# Refactoring: Laden und Speichern eines Albums in den Use Cases (#85)

Block 6, Karte B6-07. Ein Refactoring verbessert die innere Struktur, ohne das Verhalten zu ändern. Wir sind nach den fünf Schritten von Folie 10 vorgegangen:
1. Verhalten mit Tests festhalten.
2. Eine kleine Änderung machen.
3. Die Tests laufen lassen.
4. Den Diff prüfen.
5. Committen.

Die Refactoring-Commits enthalten keine fachliche Änderung.

## 1. Ausgangssituation

**Stelle:** Schicht `application`, Paket `application.usecase`. Stand `main` bei e0167d3.

**Smell:** doppelter Code (*Duplicated Code*). Wer ein Album ändert oder liest, schreibt dafür in jedem Use Case dieselben Zeilen. Diese Zeilen übersetzen Speicherfehler in einen `Reason` (ADR-003).

```java
Optional<Album> found;
try {
    found = albums.findById(albumId);
} catch (StorageException e) {
    return Result.error(Reason.LOAD_FAILED);
}
if (found.isEmpty()) {
    return Result.error(Reason.ALBUM_NOT_FOUND);
}
Album album = found.get();
// … Regel der Domäne aufrufen …
try {
    albums.save(album);
} catch (StorageException e) {
    return Result.error(Reason.SAVE_FAILED);
}
```

**Nachweis:** Wo die Blöcke stehen, haben wir im Code gezählt (`git grep -A1 'try {'` auf `albums.findById` und `albums.save`).

| Block | Zeilen je Vorkommen | Vorkommen |
|---|---|---|
| Album laden: `findById`, `LOAD_FAILED`, `ALBUM_NOT_FOUND` | 10 | 6: `AddPhotoUseCase.execute`, `DeleteAlbumUseCase.execute`, `DescribePhotoUseCase.execute`, `RemovePhotoUseCase.execute`, `ShowAlbumUseCase.readPhoto`, dazu `ShowAlbumUseCase.openAlbum` in anderer Form (`Optional.map`) |
| Album speichern: `save`, `SAVE_FAILED` | 5 | 5: `AddPhotoUseCase.persist`, `CreateAlbumUseCase.save`, `DescribePhotoUseCase.execute`, `RemovePhotoUseCase.execute`, `RenameAlbumUseCase.execute` |

**Metrik vorher** (Zeilen je Datei und je Methode, mit Kommentaren):

| Use Case | Zeilen | try-Blöcke um `findById`/`save` | längste Methode |
|---|---|---|---|
| `AddPhotoUseCase` | 88 | 2 | `execute` 28 |
| `CreateAlbumUseCase` | 49 | 1 | `execute` 14 |
| `DeleteAlbumUseCase` | 61 | 1 | `execute` 31 |
| `DescribePhotoUseCase` | 54 | 2 | `execute` 27 |
| `RemovePhotoUseCase` | 68 | 2 | `execute` 36 |
| `RenameAlbumUseCase` | 56 | 1 | `execute` 29 |
| `ShowAlbumUseCase` | 82 | 2 | `readPhoto` 22 |
| **Summe** | **458** | **11** | |

`CreateAlbumUseCase` und `RenameAlbumUseCase` lesen über `findAll`, weil sie die Namen aller Alben brauchen. Bei ihnen ist nur das Speichern doppelt.

**Testabdeckung vorher:** Gemessen mit JaCoCo aus `./mvnw verify` (172 Tests). Im Paket `application.usecase` waren alle Zweige abgedeckt, nur 3 Zeilen liefen nie. Zwei davon sind der `catch (UnreadableFileException)` in `AddPhotoUseCase`, den der Umbau nicht berührt. Die dritte liegt genau in diesem Umbau: In `ShowAlbumUseCase.readPhoto` führte kein Test den Fall `LOAD_FAILED` (Zeile 67) aus. Für jeden anderen Lade- oder Speicherfehler prüfte je Use Case ein Test den `Reason`.

## 2. Problem

- **Eine Regel an elf Stellen.** Welcher Speicherfehler zu welchem `Reason` wird, gehört zu ADR-003. Diese Zuordnung steht elfmal im Code. Eine Änderung daran muss an allen Stellen gleich ankommen, sonst melden zwei Use Cases denselben Fehler verschieden. Der Ansatz ist derselbe wie bei NFA-03: eine Festlegung an genau einer Stelle.
- **Die eigentliche Aufgabe geht unter.** In `DescribePhotoUseCase.execute` gehören 15 der 27 Zeilen zum Laden und Speichern. Was der Use Case fachlich tut (`album.describePhoto`), steht in der Mitte.
- **Der Change Request vervielfacht den Block.** Zum Change Request CR-1 sieht die Impact Analysis (#84, PR #156, noch nicht gemergt) neue Use Cases vor: Tags zuweisen und entfernen sowie ein Foto in ein weiteres Album aufnehmen. Jeder davon lädt und speichert ein Album. Ohne Umbau würde jeder den Block noch einmal kopieren.

## 3. Ziel

Laden und Speichern eines Albums stehen an einer Stelle im Paket `application.usecase`. Die Use Cases rufen diese Stelle auf und enthalten danach nur noch ihre eigene Koordination. Folgendes ändert sich nicht:
- Welcher `Reason` in welchem Fall zurückkommt.
- In welcher Reihenfolge die Ports aufgerufen werden.
- Das Verhalten bei Fehlern (NFA-02, NFA-04).
- Die öffentliche Schnittstelle der Use Cases und `Main`.
