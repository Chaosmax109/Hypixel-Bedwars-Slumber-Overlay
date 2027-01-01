# Hypixel Bedwars Slumber Overlay

Ein Addon für [LabyMod 4](https://www.labymod.net), das deine **Slumber Tickets** aus Hypixel Bed Wars im Spiel und in OBS anzeigt, mit Zielen und Stream-Alerts.

**Getestete Versionen:** 1.8.9, 26.2

Inoffizielles Fanprojekt, nicht mit Hypixel oder LabyMod verbunden.

## Funktionen

- **Kontostand:** liest den Stand vom Scoreboard oder Slumber Wallet und zählt Einnahmen über den Chat mit
- **Widgets im Spiel:** Tickets, Session, Session-Ziel, Gesamtziel, Session-Spiele, Session-Siege und Session-Niederlagen, einzeln verschiebbar
- **Limit-Warnung:** Die Zahl wechselt die Farbe, wenn das Wallet fast oder ganz voll ist
- **Ziele:** eins für die Session, eins für den Kontostand
- **Ziel-Rechner:** Wunsch-Kontostand eingeben, das Addon rechnet das passende Session-Ziel aus (Befehl oder LabyMod-Menü). Bei jedem Abgleich rechnet er neu
- **Ticket-Diagramm:** verdiente Tickets pro Tag für 1 bis 7 Tage, als Widget und für OBS
- **Slumber Hotel:** markiert tauschbare Items im Slumber Inventory, kaufbare Artikel bei Hostess Katrina und NPCs, bei denen ein Tausch möglich ist. Der SkyBlock Player und seine Tür („Door from the Sky“) leuchten, wenn sein Minion etwas zum Einsammeln hat, und über dem Slumber Inventory steht, ob es etwas abzuholen gibt. Farben einstellbar
- **Quests:** markiert den NPC, bei dem eine laufende Quest weitergeht (nach einem Blick ins Quest Log)
- **Boons:** Widget mit dem gesamten Multiplikator aus der Boon Collection
- **OBS-Overlay:** Ticket-Anzeige mit Fortschrittsbalken, Farben und Transparenz einstellbar
- **OBS-Alerts:** kleiner Alert beim Session-Ziel, Vollbild-Alert beim Gesamtziel, mit wählbaren oder eigenen Tönen

## Installation

1. Die `.jar` aus dem [neuesten Release](https://github.com/Chaosmax109/Hypixel-Bedwars-Slumber-Overlay/releases/latest) herunterladen.
2. Sie in den Ordner `addons` deiner LabyMod-Instanz kopieren:
   `%APPDATA%\LabyMod\instances\<Instanz>\addons`
3. Minecraft neu starten. Das Addon erscheint in den LabyMod-Einstellungen als **SlumberOverlay**.
4. Die gewünschten Widgets im Widget-Editor hinzufügen.

## OBS einrichten

Die gewünschten **Browser**-Quellen anlegen, während das Spiel läuft:

| Quelle | URL | Größe |
|---|---|---|
| Ticket-Anzeige | `http://127.0.0.1:8977/` | etwa 400 × 230 |
| Alerts | `http://127.0.0.1:8977/alerts` | volle Auflösung, z. B. 1920 × 1080 |
| Diagramm | `http://127.0.0.1:8977/history` | etwa 490 × 260 |

- Teile der Ticket-Anzeige ausblenden: `?nocap` (Limit), `?nosession` (Session), `?nogoals` (Ziele). Kombinierbar mit `&`.
- Alerts zum Platzieren dauerhaft abspielen: `/alerts?demo=session` oder `/alerts?demo=gesamt`.
- Eigene Töne: `session.mp3` und `gesamt.mp3` (auch `.ogg` oder `.wav`) in den Sound-Ordner legen und in den Einstellungen „Eigene Datei“ wählen.

Der Webserver ist nur vom eigenen PC aus erreichbar. Der Port steht in `settings.properties` im Konfigurationsordner des Addons.

## Befehle

| Befehl | Wirkung |
|---|---|
| `/slumber` | Kontostand, Ziele und OBS-Adresse anzeigen |
| `/slumber sync` | Kontostand mit Hypixel abgleichen |
| `/slumber goal session 500` | Session-Ziel setzen (`aus` entfernt es) |
| `/slumber goal bis 30k` | Session-Ziel so berechnen, dass am Ende 30.000 Tickets auf dem Konto sind |
| `/slumber goal gesamt 50k` | Gesamtziel setzen (`aus` entfernt es) |
| `/slumber alert session` / `gesamt` | Test-Alert an OBS senden |
| `/slumber set <Zahl>` | Kontostand von Hand setzen |
| `/slumber reset` | Neue Session beginnen: Tickets, Spiele und Session-Ziel auf 0 setzen |
| `/slumber verlauf` | Adresse des Ticket-Diagramms anzeigen |
| `/slumber aufnahme` | Eigenen Weg, Klicks, Menüs samt Inventar, NPCs in der Nähe und Quest-Meldungen in eine Datei auf dem eigenen PC schreiben (zur Fehlersuche), nochmal eingeben beendet es |
| `/slumber debug` | Scoreboard und Item-Texte in eine Datei schreiben |

In neueren Minecraft-Versionen schlägt die Tab-Taste die passenden Befehle und Werte vor (ab Addon-Version 2.5.0).

## Bauen

Voraussetzungen: Windows, Git Bash und ein installiertes LabyMod 4 (Snapshot). Das Skript nutzt das Java 21 und die API, die LabyMod mitbringt, und führt danach die Tests aus.

```bash
bash build.sh
```

## Gut zu wissen

- Während einer Runde zeigt Hypixel den Kontostand meist nicht an. Dann zählt das Addon über den Chat und gleicht sich in der Lobby wieder ab.
- Hypixel meldet Ausgaben nicht im Chat. Sie werden erst beim nächsten Abgleich sichtbar.
- Jeder Spielstart ist eine neue Session. Das Session-Ziel und der Wunschstand des Rechners gelten nur für die laufende Session, das Gesamtziel bleibt erhalten.
- Session-Spiele zählen nur Bed-Wars-Runden seit dem Spielstart oder dem letzten `/slumber reset`. Wer eine Runde lebend verlässt, bekommt die Niederlage erst beim Start der nächsten Runde, weil `/rejoin` noch möglich ist.
- Das Diagramm zählt nur verdiente Tickets, ab der Installation von Version 3.0.
- Der Boon-Wert erscheint, nachdem die Boon Collection einmal geöffnet wurde.
- NPC-Rahmen sind nicht durch Wände zu sehen. Türen und NPCs leuchten erst, wenn man nah genug ist, dass Hypixel ihr Schild lädt.
- Quest-Markierungen kommen aus dem Quest Log. Nach einer erledigten Quest muss es einmal geöffnet werden, damit die Markierung stimmt. Noch nicht entdeckte Quests („???“) werden nicht markiert.
- Ob der Minion des SkyBlock Players etwas hat, leitet das Addon aus gespielten Runden, dem Chat und dem Minion-Menü ab. Runden ohne das Addon bekommt es nicht mit.

## Lizenz

[MIT](LICENSE)
