# ADR-005: Foto als eigenes Objekt, eine Bildkopie je Foto

**Status:** akzeptiert · 2026-12-04

**Kontext**
Change Request CR-1 (Release 1.1.0, CHANGE_REQUEST.md): Ein Foto muss gleichzeitig in mehreren Alben enthalten sein können; die Datei wird dabei nur einmal gespeichert; Titel und Beschreibung gehören zum Foto, nicht zum Album (CR-1.1). Das Entfernen eines Fotos aus einem Album darf das Foto in anderen Alben nicht verändern (CR-1.2). Ein Foto bekommt bis zu 5 Tags (CR-1.3). Unverändert bleiben höchstens 100 Fotos je Album, wobei ein Foto in jedem Album zählt, in dem es liegt, und die Duplikatregel je Album (AE-01, A-05). Weiter gelten A-02, A-12, NFA-02, NFA-04 und KS-01.
ADR-002 legt eine eigene Kopie der Bilddatei je Album fest: Dasselbe Foto in zwei Alben sind dort zwei Fotos mit eigener `PhotoId`, eigener Kopie und eigenem Titel. Das widerspricht CR-1.1. ADR-002 hatte die Lösung „eine gemeinsame Kopie je Foto über den SHA-256, auf die die Alben verweisen“ verworfen, weil Löschen alle anderen Alben prüfen müsste und die Regel nicht mehr nur bei `Album` läge. CR-1.1 und CR-1.2 verlangen jetzt genau dieses Verhalten: Ohne ein gemeinsames Foto lässt sich die Datei nicht nur einmal speichern, und Titel und Beschreibung können nicht zum Foto gehören. Der Prüfaufwand beim Löschen wird deshalb bewusst in Kauf genommen.
Was CR-1 offen lässt, hat das Team selbst festgelegt, weil der Auftraggeber nicht mehr gefragt werden kann (CHANGE_REQUEST.md, Abschnitt 4): Ein Foto, das in keinem Album mehr liegt, wird mit der bestehenden Rückfrage gelöscht (A-17); dieselbe Datei über „Foto hinzufügen“ nimmt das vorhandene Foto auf (A-18).

**Entscheidung**
`Photo` ist ein eigenes Objekt mit `PhotoId`, `ContentHash`, Format, Größe, Titel, Beschreibung und Tags. Es wird über einen neuen Port `PhotoRepository` gespeichert (Adapter `FilePhotoRepository`, in Tests `InMemoryPhotoRepository`; Prinzip wie ADR-001). Titel, Beschreibung und Tags werden am Foto geändert und gelten damit in jedem Album, in dem es liegt (CR-1.1).
`Album` hält nur noch Verweise auf seine Fotos (`PhotoId` und `ContentHash`). Höchstens 100 Fotos und die Duplikatregel prüft weiter `Album` (AE-01, A-05); den Hash braucht es dafür.
Je Foto gibt es genau eine Bildkopie, abgelegt über die `PhotoId` wie bisher (`<Datenordner>/photos/<photoId>.<jpg|png>`). Der Port `PhotoStorage` behält seine Methoden. Verwiesen wird über die `PhotoId`, nicht über den SHA-256 wie in der von ADR-002 verworfenen Variante: So bleiben Fotos, die vor CR-1 als Kopien in verschiedenen Alben lagen, nach der Migration mit ihren eigenen Titeln erhalten.

```
<Datenordner>/albums/<albumId>.json       formatVersion 2: id, name, photos [{id, hash}]
<Datenordner>/photo-data/<photoId>.json   id, hash, format, sizeBytes, title, description, tags
<Datenordner>/photos/<photoId>.<jpg|png>  Bildkopie, unverändert
```

Der Ordner `photo-data/` ist ein Vorschlag. `album.json` bekommt das Feld `"formatVersion": 2`; eine Albumdatei ohne `formatVersion` ist Version 1. Beim Start migriert die App einmal, bevor sie die Kopien abgleicht: Aus jedem eingebetteten Foto wird eine Fotodatei mit derselben `PhotoId`, danach wird die Albumdatei als Version 2 geschrieben, beides über eine temporäre Datei (NFA-02). Die Bildkopien bleiben, wo sie sind. Eine unterbrochene Migration läuft beim nächsten Start erneut und kommt zum selben Ergebnis. Fotos mit gleichem Inhalt in verschiedenen Alben werden dabei nicht zusammengelegt, weil sie verschiedene Titel haben können. Nach der Migration kann es deshalb mehrere Fotos mit gleichem Inhalt geben. Fügt die Nutzer:in diese Datei erneut über „Foto hinzufügen“ hinzu (A-18), nimmt `AddPhotoUseCase` das Foto mit der kleinsten `PhotoId` (als Text verglichen) auf, damit das Ergebnis nicht von der Reihenfolge der Dateien abhängt. Eine Albumdatei mit unbekannter `formatVersion` wird nicht als defekt übersprungen; der Abgleich löscht dann nichts.
Beim Start behält der Abgleich (`CleanUpCopiesUseCase`, `PhotoStorage.deleteCopiesExcept`) Fotodateien und Bildkopien nur für Fotos, die in mindestens einem Album liegen, und entfernt verwaiste Dateien unter `photo-data/` und `photos/` (NFA-04, A-17). Die Migration ruft `Main` davor auf.

Aus den Teamentscheidungen folgt:
- `RemovePhotoUseCase` und `DeleteAlbumUseCase` löschen Fotodatei und Bildkopie, sobald ein Foto in keinem Album mehr liegt (A-17). Eine eigene Aktion „Foto endgültig löschen“ gibt es nicht.
- `AddPhotoUseCase` nimmt bei gleichem Inhalt das vorhandene Foto auf (A-18).

**Alternativen (verworfen)**
- Foto weiter in `album.json` einbetten, Titel, Beschreibung und Tags in jedem Album mitführen und bei einer Änderung in allen Alben nachziehen – eine Änderung schreibt mehrere Albumdateien; scheitert eine davon oder stürzt die App ab, widersprechen sich die Alben (NFA-02); Titel und Beschreibung gehörten weiter zum Album (widerspricht CR-1.1).
- Bildkopie über den `ContentHash` benennen, Foto weiter je Album – die Datei läge nur einmal vor, Titel und Beschreibung blieben aber je Album (widerspricht CR-1.1); Löschen müsste trotzdem alle Alben nach dem Hash durchsuchen.
- Eine gemeinsame Datei `photos.json` für alle Fotos – eine defekte Datei betrifft alle Fotos, jede Änderung schreibt alles neu (wie bei den Albumdateien, ARCHITECTURE.md Abschnitt 2).
- Fotodateien unter `photos/` neben den Bildkopien – `deleteCopiesExcept` löscht dort jede Datei, die nicht `<photoId>.<jpg|png>` heißt.

**Konsequenzen**
+ Datei, Titel, Beschreibung und Tags gibt es je Foto nur einmal (CR-1.1) · + die Migration benennt keine Bildkopie um, `PhotoStorage` behält seine Methoden · + die Regeln zu 100 Fotos und Duplikat bleiben bei `Album` · − ein Port, ein Adapter und eine Datei je Foto mehr · − Hinzufügen schreibt Bildkopie, Fotodatei und Albumdatei; die Reihenfolge für NFA-02 ist in ARCHITECTURE.md 6.1 neu festzulegen · − Löschen und Entfernen müssen prüfen, ob das Foto noch in einem anderen Album liegt (bewusst in Kauf genommen, siehe Kontext) · − vorhandene Albumdateien müssen einmal migriert werden
