# Create: Airship Timetable

**English:** An addon for [Create Aeronautics: Automated Logistics](https://www.curseforge.com/minecraft/mc-mods/create-aeronautics-automated-logistics) (NeoForge 1.21.1, Create 6). It shows when your automated airships arrive at their stations:

- **Departure board:** connect a Create Display Link to an *Airship Station*, pick **Airship Departures** and point it at a Flap Display. It works like Create's train station board: name filter with `*`, column sizes, "now", minutes.
- **Chat:** `/airships` lists every automated airship with its next stops, `/airships at <station>` the next arrivals at a station, `/airships ship <name>` all upcoming stops of one ship, `/airships here` the arrivals at the nearest station.
- **Menu:** press **K** or type `/airships menu`: ships and stations with live countdowns, search, and a bell per station.
- **Arrival messages:** `/airships watch [station]` tells you in chat (with a chime) shortly before a ship arrives, for up to 10 stations; `/airships watching` lists them, `/airships unwatch [station]` stops it.
- **Create Railways Navigator (optional):** airships show up in the route search of the navigator. Needs Navigator 0.10 or newer. To change between train and airship, give the airship station the same name as the train station or put both into one Navigator station tag. Can be switched off in `config/airshiptimetable-common.toml`.

Made with AI assistance (Claude by Anthropic). Not affiliated with Create, Create Aeronautics or Automated Logistics.

---

## Deutsch

Addon für **Create Aeronautics: Automated Logistics**. Es zeigt, wann eure automatischen Luftschiffe an ihren Stationen ankommen.

### So benutzt man es

- **Anzeigetafel:** Einen Display Link an eine *Airship Station* (oder Simurail Station) setzen, als Quelle **Luftschiff-Abfahrten** wählen und mit einem Flap Display verbinden. Die Einstellungen sind dieselben wie bei Creates Bahnhofstafel (Namensfilter mit `*`, Spaltenbreiten).
- **Chat:** `/airships` zeigt alle Luftschiffe mit den nächsten Stationen, `/airships at <Station>` die nächsten Ankünfte an einer Station, `/airships ship <Name>` alle kommenden Halte eines Schiffs, `/airships here` die Ankünfte an der nächstgelegenen Station.
- **Menü:** Taste **K** oder `/airships menu`: Schiffe und Stationen mit mitlaufenden Zeiten, Suche und eine Glocke je Station.
- **Ankunfts-Meldungen:** `/airships watch [Station]` sagt dir kurz vor der Ankunft im Chat Bescheid (mit Ton), für bis zu 10 Stationen; `/airships watching` zeigt sie, `/airships unwatch [Station]` beendet das.
- **Create Railways Navigator ab 0.10 (optional):** Luftschiffe erscheinen in der Routensuche des Navigators (das „Zug-Handy“). Umsteigen zwischen Zug und Luftschiff klappt, wenn die Luftschiff-Station genauso heißt wie der Bahnhof oder beide im selben Navigator-Stations-Tag sind. Abschaltbar in `config/airshiptimetable-common.toml` (`navigator.enabled`). Mit `navigator.useLearnedStays` (Standard aus) plant die Suche auch hinter Fracht- und Redstone-Halten weiter, mit den gelernten Zeiten als Schätzung.

### Navigator-Einbindung im Detail

- Jedes Luftschiff wird als Fahrt in den Fahrplan-Index der Routensuche eingetragen. Die Suche findet dann beliebige Kombinationen aus Zug und Luftschiff, mit Umstiegen.
- Navigator 0.9.x wird nicht unterstützt (dort kennt die Suche nur echte Züge); mit 0.9.x bleibt die Einbindung einfach aus.
- Nur Zeiten, die sicher berechnet werden können, kommen in die Suche: Eine Station mit Fracht-, Redstone- oder Uhrzeit-Bedingung ist die letzte, an der man noch aussteigen kann.
- Blacklists des Navigators gelten auch hier: Ein Luftschiff, dessen Name auf der Zug-Blacklist steht, fehlt in der Suche; an einer Station auf der Stations-Blacklist kann man nicht ein- oder aussteigen. Luftschiff-Stationen schlägt die Eingabe nicht automatisch vor, den Namen einfach eintippen.
- Für Luftschiffe gibt es im Navigator keine Live-Verspätungen; die Zeiten sind die beim Suchen berechneten.
- Der Navigator hat dafür keine Schnittstelle, das Addon greift per Mixin in seine Interna ein (`src/crn10`). Passt eine Navigator-Version nicht, schaltet sich nur die Einbindung mit einer Warnung im Log ab.

### Wie die Restzeit berechnet wird

- Automated Logistics fliegt eine aufgezeichnete Route so schnell ab, wie sie aufgezeichnet wurde. Die Flugzeit einer Strecke ist deshalb die Dauer der Aufnahme.
- Wo das Schiff gerade ist, liest das Addon aus seiner Position: der nächstgelegene Punkt der Aufnahme sagt, wie weit es schon ist.
- Feste Wartezeiten an Stationen werden mitgerechnet. Bei Fracht-, Redstone- oder Uhrzeit-Bedingungen ist die Dauer unbekannt, dann merkt sich das Addon, wie lange das Schiff dort wirklich stand, und zeigt „in etwa …“. Beim ersten Besuch heißt es „frühestens in …“.
- Warteschlangen an Docks sind nicht vorhersehbar.

### Kompatibilität

- Minecraft 1.21.1, NeoForge ab 21.1.219, Create ab 6.0.0, Automated Logistics ab 0.5.2 (gebaut gegen 0.6.2, die CI prüft zusätzlich 0.5.2, 0.6.0 und 0.7.0).
- Optional Create Railways Navigator ab 0.10 (gebaut gegen 0.10.1-beta).
- Automated Logistics hat keine offizielle Schnittstelle. Alles, was das Addon von dort liest, steht in `aal/AalBridge.java`. Passt eine neue Version nicht mehr, schaltet sich das Addon mit einer Warnung im Log ab, statt den Server abstürzen zu lassen.

### Bauen

- `./gradlew build` baut die JAR nach `build/libs/` und führt die Unit-Tests aus.

### Lizenz

MIT, siehe `LICENSE`. Mit KI-Unterstützung entwickelt.
