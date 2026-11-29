# ADR-002: Eigene Kopie der Bilddatei je Album

**Status:** akzeptiert · 2026-10-22 · ergänzt 2026-11-17 (Ablageort, Aufräumen beim Start)

**Kontext**
Originaldateien der Nutzer:in werden nie verändert oder gelöscht (A-02). Ein gelöschtes Album löscht seine Fotos mit (AE-03); danach dürfen keine Bilddaten mehr vorhanden sein, die nur zu diesem Album gehören. Scheitert das Löschen einer einzelnen Bildkopie, muss sie spätestens beim nächsten Start entfernt werden (NFA-04, AK-09.4, AK-10.4). Dasselbe Foto darf in mehreren Alben liegen (A-05). Fotos dürfen das Gerät nicht ohne Bestätigung verlassen (KS-01).

**Entscheidung**
Beim Hinzufügen legt die App eine eigene Kopie der Bilddatei je Album im lokalen, nicht synchronisierten Anwendungsordner ab (A-07, A-12). Die Kopie wird über die `PhotoId` abgelegt und wiedergefunden. Port `PhotoStorage`, Adapter `FilePhotoStorage`.
Beim Start gleicht die App die Kopien in der Ablage mit den Fotos aller Alben ab und entfernt Kopien, die zu keinem Foto gehören (NFA-04).

**Alternativen (verworfen)**
- Eine gemeinsame Kopie je Foto über den SHA-256, auf die die Alben verweisen (auch als sichtbarer „Fotopool“) – Löschen müsste alle anderen Alben prüfen, die Regel läge nicht mehr nur bei `Album`, mehr Fehlerfälle und Tests; ein Fotopool bräuchte zusätzliche Use Cases, die nicht gefordert sind (Projektbeschreibung 2: zusätzliche Features ≠ bessere Bewertung).
- Keine Kopie, nur Verweis auf das Original – wird das Original verschoben oder gelöscht, ist das Foto im Album nicht mehr lesbar (Fall A-08 wäre der Normalfall).
- Gescheiterte Kopien in einer Liste speichern und beim Start abarbeiten – eine Datei mehr; scheitert schon das Schreiben der Liste, bleibt die Kopie unentdeckt; Reste aus anderen Fehlern (z. B. Speichern und Zurücklöschen beim Hinzufügen scheitern, Absturz) würden nicht erfasst.

**Konsequenzen**
+ Album funktioniert unabhängig vom Original · + Löschen einfach und vollständig (NFA-04) · + der Abgleich beim Start erfasst jeden Rest, egal wie er entstanden ist · − jedes Foto liegt mindestens doppelt auf der Festplatte, in mehreren Alben entsprechend öfter · − beim Start werden alle Albumdaten und alle Kopien einmal durchgesehen
