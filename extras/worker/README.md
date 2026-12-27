# OwnTV Cloudflare Workers — self-host reference

OwnTV asks TMDB directly. If the network cannot reach TMDB, OwnTV uses its relay.
Only requests through that relay count towards the daily TMDB allowance. Each Cloudflare
Worker keeps its own key as a server-side secret and caches responses.

**What this folder is:** a complete, working, self-contained copy of each Worker so that
**anyone can run their own free copy** — no programming needed. Copy the `index.js`, paste it
into Cloudflare, add your own API key as a secret, and point OwnTV at it.

| Folder | Worker | Secret you provide | Guide |
|---|---|---|---|
| [`tmdb/`](tmdb/) | TMDB metadata relay | `TMDB_KEY` | [`tmdb/README.md`](tmdb/README.md) |
| [`opensub/`](opensub/) | OpenSubtitles proxy (subtitle search/download) | `OPENSUB_API_KEY` | [`opensub/README.md`](opensub/README.md) |

Each folder is a self-contained Worker: `index.js` (the whole server), `wrangler.toml` (CLI deploy
config), and a `README.md` with browser and `wrangler` deploy steps.

## Note on the public deployment

OwnTV uses the public Workers for OpenSubtitles and as a fallback for TMDB. They run this
same proxy logic plus additional abuse-protection (request budgets and client checks) which is
deliberately **not** published — publishing it would only help someone work around it. None of
that is needed for a personal copy: your own Worker serves only your own devices, and Cloudflare's
free plan is far more capacity than one household can use.

If you self-host, you get the full feature set. The only thing you don't get is a copy of the
maintainer's rate limiting, which you have no use for anyway.
