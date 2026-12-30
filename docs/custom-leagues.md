# Custom sports leagues and feeds

Settings → Sports → **Custom leagues** lets each profile add leagues (for example Algerian
**Ligue 1 Mobilis**, **Coupe d'Algérie**, or any competition ESPN does not carry), override
built-in definitions, and import/export catalogues as JSON. Definitions live in the profile's
`SportsConfig`, so they travel in backups and local sync.

Built-in Algerian coverage ships in OwnTV_Core's `SportsCatalog`: **Ligue 1 Mobilis** uses
TheSportsDB (league id `4753`) for fixtures, results, table and clubs; **Coupe d'Algérie** and
**Supercoupe d'Algérie** ship with Arabic/French aliases and can be pointed at a custom JSON feed
by adding an override with the same key (`soccer/dz.cup`, `soccer/dz.super_cup`).

The custom JSON feed schema, league definition format and ready-to-edit Algerian examples live in
OwnTV_Core's `extras/sports/`:

- `extras/sports/README.md` — schema and field reference
- `extras/sports/algeria-catalogue.json` — Coupe d'Algérie / Supercoupe override catalogue
- `extras/sports/algeria-coupe-feed.example.json` — example fixture feed

## Fixtures sources

- **ESPN** — uses the league key/slug as ESPN's slug, e.g. `eng.1`.
- **TheSportsDB** — numeric TheSportsDB league id, e.g. `4753` for Algerian Ligue 1 Mobilis.
- **Custom JSON feed** — `https://` URL returning `{"matches":[...],"standings":[...],"teams":[...]}`.
- **None** — guide/channel matching only, no fixture fetch.

Aliases include Arabic/French spellings and are matched by `CompetitionNames`/`TeamNames`
(including Arabic letter folding and built-in Algerian club aliases such as CR Belouizdad /
شباب بلوزداد, USM Alger / اتحاد الجزائر, MC Alger / مولودية الجزائر) for guide and likely-channel
matching.

## Channel search window (#443)

Settings → Sports → Watching → **Channel search window** sets how long before kick-off (and after
full time) **Find channels** is available: 30 minutes (default), 1 hour, 3 hours, 6 hours, 24 hours
or Any time. Live, postponed and cancelled matches keep their existing behaviour.
