# Photo Album

Gruppenprojekt im Kurs Software Engineering II.1 an der DHBW Heilbronn (WS 2026/27).

Wir entwickeln eine Fotoalbum-App für Jugendliche und junge Erwachsene, mit der sie ihre digitalen Fotos in Alben ordnen können. Alben lassen sich anlegen, ansehen, umbenennen und löschen. Fotos kann man einem Album hinzufügen, ansehen und wieder entfernen und ihnen einen Titel oder eine Beschreibung geben. Ungültige Eingaben, etwa ein leerer Albumname oder ein Foto, das schon im Album liegt, lehnt die App mit einer Meldung ab und lässt den bisherigen Stand unverändert.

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

## Git Hooks einrichten

Damit nicht versehentlich direkt auf `main` committet oder gepusht wird, nutzen wir eigene Git Hooks.
Nach dem Klonen einmalig ausführen:

```sh
git config core.hooksPath .githooks
```

Danach werden Commits und Pushes auf `main` automatisch blockiert.
Bitte immer einen Feature-Branch erstellen: `git switch -c feature/dein-feature`