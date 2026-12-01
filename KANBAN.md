> **Block 3** · Karte **B3-01** · Verantwortlich: **P4** · Review: **P5**
> Branch: `block3/maven-geruest`
> Bezug: Projektbeschreibung Abschnitt 6

## Worum geht es?
Das Projektgerüst ist ein leeres, aber baubares Java-21-Projekt. Der Maven-Wrapper (`mvnw`) sorgt dafür, dass bei allen dieselbe Maven-Version läuft. Die CI (`.github/workflows/ci.yml`) baut und testet bei jedem Pull Request automatisch. **Dieser PR geht nicht über den Browser**, weil `mvnw` als ausführbar markiert werden muss.

## Schritte
- [ ] Branch `block3/maven-geruest` lokal anlegen (GitHub Desktop: **Branch → New branch**).
- [ ] `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/`, `.github/workflows/ci.yml`, `Main.java` und `ui/PhotoAlbumApp.java` aus der ZIP kopieren.
- [ ] Im Terminal im Projektordner `git update-index --chmod=+x mvnw` ausführen, sonst scheitert die CI mit „Permission denied“.
- [ ] `./mvnw verify` lokal ausführen (Windows: `mvnw.cmd verify`), muss BUILD SUCCESS zeigen.
- [ ] In der README den Abschnitt „Build und Run“ ergänzen. Pushen, PR öffnen, Reviewer P5, `Closes #30`.

## Fertig, wenn
- [ ] Auf GitHub unter **Actions** ist der Lauf für den PR grün.
- [ ] Der PR ist gemergt.

## Hängt ab von
- #29 Tag block-2 setzen

## Commit und Pull Request
- Commit-Nachricht (Vorschlag): `chore: add maven wrapper, project skeleton and ci workflow (#30)`
- In die PR-Beschreibung: `Closes #30`, dann schließt GitHub diese Karte beim Merge von selbst.
- Reviewer: P5. Wenn KI mitgeholfen hat: Label `ai-assisted`.

> **Block 3** · Karte **B3-02** · Verantwortlich: **P1**

## Worum geht es?
Ab jetzt soll GitHub einen Pull Request nur mergen lassen, wenn die CI grün ist. Das geht erst, nachdem die CI einmal gelaufen ist, weil GitHub den Check vorher nicht kennt.

## Schritte
- [ ] Unter **Actions** prüfen, dass der letzte Lauf grün ist.
- [ ] **Settings → Branches** (bzw. Rulesets) → Regel für `main` bearbeiten → „Require status checks to pass“ anhaken → Check `build` auswählen → speichern.

## Fertig, wenn
- [ ] Ein PR mit roter CI zeigt „Merging is blocked“.

## Hängt ab von
- #30 PR 9: Maven-Gerüst mit Wrapper, CI und README Build & Run

> **Block 3** · Karte **B3-03** · Verantwortlich: **P5** · Review: **P1**
> Branch: `block3/domaene`
> Bezug: GR-01 bis GR-05, ARCHITECTURE Abschnitt 5

## Worum geht es?
Die Domäne ist das Herz der App: Die Klassen `Album` und `Photo` prüfen selbst alle Geschäftsregeln (Name 1 bis 50 Zeichen, max. 100 Fotos, kein Duplikat, Titellänge). So gelten die Regeln immer, egal ob die UI oder ein Test die Methode aufruft. Die Domäne kennt keine Technik (kein `java.io`, kein JavaFX).

## Schritte
- [ ] Lokal Branch `block3/domaene` anlegen.
- [ ] `src/main/.../domain/*`, `src/test/.../domain/*` und `src/test/.../architecture/*` aus der ZIP kopieren und lesen.
- [ ] `./mvnw verify` ausführen, muss grün sein.
- [ ] Pushen, PR öffnen, Reviewer P1, `Closes #32`.

## Fertig, wenn
- [ ] Tests für die Geschäftsregeln laufen grün in der CI.

## Hängt ab von
- #30 PR 9: Maven-Gerüst mit Wrapper, CI und README Build & Run

## Commit und Pull Request
- Commit-Nachricht (Vorschlag): `feat(domain): add album and photo with invariants (GR-01..GR-05, #32)`
- In die PR-Beschreibung: `Closes #32`, dann schließt GitHub diese Karte beim Merge von selbst.
- Reviewer: P1. Wenn KI mitgeholfen hat: Label `ai-assisted`.

> **Block 3** · Karte **B3-04** · Verantwortlich: **P1** · Review: **P2**
> Branch: `block3/ports-add-photo`
> Bezug: FA-05 bis FA-08, ADR-001

## Worum geht es?
Ein Port ist ein Interface in der Schicht `application`, das in Fachsprache sagt, was ein Use Case braucht (z. B. `AlbumRepository.save(album)`). Ein Adapter in `infrastructure` setzt den Port technisch um. Der `AddPhotoUseCase` koordiniert „Foto hinzufügen“: Datei prüfen, Album laden, `album.addPhoto()`, speichern.

## Schritte
- [ ] Lokal Branch `block3/ports-add-photo` anlegen.
- [ ] `application/*`, `infrastructure/*` und die zugehörigen Tests aus der ZIP kopieren.
- [ ] `./mvnw verify` ausführen, muss grün sein.
- [ ] Pushen, PR öffnen, Reviewer P2, `Closes #33`.

## Fertig, wenn
- [ ] AddPhotoUseCase-Tests laufen grün in der CI.

## Hängt ab von
- #32 PR 10: Domäne Album und Photo mit Invarianten und Tests

## Commit und Pull Request
- Commit-Nachricht (Vorschlag): `feat(application): add ports and AddPhotoUseCase (FA-05..FA-08, #33)`
- In die PR-Beschreibung: `Closes #33`, dann schließt GitHub diese Karte beim Merge von selbst.
- Reviewer: P2. Wenn KI mitgeholfen hat: Label `ai-assisted`.
