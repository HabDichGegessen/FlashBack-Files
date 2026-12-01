# ADR-003: Fehlerbehandlung – Exception in der Domäne, Result an die Oberfläche

**Status:** akzeptiert · 2026-10-22 · ergänzt 2026-11-17 (`Result.warning`)

**Kontext**
Lehnt das System eine Aktion ab, muss es den Grund anzeigen und das Album unverändert lassen (FA-02, FA-03, FA-04, FA-06, FA-08). Bei Ablehnung oder gescheitertem Speichern muss der gespeicherte Stand derselbe sein wie vorher (NFA-02, AK-NFA-02.1). Ein bestätigtes Löschen eines Albums oder Entfernen eines Fotos wird dagegen zu Ende geführt, auch wenn eine Bildkopie nicht gelöscht werden kann; die Nutzer:in bekommt dann einen Hinweis (NFA-04, AK-09.3, AK-10.3). Die Oberfläche enthält keine Regel; die Anwendung übersetzt Fehler.

**Entscheidung**
`Album` und `Photo` prüfen ihre Regeln, bevor sie etwas ändern, und werfen bei einem Verstoß eine Exception. Der Use Case fängt sie und gibt der Oberfläche eines von drei Ergebnissen zurück:
- `Result.ok` – Aktion ausgeführt
- `Result.warning(Grund)` – Aktion ausgeführt, aber nicht vollständig (AK-09.3, AK-10.3)
- `Result.error(Grund)` – Aktion abgelehnt oder Speichern gescheitert; gespeicherter Stand unverändert

Kopie ablegen und speichern passiert erst nach erfolgreicher Prüfung. Scheitert `save` nach `storeCopy`, löscht der Use Case die Kopie wieder (`deleteCopy`), damit kein Rest übrig bleibt. Die Oberfläche zeigt die Meldung aus dem `Result`.

**Alternativen (verworfen)**
- Exceptions bis in die Oberfläche durchreichen – die Oberfläche müsste Fachfehler kennen und deuten; Fehlerlogik läge in der UI.
- Domäne gibt `true`/`false` oder Fehlercodes zurück – der Aufrufer kann das Ergebnis übersehen; der Grund für die Meldung geht verloren oder muss außerhalb der Domäne zusammengesetzt werden.
- `Result.ok` mit Hinweis statt eines eigenen `Result.warning` – `ok` hätte zwei Bedeutungen (vollständig erledigt oder erledigt mit Rest); der Sonderfall wäre in Code und Tests schwerer zu erkennen und keiner Anforderung eindeutig zuzuordnen.

**Konsequenzen**
+ Oberfläche ohne Fachlogik · + Album bleibt bei Fehler unverändert (erst prüfen, dann speichern) · + jedes Ergebnis gehört zu genau einer Anforderung (ok → Normalfall, warning → NFA-04, error → NFA-02), Fehlerpfade sind im Test prüfbar · − jeder Use Case muss Exceptions in Meldungen übersetzen · − die Oberfläche braucht drei Zweige · − Aufräumen der Kopie ist zusätzlicher Code im Use Case (umgekehrte Reihenfolge – erst speichern, dann kopieren – wäre schlechter: scheitert die Kopie, verweist das Album auf ein Foto ohne Datei)
