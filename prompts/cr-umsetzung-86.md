# Prompt: Umsetzung des Change Request CR-1 (#86)

Versionierte Zusammenfassung der Arbeitsanweisungen an Claude Opus 5.5 in Claude Code im Web (claude.ai/code) in Block 6. Kein wörtliches Chatprotokoll; die Anweisungen kamen über mehrere Nachrichten.

## Auftrag

- Setze #86 (B6-08) nach CHANGE_REQUEST.md um, in der Reihenfolge aus Abschnitt 6.5. Fang mit den Teilen an, die von nichts anderem abhängen.
- Halte dich an AGENTS.md: Regeln nur in `domain`, Grenzwerte als Konstanten, Tests je Akzeptanzkriterium mit der AK-ID im `@DisplayName`, nichts entscheiden, was nicht festgelegt ist.
- Jeder PR unter 400 Zeilen; Abweichungen von der Impact Analysis im PR unter „Abweichungen“ begründen.
- Prüfe beim Umsetzen, ob die Vorschläge der Impact Analysis (Klassennamen, Signaturen, Aufteilung) im Code funktionieren, und melde, was nicht passt.

## Nach den Reviews

- Setze die Punkte aus den Reviews um (#169, #171, #180) und schreibe die Antwort an den Reviewer als Entwurf; abgeschickt wird sie von Emily.
