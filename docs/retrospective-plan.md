# Retrospective work list

Ordered list of improvements drawn from a retrospective of another IPTV app (webOS). Only items OwnTV
was missing or weak on. Status is kept up to date here so any session (local or cloud) can pick the next step.

Rules for every step:
- Data / search / playback logic belongs in **OwnTV_Core**. Steps marked **(core)** are done there first,
  then `owntvCore` in `gradle/libs.versions.toml` is bumped after core publishes.
- User-visible text goes into core's `strings*.xml`; `verifyI18nLiterals` fails the build otherwise.
- Gate per step: `./gradlew testStandardDebugUnitTest lintStandardDebug`, plus
  `python3 tools/i18n/check_number_locale.py` and `check_text_overflow.py`; core steps also run core's tests.
- **Never run tests, benchmarks or instrumentation on the owner's TV.** Give the commands; the owner runs them.
  Never use `connectedCheck` or `CompilationMode.Partial/None/Full` on a device with real data (they wipe it).
- One focused branch + PR per step against `main`.

## Status

| # | Step | Repo | Status |
| --- | --- | --- | --- |
| 1 | Macrobenchmark (`:benchmark`, `docs/perf-baseline.md`) | app | 🟡 code done; owner runs it on a free device and records results |
| 2 | Search state model | app | ⬜ |
| 3 | Turkish / accent fold | core | ✅ branch `feature/turkish-search-fold` (commit `7e8a2a62`); needs push + PR + publish + bump |
| 4 | Cancel stale queries, Top‑K per group | core + app | ⬜ |
| 5 | Filter locked/hidden before the limit | core | ⬜ bug known |
| 6 | Seek near end ≠ completed; 0 position must not overwrite resume | app | ⬜ |
| 7 | Stable identity test (token change / refresh) | core | ⬜ |
| 8 | "Not visible" vs "deleted" | core | ⬜ |
| 9 | EPG failure backoff 5→15→60 min, early abort | core | ⬜ |
| 10 | "Next channel" on live playback error | app | ⬜ |
| 11 | Subtitle "Off" persists | core | ⬜ |
| 12 | Multi-item Continue Watching shelf on Home | app | ⬜ |
| 13 | Catalog filters (year, duration, genre, watched) | app | ⬜ |
| 14 | Watchlist (entity, migration, backup, Home shelf) | core + app | ⬜ |
| 15 | Channel editor from phone (optional, separate decision) | mobile + core | ⬜ |
| 16 | Physical device acceptance checklist (owner runs) | — | ⬜ |
| + | Kids profile: per-title allowlist (idea) | core + app | ⬜ |

## Details

1. **Macrobenchmark.** `coldStartup`, `searchLatency` (trace section `OwnTV.search`), `liveListScroll`.
   All use `CompilationMode.Ignore()`. Open gap: journeys don't pass the "Who's watching?" profile gate.
2. **Search state model** (`features/search/SearchViewModel.kt`, `SearchScreen.kt`): Idle / Preparing /
   Searching / Results / No results. Today a running search looks the same as an empty result, and a
   catalog that is not ready must not show "0 results".
3. **Fold.** Done in core: one fold (NFD, strip combining marks, `ı`→`i`) for `nameKey` and queries,
   migration refills `nameKey`. Open decision: the guide's ASCII `LIKE` fast path in `EpgDao.searchTitles`
   misses accented programme titles.
4. **Stale queries / limit.** Inside `flatMapLatest` the search must be a real suspend so the old query is
   cancelled on the CPU. Top‑K per result group with "more". Re-run step 1 afterwards.
5. **Lock before limit.** `SearchReader` applies the DB limit before dropping hidden items, so a page can
   come back short or empty. Filter locked categories / hidden items / off sources before the limit; test it.
6. **Completion.** `MovieViewModel.kt` (~891) and the series equivalent: mark completed only after the
   seek target was reached and playback advanced; a 0 position read before metadata must not overwrite resume.
7. **Stable identity (core).** Test that favourites, resume points and reminders survive a URL token change
   and a playlist refresh; fix the identity key if not.
8. **Not visible ≠ deleted (core).** Source error, lock or filter must never delete favourites, reminders or
   history. Cover with a test scenario.
9. **EPG backoff (core).** Failed guide source backs off 5 → 15 → 60 min; stop parsing early on a broken or huge body.
10. **Next channel** in the live error layer (`player/PlayerHud.kt`) beside Retry/Back; not shown for VOD.
11. **Subtitle Off (core)** must not be re-enabled by auto preference across channel change and reopen.
12. **Continue Watching shelf** (`features/home/HomeViewModel.kt`): ≤ 8 items via `historyDao`, filter
    locked/off-source/completed; keep the existing single Continue chip.
13. **Catalog filters** (`features/movies`, `features/series`): no guessing when metadata is missing; per-section persistence.
14. **Watchlist**: new Room entity + migration, included in backup, Home shelf.
15. **Phone channel editor**: explicit set commands (`favorite:true/false`), reject stale snapshots, flush before success.
16. **Device acceptance**: D-pad, Back, Stop, fast key repeat on the weakest target box; report separately from emulator.
