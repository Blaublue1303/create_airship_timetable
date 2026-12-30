# Changelog

## [0.3.0] - 2026-12-30

This mod was made with AI assistance (Claude by Anthropic).

- New timetable menu in the look of Create (key K or `/airships menu`): ships and stations with live countdowns, all stops per ship, search, and a bell per station for arrival messages.
- Arrival messages in chat with a chime: `/airships watch [station]` (up to 10 stations), `/airships watching`, `/airships unwatch`.
- New commands `/airships here` (nearest station) and `/airships ship <name>`; station names in chat are clickable.
- Cargo and redstone stops get an estimate ("in about ...") learned from earlier visits.
- The "Airship Departures" board also works on the Simurail Station.
- Paused ships are marked and left out of the Navigator route search.
- Arrival times no longer jump on routes that cross themselves, and keep counting down between refreshes.
- New config options: refresh interval, shown stops, destination column, message lead time and sound, `navigator.useLearnedStays`.
- Works with Automated Logistics 0.5.2 to 0.7.0 and Create Railways Navigator 0.10 to 0.10.2.
- Players and server both need this version.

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
