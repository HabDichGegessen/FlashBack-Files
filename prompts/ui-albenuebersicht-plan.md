# Plan für die JavaFX-Albenübersicht (#53)

Prompt für AI_USAGE.md, Fall 3 (Block 4). Werkzeug: Claude Code in VS Code, Modell Claude Opus 5.5.

```
Issue #53: JavaFX-Albenübersicht. Bezug FA-06, FA-08, FA-09, NFA-05.
Lies zuerst Issue #53, die AK zu FA-06, FA-08, FA-09 in REQUIREMENTS.md, ARCHITECTURE.md, ISSUES_ABWEICHUNGEN.md, den Prototyp unter docs/prototyp/ und die vorhandenen Use Cases (CreateAlbumUseCase, RenameAlbumUseCase, DeleteAlbumUseCase, ShowAlbumUseCase.listAlbums).
Dann zeig mir einen Plan: welche Klassen in ui, welche Use Cases wo aufgerufen werden, wie ok/warning/error angezeigt werden und welche AK du damit abdeckst.
Beim Löschen: bei Abbruch der Rückfrage keinen Use Case aufrufen (AK-09.2), bei Warning ist das Album trotzdem weg (AK-09.3).
Verdrahtung zum Testen vorläufig in PhotoAlbumApp.start mit FileAlbumRepository, FilePhotoStorage, FileImageInspector auf einen Testordner.
Noch keinen Code schreiben, erst Plan.
```
