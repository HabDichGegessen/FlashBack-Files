# Block 6 · Change Request in der UI (#88)

Setze B6-10 nach `CHANGE_REQUEST.md` um. Die JavaFX-Oberfläche soll CR-1 bedienbar machen und weiterhin nur Use Cases aufrufen sowie deren `Result`-Meldungen anzeigen.

Prüfe zuerst die vorhandenen UI-, Use-Case- und Test-Schnittstellen. Unterstütze insbesondere FA-11 (Foto in weiteres Album), FA-13/FA-14 (Tags zuweisen und entfernen) und FA-15 (Filterauswahl aus Tags des geöffneten Albums, „Alle“ zum Aufheben, Trefferzahl). Überarbeite betroffene Rückfragen zu Löschen und Entfernen gemäß A-17. Folge den vorhandenen Architektur- und Stilregeln, ändere keine Anforderungen, und ergänze Tests für neu benötigte Anwendungslogik.

Führe `./mvnw verify` mit Java 21 aus. Halte in der PR-Beschreibung fest, welche neuen Abläufe manuell geprüft wurden; markiere nicht geprüfte UI-Abläufe ausdrücklich und ergänze einen Screenshot in `docs/prototype/`, sofern die Oberfläche wesentlich umgestaltet wurde.
