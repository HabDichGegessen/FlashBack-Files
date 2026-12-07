# Photo Album

Gruppenprojekt im Kurs Software Engineering II.1 an der DHBW Heilbronn (WS 2026/27).

Wir entwickeln eine Fotoalbum-App für Jugendliche und junge Erwachsene, mit der sie ihre digitalen Fotos in Alben ordnen können. Alben lassen sich anlegen, ansehen, umbenennen und löschen. Fotos kann man einem Album hinzufügen, ansehen und wieder entfernen und ihnen einen Titel oder eine Beschreibung geben. Ungültige Eingaben, etwa ein leerer Albumname oder ein Foto, das schon im Album liegt, lehnt die App mit einer Meldung ab und lässt den bisherigen Stand unverändert. Seit v1.1.0 (Change Request CR-1) kann ein Foto in mehreren Alben liegen, ohne doppelt gespeichert zu werden, und Fotos lassen sich mit Tags versehen und danach filtern. Alle Daten bleiben lokal auf dem Rechner; Cloud, Login und Teilen gehören nicht zum Auftrag.

## Dokumentation

| Datei | Inhalt |
|---|---|
| [REQUIREMENTS.md](REQUIREMENTS.md) | Anforderungen, Use Cases, Akzeptanzkriterien und Annahmen (Version 2 nach CR-1) |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Schichten, Ports, Datenablage; Entscheidungen in [docs/adr/](docs/adr/), Diagramme in [docs/design/](docs/design/), Klick-Prototyp in [docs/prototyp/](docs/prototyp/index.html) |
| [TESTING.md](TESTING.md) | Teststrategie, Traceability Akzeptanzkriterium → Test, Performance, Usability, Coverage, Regression |
| [CHANGE_REQUEST.md](CHANGE_REQUEST.md) | Impact Analysis, Plan und Rückblick zu CR-1 |
| [docs/REFACTORING.md](docs/REFACTORING.md) | Refactoring „Album laden und speichern“ (#85) |
| [AI_USAGE.md](AI_USAGE.md) | KI-Einsatzfälle; Werkzeuge in [config/ai.yml](config/ai.yml), Prompts in [prompts/](prompts/), Eval-Set in [eval/](eval/) |
| [AGENTS.md](AGENTS.md) | Regeln für KI-Coding-Agents |
| [RISK_ANALYSIS.md](RISK_ANALYSIS.md) | Risiken, Quality Gates, Rollout-Plan, KI-Governance, Release-Entscheidung |
| [CHANGELOG.md](CHANGELOG.md) | Änderungen und bekannte Einschränkungen je Version |
| [docs/presentation/Flashback_Files.pdf](docs/presentation/Flashback_Files.pdf) | Abschlusspräsentation |

## Team

| Name | GitHub |
|---|---|
| Steven Frolov | @habdichgegessen |
| Dominik Walz | @dmw0310 |
| Eric Heinitz | @eric1510 |
| Emily Hägele | @emihaegele |
| Iven Müller | @IvenMueller |

## Vorgehen

Wir arbeiten mit Kanban. Jede Aufgabe ist ein GitHub Issue auf unserem Project-Board mit den Spalten *To Do → In Progress → Review → Done*.

- **WIP-Limit:** höchstens 2 Karten pro Person in „In Progress“. Erst abschließen, dann Neues anfangen.
- **Ablauf je Karte:** Issue → eigener Branch → Pull Request → Review durch eine andere Person → Merge in `main`. Auf `main` wird nicht direkt gepusht.
- **Definition of Done:** Eine Karte ist fertig, wenn ihr Pull Request von einer anderen Person reviewed und in `main` gemergt ist. Sobald die CI läuft (ab Block 4), muss sie zusätzlich grün sein.
- **Takt:** Am Ende jedes Blocks taggen wir den Stand auf `main` (`block-1`, `block-2`, …).
- **Abstimmung:** ein kurzes Treffen pro Woche, um das Board durchzugehen, Blocker zu klären und Karten zu verteilen.

### Warum Kanban

Wir arbeiten nach Kanban, weil es zu unserer Projektsituation passt. Als Team von fünf Personen brauchen wir keine festen Scrum-Rollen und Sprint-Meetings. Ein Board, auf dem jede Aufgabe als Karte sichtbar ist, reicht uns, um den Überblick zu behalten. Die Vorlesungsblöcke geben feste Liefertermine vor, die wir mit Tags (block-1, block-2, …) markieren. Dazwischen ändern sich teilweise die Anforderungen durch Feedback einen Change Request in Block 6. Mit Kanban können wir neue Aufgaben jederzeit einplanen und umpriorisieren, ohne auf das Ende eines Sprints zu warten. Das WIP-Limit von zwei Karten pro Person verhindert, dass zu viel gleichzeitig angefangen und nichts fertig wird. Durch den festen Ablauf bleibt jede Änderung nachvollziehbar.

### Verworfene Alternativen

- **Scrum:** Scrum plant in festen Sprints. Unsere Blöcke geben aber schon einen Takt vor, Sprints daneben wären doppelt. Feste Rollen wie Product Owner und Scrum Master und Termine wie das Daily wären für fünf Leute zu viel Aufwand.
- **Wasserfall:** Hier wird erst alles geplant, dann gebaut und erst am Ende
getestet. Fehler in den Anforderungen würden wir dadurch sehr spät bemerken,
wenn es schon viel Arbeit kostet, sie zu beheben.

## Arbeitsweise

- Jede Änderung läuft so: Issue → Branch `<typ>/<kurz>(#<issue>)` → kleine Commits → Pull Request → Review durch eine andere Person → CI grün → Merge mit Merge-Commit → Branch löschen.
  Beispiel für einen Branch: `feat/create-and-list-albums(#46)`. In der Shell steht der Branch-Name wegen der Klammern und der Raute in Anführungszeichen, z. B. `git switch -c 'feat/create-and-list-albums(#46)'`.
- `main` ist geschützt: Pull Request, ein Approval und der grüne CI-Check `build` sind Pflicht.
- Commit-Betreff: `<typ>(<bereich>): <was im Imperativ> (FA-xx, #n)`, höchstens 72 Zeichen, Englisch.
  Typen: `feat` · `fix` · `test` · `refactor` · `docs` · `build` · `ci` · `chore`.
  Betreffs ohne Inhalt wie „fix“, „WIP“ oder „final“ sind nicht erlaubt; jeder Commit baut grün.
- Pull-Request-Titel: Deutsch, mit Anforderungs-ID und Issue, z. B. „Album erstellen und Alben anzeigen (FA-06, #46)“.
- Pull Requests bleiben unter 400 geänderten Zeilen und nutzen das PR-Template.
- Konflikte werden fachlich gelöst (welche Regel gilt?), danach immer `./mvnw verify`.
- KI-Unterstützung: Regeln in `AGENTS.md`. Pull Requests mit KI-Anteil bekommen das Label `ai-assisted`. Substanzielle Einsatzfälle werden mit Prompt (versioniert unter `prompts/`) in `AI_USAGE.md` dokumentiert.
- Secrets (Passwörter, API-Keys) kommen nie ins Repository.
- Dependabot (`.github/dependabot.yml`) prüft wöchentlich die Maven-Dependencies und die GitHub Actions und schlägt Updates als Pull Request vor. Diese Pull Requests laufen wie jeder andere durch Review und CI.

## Build und Run

Voraussetzung: JDK 21 (z. B. Temurin). Maven muss **nicht** installiert sein. Der Maven-Wrapper lädt beim ersten Aufruf die passende Version (3.9.9), damit bei allen dieselbe Maven-Version läuft.

```sh
# Build und alle Tests (wie in der CI)
./mvnw verify          # Windows: mvnw.cmd verify

# Anwendung starten (JavaFX)
./mvnw javafx:run      # Windows: mvnw.cmd javafx:run
```

Die CI (`.github/workflows/ci.yml`) führt `./mvnw verify` bei jedem Pull Request auf `main` und bei jedem Push auf `main` aus.

Die App speichert Alben und Bildkopien in einem lokalen, nicht synchronisierten Datenordner (A-12):

| System | Datenordner |
|---|---|
| Windows | `%LOCALAPPDATA%\PhotoAlbum` |
| macOS | `~/Library/Application Support/PhotoAlbum` |
| Linux und andere | `~/.photoalbum` |

Darin liegen `albums/` (eine JSON-Datei je Album mit Verweisen auf die Fotos), `photo-data/` (eine JSON-Datei je Foto mit Titel, Beschreibung und Tags) und `photos/` (eine Bildkopie je Foto, ADR-005). Wer neu anfangen will, löscht den Ordner bei geschlossener App. Vor einem Update auf eine neue Version den Ordner bei geschlossener App sichern: v1.1.0 stellt alte Albumdateien beim ersten Start um, und v1.0.0 kann sie danach nicht mehr lesen (RISK_ANALYSIS.md Abschnitt 5).

## Versionen

Versionsnummern folgen [Semantic Versioning](https://semver.org/lang/de/): `MAJOR.MINOR.PATCH`. `PATCH` steigt bei Fehlerbehebungen, `MINOR` bei neuen Funktionen, `MAJOR` bei Änderungen, die bestehende Daten oder Abläufe brechen. Solange die Version mit `0.` beginnt, ist die App in Entwicklung und kann sich noch grundlegend ändern.

- Jedes Release bekommt einen Tag `vMAJOR.MINOR.PATCH` auf `main` und ein GitHub Release mit dem Text aus dem Changelog.
- Was sich je Version geändert hat und welche Einschränkungen bekannt sind, steht in [`CHANGELOG.md`](CHANGELOG.md) (Format „Keep a Changelog“).
- Die Tags `block-1`, `block-2`, … markieren nur das Ende eines Blocks und sind keine Releases.

| Version | Inhalt |
|---|---|
| `v0.1.0` | erster lauffähiger Kern: Alben und Fotos verwalten (FA-01 bis FA-10) |
| `v1.0.0` | alle Pflichtfunktionen, abgesichert durch Tests nach den Akzeptanzkriterien |
| `v1.1.0` | Change Request CR-1: ein Foto in mehreren Alben, Tags und Filter nach Tag (FA-11, FA-13 bis FA-15) |

## Git Hooks einrichten

Damit nicht versehentlich direkt auf `main` committet oder gepusht wird, nutzen wir eigene Git Hooks.
Nach dem Klonen einmalig ausführen:

```sh
git config core.hooksPath .githooks
```

Danach werden Commits und Pushes auf `main` automatisch blockiert.
Bitte immer einen eigenen Branch nach der Regel unter „Arbeitsweise“ erstellen, z. B. `git switch -c 'feat/create-and-list-albums(#46)'`.