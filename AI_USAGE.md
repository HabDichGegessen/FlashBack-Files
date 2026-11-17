# AI_USAGE.md · Photo Album

Dokumentation unseres KI-Einsatzes nach Projektbeschreibung, Abschnitt 13.

## Fall 1 · Block 2 · „Grill me“ zur REQUIREMENTS.md

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | REQUIREMENTS.md v1 von einer KI als kritischem Auftraggeber prüfen lassen: Lücken, Widersprüche, fehlende Grenzfälle und unklare Begriffe finden (Block 2, Folie 36). |
| Werkzeug/Modell | Claude Opus 5.5 (claude.ai) · Prompt: [`prompts/grill-me.md`](prompts/grill-me.md). Als Kontext durfte die KI nur `docs/REQUIREMENTS.md` und die Projektbeschreibung verwenden. |
| Ergebnis | 8 Fragen, die wir selbst beantwortet haben, danach die 5 wichtigsten offenen Punkte als Tabelle (Zusammenfassung unten). |
| Kritische Bewertung | Die meisten Punkte waren berechtigt: Vieles hatten wir entschieden, aber nicht aufgeschrieben (Ablageort, Prüfreihenfolge, selbst festgelegte Zahlen), und zwei Anforderungen widersprachen sich im Fehlerfall (NFA-02, NFA-04). Nicht übernommen haben wir Vorschläge, die einen Stakeholder umformulieren, Messdetails in eine Anforderung ziehen oder eine bereits getroffene Annahme wieder zur Frage machen würden – erkannt durch Abgleich mit der Projektbeschreibung, Folie 25 und unseren Annahmen. |
| Entscheidung | Die meisten Vorschläge übernommen oder angepasst, 4 begründet verworfen (Tabelle unten). |

### Offene Punkte der KI und unsere Entscheidung

| Thema | Problem laut KI | Entscheidung | Begründung |
|---|---|---|---|
| Löschen im Fehlerfall | Scheitert das Löschen eines Albums mittendrin, widersprechen sich NFA-02 (Stand wie vorher) und NFA-04 (keine Bilddaten mehr). | übernommen: NFA-02 nimmt bestätigtes Löschen aus | Ein bestätigtes Löschen wird zu Ende geführt, nicht zurückgedreht. |
| | | angepasst: NFA-04 ergänzt um „klappt das Löschen einer Datei nicht, wird sie spätestens beim nächsten Start entfernt“ | Der Normalfall „direkt nach Abschluss“ bleibt; die Ausnahme gilt nur für den Fehlerfall. |
| | | übernommen: AK für gescheitertes Hinzufügen (UC-05 6a) und gescheitertes Löschen | FA-09 und FA-10 hatten keinen Fehlerfall. |
| | S4 („wirklich verschwinden“) passe nicht zur Messgröße von NFA-04. | verworfen: S4 umformulieren | Die Stakeholder-Tabelle gibt den Bedarf in den Worten des Stakeholders wieder; präzisiert wird er in NFA-04. |
| | Abgrenzung von „gelöscht“ (Papierkorb, Wiederherstellung, Überschreiben) als Annahme eintragen. | verworfen | NFA-04 legt fest, was weg sein muss: keine Bilddaten in der Datenhaltung der App. Was außerhalb der App mit dem Datenträger möglich ist, liegt außerhalb der Systemgrenze. |
| Annahmen | Selbst festgelegte Werte (3 s, 4 von 5 Testpersonen, 60 s) stehen in keiner Annahme. | übernommen: als Annahmen in 3.2 | Sonst sieht es so aus, als kämen die Werte vom Auftraggeber. |
| KS-01 | „Dienst außerhalb der App“ meint nur von der App ausgelöste Übertragungen, steht aber nicht im Text. Liegt die Ablage in einem synchronisierten Ordner (z. B. OneDrive), verlassen Fotos trotzdem das Gerät. Der Messweg prüft nur TCP. | übernommen: „von der App ausgelöst“ in KS-01 · Ablage in einem lokalen, nicht synchronisierten Ordner als Annahme und im Given von AK-KS-01.1 · Messweg auf allen Netzwerkverkehr der App | Echte Lücke, die wir übersehen hatten. |
| NFA-01 | Ohne Fotogröße ist die Ladezeit mit beliebig kleinen Bildern erfüllbar; Quelle der 3 s fehlt. | übernommen: 3 s als Annahme · angepasst: Größenordnung der Testfotos als Annahme in der Bedingung | Bedingung muss die Prüfung festlegen; der Wert ist unser eigener. |
| | Referenz-Laptop in die NFA aufnehmen. | verworfen | Die Beispiel-NFA auf Folie 25 nennt das Gerät auch nicht; Gerät und Messverfahren gehören in TESTING.md. |
| Dateityp und Prüfreihenfolge | UC-05 („ob es ein Bild ist“) widerspricht FA-02 („nur JPEG oder PNG“). Bei mehreren Fehlern ist offen, welche Meldung kommt. | übernommen: UC-05 an FA-02 angleichen · Reihenfolge lesbar → Format → Größe → doppelt → Album voll, nur der erste Fehler wird gemeldet · AK für ein GIF und für eine Datei mit mehreren Fehlern | Echter Widerspruch; Reihenfolge stand bisher nur im Testentwurf. |
| | HEIC-Fotos (iPhone) dem Auftraggeber vorlegen. | verworfen | Nach A-03 sind nur JPEG und PNG erlaubt. iPhones können Fotos als JPEG speichern und wandeln sie beim Übertragen auf einen PC um. |
| Doppelte Albumnamen | Für Umbenennen in den eigenen Namen, Groß-/Kleinschreibung und „Urlaub 1 1“ fehlen AK. | übernommen | Die Regel ist sonst nicht prüfbar. |
| NFA-05 | Zielgruppe und „leere Albenübersicht“ stehen nicht in der Bedingung. | übernommen | Beides gehört zur Messbedingung. |
