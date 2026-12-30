# Changelog

## [0.7.0] - 2026-12-30

- New timetable menu in the look of Create: key **K** (can be changed in the controls) or `/airships menu`.
- Tab "Ships": every ship with its next station and a live countdown; click it to see all stops.
- Tab "Stations": the nearest station first and already open; click the bell for arrival messages.
- Search field, and a click on a stop jumps to that station (or from a station to the ship).
- Needs the mod on client and server, as before.

## [0.6.0] - 2026-12-28

- The "Airship Departures" board can now also be picked on the Simurail Station of Automated Logistics (0.6.0 or newer).
- `/airships watch` can watch up to 10 stations; `/airships watching` lists them, `/airships unwatch <station>` removes one. Stations watched in 0.5.0 are kept.
- Arrival messages come with a short chime (`watch.sound`).
- New option `navigator.useLearnedStays` (default off): the route search also rides past cargo and redstone stops, using learned stay times.
- Station names in `/airships` are clickable and show the arrivals there.
- Fixed: of two ships with the same name, only one was announced.
- Tested with Create Railways Navigator 0.10.2-beta.

## [0.5.0] - 2026-12-23

- Stops with cargo, redstone and similar conditions now get an estimate: the timetable remembers how long each ship really stayed there (median of the last 5 visits) and shows "in about ...". The first visit after installing still shows "earliest in ...". Kept in the world save.
- New: `/airships here` shows the next arrivals at the nearest station.
- New: `/airships watch [station]` tells you in chat shortly before an airship arrives, `/airships unwatch` stops it. Lead time: `watch.leadSeconds` (default 30).
- Paused ships are marked, their times count as "earliest", and they are left out of the Navigator route search.
- Times keep counting down between two refreshes, also with a high `timetable.refreshSeconds`.
- Automated Logistics 0.5.2 and newer is accepted now; the CI self test covers 0.5.2, 0.6.0, 0.6.2 and 0.7.0.

## [0.4.0] - 2026-12-21

- New command `/airships ship <name>`: all upcoming stops of one ship, with name suggestions.
- New config options in `config/airshiptimetable-common.toml`: `timetable.refreshSeconds` (1 to 30, default 1; higher saves server time with many ships), `display.scheduleTitleAsDestination` (default on) and `command.shownStops` (1 to 10, default 4).

## [0.3.0] - 2026-12-21

- Arrival times no longer jump on routes that cross themselves or fly out and back along the same path: the ship's progress is only searched forward from the last detected point.
- `/airships at <station>` now suggests the station names of all running ships.
- Leaving a world in single player resets the timetable state, including a switched-off integration, so the next world starts clean.
- The CI self test now starts a real server with Railways Navigator 0.10.0 and 0.10.1-beta together with Automated Logistics 0.6.2 and 0.7.0, and checks that the Automated Logistics bridge still matches.

## [0.2.0] - unreleased

- Made with AI assistance.
- Optional support for Create Railways Navigator 0.10 or newer: automated airships show up in the navigator's route search, also combined with trains. Airship and train stations with the same name or in the same Navigator station tag count as one stop for changing.
- The Navigator's station tags and blacklists also apply to airships: a blacklisted ship name is left out, a blacklisted station can't be used to get on or off.
- Only exactly predictable times are used for route search; stops with cargo, redstone or time-of-day conditions end a ride.
- New config `config/airshiptimetable-common.toml`, option `navigator.enabled` (default on).

## [0.1.0] - unreleased

- First version, made with AI assistance.
- Display Link source "Airship Departures" on the Airship Station of Create Aeronautics: Automated Logistics: a Create-style departure board with arrival times.
- `/airships` lists all automated airships with their next stops, `/airships at <station>` the next arrivals at a station.
- Arrival times come from the recorded flight time of each route plus timed stays at stations.
