# Create: Airship Timetable

**English:** An addon for [Create Aeronautics: Automated Logistics](https://www.curseforge.com/minecraft/mc-mods/create-aeronautics-automated-logistics) (NeoForge 1.21.1, Create 6). It shows when your automated airships arrive at their stations:

- **Departure board:** connect a Create Display Link to an *Airship Station*, pick **Airship Departures** and point it at a Flap Display. It works like Create's train station board: name filter with `*`, column sizes, "now", minutes.
- **Chat:** `/airships` lists every automated airship with its next stops, `/airships at <station>` the next arrivals at a station.

Made with AI assistance (Claude by Anthropic). Not affiliated with Create, Create Aeronautics or Automated Logistics.

---

## Deutsch

Addon für **Create Aeronautics: Automated Logistics**. Es zeigt, wann eure automatischen Luftschiffe an ihren Stationen ankommen.

### So benutzt man es

- **Anzeigetafel:** Einen Display Link an eine *Airship Station* setzen, als Quelle **Luftschiff-Abfahrten** wählen und mit einem Flap Display verbinden. Die Einstellungen sind dieselben wie bei Creates Bahnhofstafel (Namensfilter mit `*`, Spaltenbreiten).
- **Chat:** `/airships` zeigt alle Luftschiffe mit den nächsten Stationen, `/airships at <Station>` die nächsten Ankünfte an einer Station.

### Wie die Restzeit berechnet wird

- Automated Logistics fliegt eine aufgezeichnete Route so schnell ab, wie sie aufgezeichnet wurde. Die Flugzeit einer Strecke ist deshalb die Dauer der Aufnahme.
- Wo das Schiff gerade ist, liest das Addon aus seiner Position: der nächstgelegene Punkt der Aufnahme sagt, wie weit es schon ist.
- Feste Wartezeiten an Stationen werden mitgerechnet. Bei Fracht-, Redstone- oder Uhrzeit-Bedingungen ist die Dauer unbekannt, dann heißt es „frühestens in …“.
- Warteschlangen an Docks sind nicht vorhersehbar.

### Kompatibilität

- Minecraft 1.21.1, NeoForge ab 21.1.219, Create ab 6.0.0, Automated Logistics ab 0.6.0 (gebaut gegen 0.6.2, die CI prüft zusätzlich 0.7.0).
- Automated Logistics hat keine offizielle Schnittstelle. Alles, was das Addon von dort liest, steht in `aal/AalBridge.java`. Passt eine neue Version nicht mehr, schaltet sich das Addon mit einer Warnung im Log ab, statt den Server abstürzen zu lassen.

### Bauen

- `./gradlew build` baut die JAR nach `build/libs/` und führt die Unit-Tests aus.

### Lizenz

MIT, siehe `LICENSE`. Mit KI-Unterstützung entwickelt.
