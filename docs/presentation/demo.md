# Demo · Photo Album (höchstens 90 Sekunden)

Karte #101 (B7-07). Ein Ablauf von „Album anlegen“ bis „Duplikat abgelehnt“, mit einem Fehlerfall. Die Testdaten liegen in [`demo-testdaten/`](demo-testdaten/).

## Testdaten

| Datei | Zweck |
|---|---|
| `strand.jpg` | Foto, das beschrieben wird |
| `berge.jpg` | Reserve, falls ein Foto mehr gezeigt werden soll |
| `stadt.png` | zeigt, dass auch PNG geht (FA-02) |
| `strand-kopie.jpg` | **gleicher Inhalt** wie `strand.jpg`, nur anderer Name: Fehlerfall Duplikat (FA-03, AK-03.4) |

`strand-kopie.jpg` ist byteweise identisch mit `strand.jpg`. Damit sieht man, dass das Duplikat am Inhalt erkannt wird und nicht am Dateinamen.

## Vorbereitung (vor der Präsentation, nicht Teil der 90 Sekunden)

1. App schließen. Den Datenordner `%LOCALAPPDATA%\PhotoAlbum` in `PhotoAlbum_vorDemo` umbenennen (nicht löschen), damit die App leer startet.
2. App starten: `mvnw.cmd javafx:run` im Repo-Ordner. Fenster groß ziehen.
3. Den Ordner `docs/presentation/demo-testdaten` einmal im Dateidialog öffnen, damit er beim ersten „Foto hinzufügen“ schon ausgewählt ist.
4. Nach der Präsentation: App schließen, den neuen Ordner `PhotoAlbum` löschen und `PhotoAlbum_vorDemo` zurückbenennen.

## Ablauf

| # | Zeit | Aktion | Was man sagt |
|---|---|---|---|
| 1 | 0:00 | „+ Neues Album“, Name `Urlaub 2026`, „Album anlegen“ | „Wir legen ein Album an.“ (FA-06) |
| 2 | 0:10 | Album öffnen, zweimal „+ Foto hinzufügen“: erst `strand.jpg`, dann `stadt.png` (der Dialog nimmt immer nur eine Datei) | „JPEG und PNG lassen sich hinzufügen. Die App speichert eine eigene Kopie, das Original bleibt unverändert.“ (FA-01, FA-02, A-02) |
| 3 | 0:25 | beim Strandfoto „Beschreiben“, Titel `Strand`, Beschreibung `Erster Abend am Meer`, „Speichern“ | „Titel und Beschreibung sind optional und haben feste Längengrenzen.“ (FA-05) |
| 4 | 0:40 | **Fehlerfall:** „+ Foto hinzufügen“, `strand-kopie.jpg` | „Die Datei heißt anders, der Inhalt ist aber derselbe. Die App erkennt das am Inhalts-Hash und lehnt sie ab.“ Meldung zeigen: „Dieses Foto ist bereits im Album.“ (FA-03, AK-03.4) |
| 5 | 0:55 | *nach #88:* beim Strandfoto den Tag `Meer` zuweisen, dann nach `Meer` filtern | „Neu durch den Change Request: Tags und Filter, mit Trefferzahl.“ (FA-13, FA-15) |
| 6 | 1:10 | „← Alben“ | „Die Übersicht zeigt das Album mit 2 Fotos. Alles ist lokal gespeichert und übersteht einen Neustart.“ (FA-07, NFA-02) |

Geübt: 1:28 und 1:20 ohne Schritt 5, noch mit drei Fotos in Schritt 2 (siehe unten). Das ist knapp unter 90 Sekunden. Mit zwei Fotos sollte es etwas kürzer werden; vor der Präsentation neu stoppen.

Schritt 5 kommt erst dazu, wenn #88 (Oberfläche für den Change Request) auf `main` ist. **Achtung:** Mit Schritt 5 wird die Demo voraussichtlich zu lang. Dann in Schritt 3 nur den Titel eingeben und danach noch einmal mit Stoppuhr üben. Vor der Präsentation mit dem Stand des Tags `final` noch einmal durchklicken und die Meldungstexte in dieser Tabelle mit der App abgleichen.

## Üben

- Zweimal mit Stoppuhr durchspielen, Zeiten in die Tabelle oben eintragen.
- Notlösung: einen Durchlauf als Bildschirmvideo aufnehmen (Windows: Win + Alt + R) und neben die Folien legen.

| Durchlauf | Datum | Dauer | Was hakte |
|---|---|---|---|
| 1 | 06.12.2026 | 1:28 | nichts; Meldung beim Duplikat wie im Skript |
| 2 | 06.12.2026 | 1:20 | nichts |
