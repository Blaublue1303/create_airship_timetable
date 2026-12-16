# Changelog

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
