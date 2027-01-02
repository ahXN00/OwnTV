# OwnTV — Changelog

> Release notes: two parts per version — New features and Fixes. This file feeds the GitHub release body and the in-app update dialog.
>
> **Rule: one line per commit — its subject as a bolded title and its hash, no descriptions.** Only
> commits users notice are listed (no library updates, lint, docs or changelog commits); a change made
> in the core library links its core commit. Each version ends with **Closed:** (this repository's own
> issues and pull requests) and **Thanks:** (community contributors), each left out when empty. The
> detail is in the commit itself. Sections before v5.2.2 keep their old form.

## v5.3.1 — unreleased

### ✨ New features
- **Hide titles and channels from Home with a long press** `e2e88806`
- **Hidden from Home: a count in Settings, and back after watching** `24b55518` `ahXN00/OwnTV_Core@0a23591f`
- **Let Search be hidden from the navigation menu** `53a07ba7`
- **The recording pill shows how much video is saved** `b092c775` `ahXN00/OwnTV_Core@f5891c67`

### 🐛 Fixes
- **Show the series name in Watch Next episodes** `ahXN00/OwnTV_Core@2e40d7b8`
- **Update check and go back no longer fail once on a connection GitHub has closed** `ahXN00/OwnTV_Core@3b853658`

**Closed:** PRs #455, #456
**Thanks:** @LinconEduardo

## v5.3.0 — 2027-01-01

### ✨ New features
- **Voice search works from the search boxes and can listen without leaving OwnTV** `76fd8133`
- **Settings: reset saved track choices, and one subtitle size for both players** `a50e3939`
- **Saved audio and subtitle choices can be counted and reset** `ahXN00/OwnTV_Core@f91ce3d9`
- **Sports: the match page opens on "Watch on <channel>" or "Find channels"** `c25fa22a` `ahXN00/OwnTV_Core@719f4d47`
- **Recordings show the details of their programme** `dc18f80c` `ahXN00/OwnTV_Core@71253840`
- **Film and series details come straight from TMDB, no longer through OwnTV's server** `ahXN00/OwnTV_Core@96a90155`
- **Settings show whether TMDB is asked directly, and a daily limit only when there is one** `8c54cbc5`
- **Home rows for TMDB's popular, top rated and new titles** `0c049c92` `ahXN00/OwnTV_Core@0d2596f1`
- **Teletext subtitles are named in the subtitle list** `fd541d5a` `ahXN00/OwnTV_Core@51142653`
- **The player says how far a live channel is behind and offers "Go live"** `2cfd906d` `ahXN00/OwnTV_Core@07daad19`
- **A channel's programmes open from the channel list in the player** `1438bf95`
- **Playlists can be moved up and down** `87bd1866` `ahXN00/OwnTV_Core@31f86fe9`
- **A category of your own can follow whole provider folders** `3af69ee0` `ahXN00/OwnTV_Core@31f86fe9`
- **Go back to the previous version, and a way out when OwnTV does not start** `21a593a3` `ahXN00/OwnTV_Core@b743a4d8`
- **Popular, top rated and new titles are on Home by default** `ahXN00/OwnTV_Core@27d23f8e`
- **Settings: add a league from ESPN, and choose how early Find channels works** `0e924df6` `ahXN00/OwnTV_Core@ad839e74`
- **Hebrew is a shipped language** `ahXN00/OwnTV_Core@e1af7725`
- **The exported error log says why the app was closed** `ahXN00/OwnTV_Core@a341ba2b`
- **Now Trending and the other TMDB rows load fresh when TMDB is asked directly** `ahXN00/OwnTV_Core@378ae190`

### 🐛 Fixes
- **In right-to-left languages the remote arrows follow the menus and their hints** `034df1c9`
- **Multiview starts the same channels again after Home and reconnects each tile** `dfeb4727` `ahXN00/OwnTV_Core@033a36df`
- **Watch from start follows the player choice and hidden channels stay out of the guide** `0c19de11` `ahXN00/OwnTV_Core@4d551e4c`
- **Programme reminders reach every screen and wait while you enter a PIN** `134ce898`
- **A series plays into the next season and keeps the right episode in history** `1fca8ebc` `ahXN00/OwnTV_Core@e3497a97`
- **Setup keeps its buttons on short screens and shows only the zoom levels that fit** `16598c91`
- **A full drive leaves a playable recording and a failed refresh still shows the guide counts** `18f6dbc9` `ahXN00/OwnTV_Core@e4ffa3cc`
- **First setup can take the profile and its PIN from another device** `ahXN00/OwnTV_Core@ba914408`
- **Playlist addresses hide the login even in the short form of an M3U link** `ahXN00/OwnTV_Core@d1ed8d91`
- **Settings: "Check certificates on mpv" explains what it does** `2270ff4f`
- **The subtitle preview ends a line that does not fit with dots** `54b04513`
- **EPG sources keep showing the stored guide while it refreshes** `d3389147`
- **Typing a channel number works with channel numbers hidden** `fe37d049`
- **A paused film no longer overwrites the place you reached on another device** `90305e10` `ahXN00/OwnTV_Core@8a5e19f4`
- **A guide download that breaks off says so in the app's own words** `ahXN00/OwnTV_Core@90432bf8`
- **The question before deleting a playlist says that its favorites and history go too** `ahXN00/OwnTV_Core@eb48e54f`
- **Settings help says what the app really does, in every language** `ahXN00/OwnTV_Core@4561279f`
- **A guide that stops before its first programme is loaded again instead of counting as done** `ahXN00/OwnTV_Core@3a5a2102`
- **A guide address restored without its login says so instead of being asked for** `ahXN00/OwnTV_Core@9c2d648c`
- **A guide refresh no longer loses programmes when the server answers badly** `ahXN00/OwnTV_Core@89cf6fad`
- **Showing channel numbers and typing them are two separate choices** `ahXN00/OwnTV_Core@70d98ec3`
- **Audio sync, pre-buffer and hardware decoding changed while something plays do the right thing** `ahXN00/OwnTV_Core@8ac47be8`
- **Deleting a playlist also removes its favourites and history, and unused subtitles are cleaned up** `ahXN00/OwnTV_Core@393f036f`
- **A backup without a password no longer holds your playlist login** `ahXN00/OwnTV_Core@43fb3d41`
- **A download folder that cannot be used is said at once** `872bd846`
- **The picture comes at once after a 4K channel changes its place on the screen** `8281acfd`
- **Retry tunes a channel again as a whole, Pause works while something loads, and Next on a media card changes the channel** `90366f87`
- **Pause while a film starts on ExoPlayer is kept, and Play during a zap leaves the old channel alone** `ahXN00/OwnTV_Core@9f62b8ae`
- **An interrupted recording keeps the time it ended** `ahXN00/OwnTV_Core@4c103de1`
- **A recording in a picked folder is named after what is inside it** `ahXN00/OwnTV_Core@cf75b066`
- **4K channels with Dolby 5.1 no longer play too slowly when the app decodes the sound** `ahXN00/OwnTV_Core@2a367c2e`
- **A live channel on mpv comes back by itself after a longer connection loss** `ahXN00/OwnTV_Core@22077ac5`
- **Pause pressed while a catch-up programme's address is fetched is kept** `ahXN00/OwnTV_Core@4c53686e`
- **A 4K channel that stutters after going back to full screen recovers** `ahXN00/OwnTV_Core@ac6a8b81`
- **Next on a headset or media card changes the live channel, and Play/Pause buttons show Pause while loading** `ahXN00/OwnTV_Core@9ae3ca07`
- **Pause pressed while a live channel is still opening is kept** `ahXN00/OwnTV_Core@cb1cdfe8`
- **A stopped recording frees its channel at once, and an interrupted one on a server is kept** `ahXN00/OwnTV_Core@498ecb1d`
- **DASH channels are recorded without holes, and a picture and sound pair is never lost** `ahXN00/OwnTV_Core@21700551`
- **Timers follow a moved programme, downloads send the playlist's headers, and a folder is tested when picked** `ahXN00/OwnTV_Core@a7ad4d56`
- **Retry tunes a live channel again as a whole, and Pause works while a channel or film still loads** `ahXN00/OwnTV_Core@969411e6`
- **Recordings and rewind read HLS the same way, and recordings survive drops, FAT32 drives and separate sound** `ahXN00/OwnTV_Core@b8296557`
- **Pause and rewind live: a channel opened twice at once shares one connection** `ahXN00/OwnTV_Core@0aaa950b`
- **ExoPlayer live: volume, tracks and quality survive every restart, slow servers get time, one sound repair per channel** `ahXN00/OwnTV_Core@c3a3abd1`
- **Rewind of a live channel goes on for streams that never flag their keyframes** `ahXN00/OwnTV_Core@adee1713`
- **A radio channel opened from the muted preview plays at once** `ahXN00/OwnTV_Core@64b7554c`
- **Sound only stays on when a channel moves to the other engine by itself** `ahXN00/OwnTV_Core@f671e42d`
- **mpv, films and engine switches: surface, speed, pause and place stay right; playlist links, RTSP and Dolby Vision 7 play** `ahXN00/OwnTV_Core@fba2f47d`
- **A rewind after a break in the stream shows how far behind live it really is** `ahXN00/OwnTV_Core@09f657b5`
- **A recording to a Windows share survives a short loss of the network** `ahXN00/OwnTV_Core@da282dd9`
- **A recording opens in the external player when Live TV uses one** `079c16e4` `ahXN00/OwnTV_Core@f31b19c6`
- **In right-to-left languages the guide's time line and subtitle corners are on the right side** `78aba145`
- **Subtitles and the OpenSubtitles account follow the film and the profile** `58bc91a2` `ahXN00/OwnTV_Core@257b930f`
- **A playlist test that was dismissed no longer answers the next one** `8c8ca967`
- **Two recordings of one name keep their files in order on every system** `ahXN00/OwnTV_Core@4c65155d`
- **A guide that never writes its closing tag is loaded once, not twice** `ahXN00/OwnTV_Core@44792322`
- **A restore never gives data to the wrong profile, guide or subtitle** `ahXN00/OwnTV_Core@5063ded9`
- **Leaving a screen stops its download at once** `ahXN00/OwnTV_Core@fa2b46dc`
- **A manual recording keeps its times when the clocks change** `ahXN00/OwnTV_Core@9303c560`
- **Pausing a download that has just finished no longer marks it as paused** `ahXN00/OwnTV_Core@5a736c62`
- **"New in cinemas and on TV" no longer repeats the titles of Popular** `ahXN00/OwnTV_Core@d2980079`
- **Smoother D-pad in Live TV, Movies and Series** `ef907ee8`
- **Record from catch-up again after a failed recording, and the preview makes room for a recording** `75bb6685` `ahXN00/OwnTV_Core@0db078df`
- **Recordings: late DASH pieces, archives cut short, later joins, a file clock that starts at zero** `ahXN00/OwnTV_Core@003a3287`
- **A lost connection is named as one, and a channel that stands still comes back by itself** `ahXN00/OwnTV_Core@863988c1`
- **A recording gets the only connection, and waiting for a channel shows the loading ring** `ahXN00/OwnTV_Core@8709fbe0`
- **A channel blocked by a recording says so instead of "Couldn't play this channel"** `ahXN00/OwnTV_Core@e7f845ea`
- **A 4K channel that keeps stuttering after full screen gets a new decoder** `ahXN00/OwnTV_Core@f0cce935`
- **Auto-match asks first when two channel names differ by a word** `ahXN00/OwnTV_Core@e4cbee41`
- **A Stalker portal whose redirect lacks its last slash connects** `ahXN00/OwnTV_Core@c9fbeb7c`
- **The title under the selected poster on Home is no longer cut off** `deb5fe94`
- **Home keeps a row's heading in view on the way up** `0429e073`
- **Player and Live TV menus have focus as soon as they open** `975954f8`
- **Audio only keeps the guide of its own channel while you browse** `7dfa5017`
- **Back returns to the row or title you came from** `fbcc1ab1`
- **Right-to-left languages: back arrow, guide marks and the language count** `75d0995a`
- **Restoring a part of a backup says when a profile was left out** `6381573e` `ahXN00/OwnTV_Core@af900a18`
- **Files shows a loading sign while a server is asked** `f9db4f9d`
- **Rewind goes on smoothly across a piece the provider left out** `ahXN00/OwnTV_Core@6c1769e9`
- **Sport on your channels now leaves out talk shows and entries without a title** `ahXN00/OwnTV_Core@595ba324`
- **New in cinemas and on TV refreshes again when many titles match** `ahXN00/OwnTV_Core@8016d72c`
- **A guide row keeps its next programmes when the provider does not answer** `ahXN00/OwnTV_Core@8a0ec3a9`
- **Retrying a recording keeps the picture and sound it already has** `ahXN00/OwnTV_Core@af2bb833`
- **A series timer takes over a changed title and description** `ahXN00/OwnTV_Core@224a50cc`
- **Multiview gives a tile's connection back before it asks for a new one** `ahXN00/OwnTV_Core@aed0fb2e`
- **Going back survives a power cut between its two file renames** `ahXN00/OwnTV_Core@ff5f2618`
- **The Kurdish translation is complete** `ahXN00/OwnTV_Core@44646de6`
- **The low zoom warning no longer names a key, and Arabic texts name the right side** `ahXN00/OwnTV_Core@d077e489`
- **Closing a player menu goes back to the button it was opened from** `7f695940`
- **A channel opened from Home names its list History or Favorites** `45dff756`
- **Guide rows keep finished programmes when the provider sends only coming ones** `ahXN00/OwnTV_Core@b0676533`
- **Retry on a recording its server could not take keeps what was recorded** `ahXN00/OwnTV_Core@0ec23075`

**Closed:** issues #395, #396, #405, #428, #429, #433, #434, #435, #436, #440, #443, #447, #449, #451, #452 · PRs #430, #431, #437, #439, #450

**Thanks:** @FarisZR, @LinconEduardo, @Claniel, @AuthenticSm1les

## v5.2.3 — 2026-12-18

**Database v58**

### ✨ New features
- **Free frame timing setting and correct Video player section counts** `7533cbca`
- **Phase 2: one SMB connection per file, "file no longer on the server", Free frame timing, mpv surface checks** `ahXN00/OwnTV_Core@eeb4f6d0`
- **WebDAV and SMB servers in Add source, server downloads in Downloads** `c6b7b0f4`
- **SMB and WebDAV servers for Files, downloads and recordings; mpv engine hardening** `ahXN00/OwnTV_Core@8f34186f`
- **Local files, Jellyfin and WebDAV: Files section, music player, server downloads** `ahXN00/OwnTV_Core@8ddf95c3`
- **Watch history per section: Live TV, Movies and Series switches** `ahXN00/OwnTV_Core@390a01d2`
- **Save watch history and Allow downloads move to Settings > Watching & recording** `3fc1ff07`
- **Skip button "First 30 seconds"; "Rotate screen" string for the phone player** `ahXN00/OwnTV_Core@6a8b828b`
- **Let a profile turn off watch history** `546cc490`
- **Skip intro, recap, end credits and preview from TheIntroDB (core-1.0.73)** `ahXN00/OwnTV_Core@283e783b`
- **Force 20:9, Re-sync first, Delete for custom categories, popup keyboard** `d32a0afa`
- **Episodes keep the provider's own picture (database v57)** `ahXN00/OwnTV_Core@5a131a04`
- **Downloads opens on Recordings** `b7689e0b`
- **"Prefer HLS for catch-up" on M3U playlists; changelog for the Archive, Flussonic and guide matches** `c93694d9`
- **Catch-up: an Archive page with the channel's past days and their programmes** `ebb8c129`
- **Catch-up on Flussonic: play a finished programme from its VOD playlist** `ahXN00/OwnTV_Core@7d7dedb1`
- **Support D-pad OK long press and Menu key on Home Trending posters for Android TV** `cdebd75b`
- **Unicode search and A-Z, per-profile sizes and searches, subtitles from a folder, migration screen** `ahXN00/OwnTV_Core@0d6d95ef`
- **Add Player Dpad Up/Down button configuration setting and PlayerHud handler** `b444ba0c`
- **Prefer HLS for catch-up, college sports, standings per sport, voice search, Ukrainian and Central Kurdish** `52276249`
- **Catch-up decoding, Prefer HLS for catch-up, college sports, standings per sport, full Central Kurdish** `ahXN00/OwnTV_Core@66296747`
- **Add Ukrainian (99.9% translated)** `ahXN00/OwnTV_Core@4045bcd1`
- **Add Central Kurdish (99.9% translated)** `ahXN00/OwnTV_Core@f9726310`
- **TV Guide keeps its category, CH+/CH- paging in programme and catch-up lists, stepper taps, Sports header, fixed sort on Favorites/History** `ef5d007e`
- **Prefer SDR on mpv; HEVC and catch-up timing measured** `ahXN00/OwnTV_Core@47555fe6`
- **TV Guide: keep the category you left, and keep its list while you watch** `5467513f`

### 🐛 Fixes
- **The error screen names the player that failed** `ahXN00/OwnTV_Core@297c64e0`
- **Auto frame rate: 25 fps plays at 50 Hz and 30 fps at 60 Hz when the TV offers both** `98647f3a`
- **Fix the upgrade from database v7 or older ("no such column: nameKey")** `ahXN00/OwnTV_Core@4a95cbec`
- **Phase 1: offline-server choice, film details, Retry and Guide filter fixes** `1ceb301c`
- **Phase 1: servers, recordings, film details, guide ids, Sports and setup fixes** `ahXN00/OwnTV_Core@2a814502`
- **Metadata: keep hyphenated upper-case titles, strip en-dash and no-break-space prefixes** `ahXN00/OwnTV_Core@5eaaf42d`
- **Explain SDR, custom DNS and tunneled audio timing in every packaged language** `ahXN00/OwnTV_Core@0ae273d6`
- **Wait for local engine release before handing live playback to another device** `ahXN00/OwnTV_Core@a88d8493`
- **Respect channel number visibility in the glass preview of recent channels** `220cbfff`
- **Hide numbers on zap cards, Sports, channel plates and the startup picker** `50727e0f`
- **Scope saved zoom and volume resets to the active profile and clarify shared audio sync** `ahXN00/OwnTV_Core@3702a6fc`
- **Show saved audio delay when hardware tunneling prevents adjustment** `363d5119`
- **Metadata: fall back to English overview from TMDB translations** `ahXN00/OwnTV_Core@2fb81d12`
- **Metadata: strip hyphenated colon/pipe prefixes in TitleNormalizer** `ahXN00/OwnTV_Core@a766073f`
- **Live TV: All channels rule, rail after a playlist switch, Multiview tune** `59df711c`
- **Live TV, timeshift and DRM fixes; All channels rule; XZ guides** `ahXN00/OwnTV_Core@b251de18`
- **Open the LAN auto-sync listener while a VPN is the default network** `ahXN00/OwnTV_Core@43145ff9`
- **Hide channel numbers in the TV Guide when "Channel numbers" is off** `32c2bf6a`
- **Player HUD: the info line stays on one line** `437bc4fd`
- **Continue chip: skip history of deleted items; i18n literal records** `ahXN00/OwnTV_Core@2afea28f`
- **Pause and rewind: decrypt AES-128 HLS as it is saved** `ahXN00/OwnTV_Core@bef4f93c`
- **Catch-up keeps its programme's length on the scrub bar** `ahXN00/OwnTV_Core@0453d0aa`
- **Catch-up opens on the direct hardware path; software is learned per channel** `ahXN00/OwnTV_Core@e4a4f456`
- **Surround failsafe: a deinterlaced stream is not a runaway** `ahXN00/OwnTV_Core@0e20420b`
- **Live TV: the now/next card and the rows follow the clock** `3e8e7806`
- **Stalker: send the episode number with a film-catalogue episode's file** `ahXN00/OwnTV_Core@24fff114`
- **Live TV: a cached now/next is not used once its programme has ended** `ahXN00/OwnTV_Core@fdd73589`
- **Close the player when a film cannot open; changelog for the Stalker film fixes** `926b83bc`
- **Stalker: link only a film's own file, by its file id; ask again on 429; sync waits on Retry-After 0** `ahXN00/OwnTV_Core@c5d761e5`
- **Stalker: ask again when the portal throttles the request that starts playback** `ahXN00/OwnTV_Core@28159eab`
- **Stalker: link a film or episode by its file id, not the file's storage URL** `ahXN00/OwnTV_Core@31cd80f5`
- **Channel list refresh, Move ◀▶, Live next width, allowances, shortcuts, notices** `9b9402a7`
- **Stalker film files, Kodi drm lines, shortcut actions, sync and update fixes** `ahXN00/OwnTV_Core@59307b71`
- **Category locks survive a Merge restore and local sync; Force 20:9 zoom** `ahXN00/OwnTV_Core@2f5ff536`
- **Guide: the "ids don't match" notice says how to fix it** `ahXN00/OwnTV_Core@df645a0f`
- **Sports: the floating menu no longer opens over a match or team page** `f8a60167`
- **Home: Keep watching focus follows what was just watched** `f4c90090`
- **Rail: Search keeps focus on the rail like every other section** `9d0bb9a5`
- **Catch-up: mpv → ExoPlayer switch restarts the archive at its beginning** `ahXN00/OwnTV_Core@d3f4cf68`
- **Archive only when the guide has programmes in its days; Match EPG: Right reaches the buttons** `a8b27921`
- **Catch-up guide fill for stale feeds; ExoPlayer's no-frame rescue no longer moves mpv to software** `ahXN00/OwnTV_Core@f90a3104`
- **Guide matches: one core entry point; re-sync the feed when the cache cannot fill the match** `ahXN00/OwnTV_Core@03fe4221`
- **Catch-up: reopen a frame-dropping programme on the direct path; decoder in the report** `ahXN00/OwnTV_Core@8d3dea0f`
- **Playback engine tests, mpv events on the main thread, stuck-film hand-over fix** `ahXN00/OwnTV_Core@239b0634`
- **Live TV hands Home to core's tuner; Keep watching shows the newest first** `d0893e6b`
- **Live TV: app hidden on the TV, network back, mpv hand-back, provider lessons kept** `ahXN00/OwnTV_Core@9b9b4e02`
- **Playback edge fixes: tune races, timeshift cancel and replay, stale engine callbacks** `ahXN00/OwnTV_Core@458e286f`

**Closed:** issues #355, #357, #358, #359, #364, #367, #368, #373, #375, #377, #378, #384, #385, #387, #390, #393, #394, #397, #398, #400, #401, #403, #404, #408, #409, #417, #418, #420, #426 · PRs #369, #370, #379, #380, #382, #386, #389, #402, #406
**Thanks:** @Quad-Plex, @Sekator778, @Pax24fr, @imom39a, @Zokii0, @Nyx787, @g-zuzz, @usameje, @balmagaz

## v5.2.2 — 2026-11-09

### ✨ New features
- **Player title art and 4K check, "every showing" rules for the Recordings list, Fit uses the display shape** `ahXN00/OwnTV_Core@ea670292`
- **Sports: "Show likely channels" in Filter channels; docs for the name matching** `edc3434c`
- **Sports: find competitions by every name, as phrases; Xtream categories accept booleans** `ahXN00/OwnTV_Core@eb5e09de`
- **Restore asks about same-name profiles; Local sync is profile-based** `ahXN00/OwnTV_Core@c41dadca`
- **Local auto-sync that runs by itself: paired-only listener, signed requests, agreements** `ahXN00/OwnTV_Core@3c5f9981`
- **Settings lock with its own PIN, separate wrong-PIN counts, protected profiles** `ahXN00/OwnTV_Core@5744893e`
- **Long-press menus: Program details can be moved or hidden** `898449a8`
- **Program details as a full page: the channel's day, one programme open** `e7e090e7`
- **OK previews first, Program details and a two-pane channel browser** `52ac245b`
- **Live TV category memory: one restore rule, per-profile positions, Guide follows Live** `ahXN00/OwnTV_Core@38324d08`
- **Companion: edit one playlist from a browser** `ahXN00/OwnTV_Core@05574c63`
- **Player "Sources": the other versions of the channel playing, in core** `ahXN00/OwnTV_Core@09af3feb`
- **Connection limit: a measured limit sticks; per-playlist "Ignore connection limit"** `ahXN00/OwnTV_Core@053601b3`
- **Auto frame rate: separate switches for films and series, and Live TV** `ahXN00/OwnTV_Core@4c0ad46b`
- **Player: the aspect button steps through the modes; hold OK for the list** `1745a330`
- **Long-press menus show/hide, Live TV categories, downloads per profile** `ahXN00/OwnTV_Core@85592330`
- **Sports: Scores | Calendar | Leagues tabs, team pages, Calendar refresh** `01762fc8`
- **Add switches to hide Catch-up and All channels in Live TV** `5f75ab17`
- **Home: say the library is loading while a large playlist fills in** `6d291d05`
- **Home: every row shows its heading when focus enters it** `be6ed05d`
- **Profiles: show the Hold OK · Delete hint** `b675ca15`
- **Rail: widen in place instead of re-sliding when it opens** `57e09e32`
- **Guide: catch-up channels get their past days from the provider's archive** `ahXN00/OwnTV_Core@14afa93b`
- **Live: "Start of the programme" first in the player's "Go back to…"** `1608ec71`
- **Live: remember the last category reliably and share it with the TV Guide** `c79f0206`
- **Local sync: automatic passes need both devices to agree** `ahXN00/OwnTV_Core@c1e7e3e0`
- **Move auto-sync to per-paired-device settings** `ahXN00/OwnTV_Core@46041541`
- **Local sync: say which profiles and which devices an automatic pass may use** `ahXN00/OwnTV_Core@4b318444`
- **Local sync: a schedule of its own, so a paired device is synced without anyone there** `ahXN00/OwnTV_Core@f62eff2c`
- **Guide: offer Auto-match when an added guide matches no channel** `378fecc7`
- **Add Resync now to the playlist menu** `603f47ec`
- **Show the Rewind mark beside catch-up channels in the TV Guide** `b1195adf`
- **Open the guide or Live TV on the last channel at startup** `af42341a`
- **Ask for the Settings PIN on Backup, Local sync and Developer** `320219e1`
- **Add Player buttons options to Remote shortcuts** `27c895b6`
- **Add an option to ask for the PIN to open Settings** `2cdc3f1c`
- **perf(epg): derive day label from scroll, JVM-test row focus args** `f3a2b03d`
- **Size Coil memory cache to the heap and shorten crossfade** `01cb212b`
- **Search: pre-blurred 160x90 poster backdrop instead of Modifier.blur** `19690ec3`
- **perf(epg): derive guide header state, add EpgRecompositionTest** `74fae52c`
- **perf(epg): read guide scroll in draw, cursor only on selected row, hoist cache peek** `ff2b0934`
- **Add picture-in-picture when leaving the app** `6ab28476`
- **Add auto start on boot and on wake-up** `f9948460`
- **Add voice search to the Search screen** `e123fbe7`
- **Add a Menu labels choice to the Navigation settings** `ea9e082d`
- **Add a per-playlist option to clean channel names** `ahXN00/OwnTV_Core@96f803ea`
- **Number M3U channels by playlist order when none are given** `ahXN00/OwnTV_Core@77b3fb1a`
- **EPG: guide priority follows the EPG Sources order** `ahXN00/OwnTV_Core@d2a17718`
- **Lock a category behind the Customize PIN** `074ffb03`
- **Keep the preview playing while browsing categories** `1f30bb44`

### 🐛 Fixes
- **Live comes back at the live edge after the TV is switched off, or a long pause** `ahXN00/OwnTV_Core@36a6c323`
- **TV switched off and on: free and restore playback on visibility, not onStop** `9ff752ee`
- **mpv: check an early live EOF instead of guessing, reopen a playlist as .m3u8** `ahXN00/OwnTV_Core@dbb35a3c`
- **Live HLS lesson: mark a panel mixed only on proof, keep per-channel lessons** `ahXN00/OwnTV_Core@b35811dd`
- **Movies, Series and the last channel follow a profile switch without a restart** `e9c5a583`
- **Live TV: only a picked category is remembered; restore ends with the first complete list** `91c5d0bf`
- **Guide: a cut-off download fails instead of passing as the whole feed** `ahXN00/OwnTV_Core@991118af`
- **Xtream series: read every date key, so a second one cannot fail the show** `ahXN00/OwnTV_Core@51fdc1d1`
- **Player guide card: show the programme's whole slot, not only its end** `48844664`
- **Mini player: expanding returns to the channel playing, not the one browsed** `e4d9aee0`
- **Browse: a playlist switch no longer keeps the previous playlist's category** `28e2ecfe`
- **mpv: learn a redirecting panel from FFmpeg's EOF reconnect loop** `ahXN00/OwnTV_Core@feebdb44`
- **Live HLS lesson: an offline channel's 404 no longer marks the panel mixed** `ahXN00/OwnTV_Core@bb7843db`
- **Stalker: episodes from the film catalogue's tree, lazy setup and clean tabs on portals without a series section** `ahXN00/OwnTV_Core@d7bead6a`
- **Backfill: a waiting pass starts at once, and the drain resumes after playback** `ahXN00/OwnTV_Core@dae57e7e`
- **Sports: key hints for Calendar and Leagues, best record leads NBA/NFL/MLB cards** `ahXN00/OwnTV_Core@f993bc49`
- **Playback: calls pause the phone, live decoder retries, FairPlay says why** `ahXN00/OwnTV_Core@4048d4c1`
- **Stalker: gentler crawl, series in the film list, optional login; playlist counts after the backfill** `ahXN00/OwnTV_Core@052cf6de`
- **Lists: ask before deleting, moved items keep their place, guide follows Live TV** `ahXN00/OwnTV_Core@236cecaa`
- **Hold OK: guard the Favorites menu and the Sports reorder popup** `fb7a00b6`
- **Trending while a lazily-added catalogue fills in** `ahXN00/OwnTV_Core@79a14702`
- **Metadata: strip a trailing " - CAM" before the TMDB search** `ahXN00/OwnTV_Core@7642e902`
- **Backfill: keep draining after a pause** `ahXN00/OwnTV_Core@cd170e18`
- **Profiles: keep the delete confirmation open after the long press** `a3573fd8`
- **Playlists: edits go through core, renamed names in Continue, restore names playlists without a password** `2de7883a`
- **Playlists: refused logins, edits that re-sync, restore without passwords, Stalker redirects** `ahXN00/OwnTV_Core@38f30e67`
- **Start-up: no Home flash before the last channel opens** `060b38ad`
- **Live: the zap banner names the new channel; an mpv channel comes back after Home** `4462570c`
- **Settings search: say what to type instead of an empty page** `8af02427`
- **PIN doors: one wrong-PIN wait for Settings, Customize and the locks** `ee121b72`
- **Live TV: a category from another playlist falls back to All channels** `b086443b`
- **Stalker re-sync: compare channels without the per-call play_token, still store the newest one** `ahXN00/OwnTV_Core@fcf87b96`
- **Playlist menu: keep the single-playlist Home pill non-interactive; Settings: no '0 playlists' while loading** `adc0b00b`
- **Title parser: run each pattern only when the title can match it** `ahXN00/OwnTV_Core@629a28f5`
- **Catalogue: drop seven redundant indexes (DB v52)** `ahXN00/OwnTV_Core@56b74860`
- **Spinner: turn in 16 steps instead of redrawing every frame** `55678114`
- **Playlist re-sync: keep titles in provider order, so an unchanged re-sync moves nothing** `ahXN00/OwnTV_Core@6a9bbeb5`
- **TV guide sync: write batches directly, drop two redundant guide indexes (DB v50)** `ahXN00/OwnTV_Core@356e9210`
- **Setup: line up the choice cards when one has a shorter line** `5da44064`
- **Home: keep the last card of a row on screen when it has focus** `6f4225b2`
- **Tv Guide: Extend now-line to bottom.** `910359bf`
- **Xtream: encode the account in stream URLs as path segments** `ahXN00/OwnTV_Core@6d656bd1`
- **Fill legacy ${(b)FMT}/${(e)FMT} catchup placeholders** `ahXN00/OwnTV_Core@8ed4d5b8`
- **Fix update popup's What's new not scrolling with the remote** `3e3dfb57`
- **Re-sort saved M3U playlists once after the update** `ahXN00/OwnTV_Core@8c3893fc`
- **Retry the M3U download after a dropped connection** `ahXN00/OwnTV_Core@b6abd1a1`
- **M3U: file untagged entries pointing at a video file under Movies** `ahXN00/OwnTV_Core@4bb7350c`
- **Move M3U entries retagged as VOD out of Live TV** `ahXN00/OwnTV_Core@f4ead976`

**Closed:** issues #244, #250, #272, #302, #304, #307, #308, #309, #312, #313, #318, #319, #321, #322, #323, #339, #342, #343, #344, #345, #347, #349 · PRs #266, #267, #268, #270, #273, #277, #278, #279, #280, #281, #282, #283, #286, #287, #291, #294, #303, #305, #306, #314, #315, #316, #317, #324, #325, #326, #328, #329, #332, #333, #334, #337
**Thanks:** @sarmadsoomro, @Kevsosmooth, @arch-fan, @igebara, @DevenP, @Zangetsu-Sama, @Aaronnn17, @camchis, @spotandjake, @SirKitboard

## v5.2.1 — 2026-10-21

### ✨ New features
- **📺 TV Guide: OK brings a channel into the preview, OK again watches it — scrolling no longer changes the preview (#300)**
- **🎧 Audio delay for each output: HDMI, soundbar, Bluetooth, speakers, headphones**
- **🎚️ FFmpeg audio for ExoPlayer, as a switch (off by default)**
- **🌗 Prefer SDR when a stream offers both (replaces the HDR switch)**
- **💡 A hint to try MPV when a live channel keeps dropping frames**

### 🐛 Fixes
- **Live H.264 channels no longer freeze or drop frames on some TVs (#284)**
- **Auto frame rate tells 59.94, 29.97 and 23.976 from 60, 30 and 24, also for films that do not state theirs (#292)**
- **Each playlist keeps its own category order (#297)**
- **A re-sync with many custom-category items finishes, instead of locking the database (#288)**
- **Auto frame rate goes back to the normal mode when a channel has no matching one**
- **Full frame rate on mpv for H.264 above 30 fps, and after zapping from a 25 fps channel**
- **H.264 catch-up stays on hardware decoding on mpv**
- **A saved channel plays again after the TV wakes from standby**
- **TV Guide search: typing goes into the search field**
- **"Learned stream fixes" removed: catch-up no longer stays on software decoding for two weeks**
- **No sound or picture left playing under a live error screen**
- **Switching channels on mpv no longer holds up the screen**

## v5.2.0 — 2026-10-17

### ✨ New features
- **🏆 Sports: a new section with live scores, today's and tomorrow's matches, and match pages**
- **🔎 Find channels: the channels in your guide that show a match, ranked, with a preview**
- **📺 Broadcasts tab, venue and round on every match page**
- **🏷️ Pick several sports and leagues at once on the Sports page**
- **↕️ Hold OK to put your sports and leagues in your own order**
- **🏠 Sports row on Home with a LIVE mark**
- **⚙️ Settings → Sports: leagues, auto rebuild, live refresh, playlist and strict channel filters**
- **↩️ Restore a category, or the playlists shown, to the playlist default** (community PR #235 by @tvdev-android)
- **🔄 "Stream interrupted. Reconnecting…" while a live channel recovers** (community PR #237 by @tvdev-android)
- **🖼️ Title art in Home's trending banner**
- **📊 Progress bars on series posters**
- **⏩ Page jumps in the channel list while watching (CH+/CH−, long press for first/last)**
- **🎞️ Guide video preview on/off switch (Order ▾ › Show)**
- **🎨 The player's channel list, history and categories in the Stage design**
- **⭐ Favorites, Recently watched, Catch-up and All channels in the player's category list**
- **⭐ Favourite movies and series rows on Home**
- **🔎 Search finds TV programmes by title (On TV)**
- **⏰ Schedule recording… on a channel: pick the day, start and end (#2)**
- **⏹️ Stop recording from the channel's menu**
- **☀️ Light theme across the whole app (Theme: System / Dark / Light)**
- **🗓️ Auto-match EPG says when it has finished, even away from the Guide** (community PR #251 by @camchis)
- **🔐 ClearKey channels whose playlist carries the key itself play**
- **🔎 Search filter buttons: Live TV, TV Shows, Movies, Series**
- **🎞️ Software decoding above 1080p (Video player switch)**
- **⚡ Faster downloads over several connections**
- **💬 A failed download says why**
- **📺 Watch or keep downloading on a one-stream playlist**
- **🗂️ Downloads and recordings whose file is gone say "File missing"**

### 🐛 Fixes
- **↕️ Move opens straight from a category's menu and moves as many items as you like before Save**
- **🌍 Channels named "UK: …" or "IT: …" get their country and language, like "UK| …"**
- **🧹 Find channels leaves out playlist divider rows and other matches' event channels**
- **📺 Broadcasts lists one channel per row, by country**
- **🎨 Every popup, menu, form field and player control in the current design**
- **📏 Multiview tile and category menus at the same size as every other menu**
- **🖼️ Your own picture can be chosen while creating or editing any profile**
- **📺 Series no longer show "No episodes" when one episode is oddly written by the provider**
- **💬 A series the provider refused says why instead of "No episodes"**
- **📺 Live TV falls back to the other player and gives up on time again**
- **🔊 Opening a previewed channel keeps its volume; unmute returns to the level before**
- **🔈 Changing sound settings during a film no longer starts a second copy**
- **🗣️ Audio language and the episode queue survive a reload**
- **🚫 A dead film link shows its error in seconds**
- **🕒 Catch-up time zone "Automatic" uses the playlist's own zone**
- **⏪ M3U catch-up and Xtream rewind start at the right moment**
- **▶️ External player starts where you left off**
- **🏷️ Categories keep their country ("UK|") when a list mixes countries**
- **✏️ Bulk rename and ✨ Auto cleanup for categories**
- **🔁 Retry works after a live channel gives up**
- **👤 "Account already in use" says so, instead of loading forever**
- **🔍 ◀ from a search opens the categories, with or without results**
- **🌙 Home and the screensaver bring back the episode queue**
- **🔤 Hebrew and Arabic subtitles read right to left on every line (#259)**
- **🎯 ▶ into a page that is still opening no longer does nothing** (community PR #264 by @Kevsosmooth)
- **⌨️ Settings search from More opens the keyboard on the first OK**
- **▶️ External player picker offers Always again, so one player can be the default**
- **📡 Pause and rewind live TV: a channel comes back by itself after a network outage**
- **⚡ A single CH+/CH− press opens the channel without the half-second wait** (community PR #255 by @sarmadsoomro)
- **🗓️ Auto-match EPG finishes in seconds on large playlists** (community PR #252 by @camchis)
- **🎬 A longer Film buffer really holds more of a high-bitrate film** (community PR ahXN00/OwnTV_Core#31 by @sarmadsoomro)
- **⚡ Opening a channel from its preview goes straight to full screen, no black gap** (community PR #242 by @tvdev-android)
- **😴 The screensaver no longer starts when a film stops to buffer**
- **Customize no longer keeps a removed item's actions on screen**
- **🎞️ Catch-up plays on the hardware decoder and freezes on its first frame less often (#229)**
- **📡 A catch-up of a programme still on air switches to live instead of freezing**
- **🎬 Films keep playing when the TV changes picture mode or the remote wakes up (#9)**
- **🔔 The update notice no longer reappears during a session**
- **📥 Downloads: the focused tab and Download folder no longer cover the text beside them**
- **🎬 An automatic playlist or guide refresh waits until playback stops**
- **💾 A first-run backup restore finishes before the app opens, even after Back**
- **🔄 Restored playlists download straight away after a restore**
- **🔑 Password fields use the password keyboard and show a Show button in setup**
- **⚠️ First-run restore warns when Sources is unticked**
- **📺 Channel logos with white lettering readable again, no white tile behind logos**
- **📊 Progress bars and the watched ✓ back on film posters**
- **⏱️ The seek bar's time no longer cut off at the top or the ends**
- **🧭 The floating menu no longer flashes open when opening a page**
- **🧭 Extra-wide menu shows its second line at large font sizes**
- **🔠 Long film and series titles fit instead of being cut off, and show once in the browse panel**
- **🇫🇷 Info and favourite buttons on Home's trending banner visible in every language**
- **📋 The playlist picker scrolls to the last playlist**
- **🌍 Backdrops fade on the correct side in Arabic and other right-to-left languages**
- **🏠 Home's trending banner sits higher, showing more rows**
- **⚙️ Settings cards show their whole text at large font sizes**
- **↩️ Back from a series page returns to the show you opened**
- **🏷️ Provider tags such as "|MULTI|" no longer lead film and series titles on their pages**
- **⏺️ Recordings of some HLS channels were a few kB and would not play (#243)**
- **💥 Error log and Backup & Restore no longer close the app on a 24-hour clock**
- **⏯️ The remote's Play/Pause key pauses and resumes again**
- **🔎 Search finds "Spider-Man" from "Spider-M" and lists every match, not the first 40**
- **🔗 A provider's get.php M3U link is added as Xtream, so movies and series land in their own sections (#238)**
- **📺 Shows with a Season 0 load all their episodes on Xtream**
- **🔢 Xtream episodes with no number are numbered in order instead of all showing E0**
- **🔁 A show's episode list retries once when the provider drops the connection**
- **▶️ Play on a new show starts at Season 1 Episode 1; Specials come after the last season**
- **⏭️ Auto-play continues past a missing season number instead of stopping**
- **🔤 M3U episodes named "Season 1 Episode 5" or "S2019E05" are recognised**
- **💾 Big downloads to a FAT32 USB stick fail with a clear reason**

## v5.1.0 — 2026-10-04

### ✨ New features
- **🎨 A completely new interface**
- **⚙️ Settings rearranged into twelve groups**
- **⏪ Resume a saved channel: ask, always or never**
- **🗂️ Remove a channel from a custom category**

### 🐛 Fixes
- **Catch-up that shows no picture no longer reports a fast-start error (#229)**
- **Faster channel switching on providers that mix HLS and TS channels**
- **Custom categories in the player's channel list and the Multiview picker**
- **Hiding a provider category no longer empties custom categories**
- **Category search kept after watching a channel**
- **Left always returns to the rail**
- **Channel logos in the player's channel list match Live TV**
- **Brand accent, Subtitle style and DNS presets found by Settings search**
- **Play in external player finds VLC and MX Player on Android 11 and newer**

## v5.0.4 — 2026-09-26

### 🐛 Fixes
- **Right from a category no longer gets stuck in Live TV, Movies and Series**
- **Returning to the categories lands on the open category**
- **Right from the categories reaches the search box when a list is empty**
- **Crash on the first launch after an update**
- **Cinematic category panel can go down to 10%**

## v5.0.3 — 2026-09-26

### ✨ New features
- **🖼️ Match EPG can bring the guide's logo**
- **⚙️ Video player settings in twelve smaller categories**

- **⏸️ Pause and rewind live TV on every channel**
- **🎨 New icon and logo, in eight colours**
- **😴 Sleep timer that can switch the TV off**
- **⏩ Left and Right seek a film with the controls hidden**
- **🎞️ Auto frame rate: pause during the switch, match resolution**
- **📶 Film buffer, network timeout and reconnect attempts**
- **👄 Audio sync on every player**
- **⏮️ Previous channel**
- **📰 The channel banner shows what's on**
- **🧹 Reset live player choices, forget learned stream fixes**
- **🕒 Catch-up time zone in quarter hours**
- **🎚️ Four more settings per playlist**
- **🔗 Referer for a playlist that needs one**
- **🗣️ The player remembers your audio and subtitle language**
- **🌐 Preferred languages per profile, more languages, and "Original language"**
- **🔊 Dolby and DTS passthrough, Night mode and Volume leveling**
- **📺 Maximum video quality and a Quality button**
- **🧪 Tunneled playback (experimental)**
- **🎛️ A newer mpv player**

### 🩹 Fixes

- **⚙️ Hardware decoding, Stereo only and default zoom apply from the first channel**
- **💯 "Above 100%" shows one percent sign**
- **🔢 Video player shows the right number of settings**
- **🎞️ Deinterlacing is automatic**
- **🌈 HDR says it is mpv only**
- **🧰 Player memory moved into the app's database**
- **⏱️ "Give up on a channel after" shows plain seconds**
- **🎬 Catch-up in an external player opens like it does inside the app**
- **🌐 Older language codes match**
- **🔐 Restoring a backup from another device keeps this TV's picture and sound setup**
- **👥 A restore never hands one person's data to another profile**
- **🧱 One bad value no longer stops a restore**
- **🔇 Home during Multiview no longer keeps playing**
- **📺 The Live preview stops when you leave Live TV**
- **🎬 Favourites and History no longer stop a docked film**
- **🧠 Kinder to memory on 2 GB televisions**
- **🔎 Settings search finds the rows inside screens**
- **💾 Backups keep Multiview and recording settings**
- **🌐 Custom DNS actually works — and all three presets pass**
- **🐢 Lighter on 2 GB televisions**
- **🏎️ Scrolling is two to five times quicker on low-end TVs**
- **🔁 Quick channel picks always end on the last one**
- **⏪ Catch-up is never interrupted by a live channel**
- **⚙️ The first channel after starting the app uses your settings**
- **🎬 Films with subtitles off keep the picture clean**
- **🔋 The full-screen player does less work**
- **🗓️ Guide days to keep moved next to the other guide settings, under an EPG heading**
- **💾 A removed USB stick no longer stops downloads**
- **📁 New folder in the folder picker can be typed into**
- **🔎 Settings search finds every setting inside a screen**
- **📺 Channel logos on the Android TV home row are no longer cropped** (community PR #6 by @quangtruongnb)
- **📃 Playlists saved with a byte-order mark keep their EPG address** (community PR #7 by @Sekator778)
- **🧭 Steadier category navigation in Live TV, Movies and Series** (community PR #210 by @tvdev-android)

## v5.0.2 — 2026-09-21

### 🩹 Fixes

- **💥 The app would not open after updating from v5.0.0**

## v5.0.1 — 2026-09-21

### ✨ New features

- **🎬 A cinematic layout for Movies & Series**
- **✨ Set a new television up from the one you already have** (#189)
- **🚀 Refreshing a playlist gets out of your way**
- **📅 A week of guide, and you choose how much**
- **🔄 Local sync, tidied up on the television**
- **📺 Protected and MPEG-DASH channels play**

### 🩹 Fixes

- **📺 Stream info said MPEG-TS on a DASH channel**
- **📺 A channel that will not open can now fall back to the provider's own address**
- **⏺️ Recording a copy-protected channel is refused straight away, and says why**
- **🪟 Every popup now behaves like every other popup**
- **🗂️ Restoring a backup during setup asks what to bring back**
- **🔗 Sync mode could hand the other device a key that did not fit**
- **📡 A long guide download is no longer stopped by the system**
- **🎞️ A live channel's frame rate is no longer shown a notch too low**
- **🗂️ Categories your provider lists no longer arrive empty**
- **⏪ Catch-up plays on Stalker portal playlists**
- **⏪ Catch-up loads faster**
- **💬 Catch-up says when a provider has no recording, instead of doing nothing**
- **🔲 Holding OK on the Multiview settings no longer closes the app**
- **🔎 Settings search finds every setting, including Multiview and the player engines**
- **📖 The user guide explains how to turn Multiview on**
- **💥 The app no longer crashes on opening with many manually matched EPG channels**
- **📖 The user guide describes first-run setup and remote playlist entry accurately**
- **🔠 Popup font size now resizes everything inside a popup**
- **🖼️ Channel logos no longer sit on a black square**
- **💥 The app no longer runs out of memory when the guide is refreshed**
- **🔗 "Match EPG" lists guide channels again**
- **🔎 The guide picker's search understands names and non-Latin scripts**
- **🔗 Manual EPG matches survive deleting and re-adding a playlist**
- **🤖 Auto-match no longer reports success it cannot deliver**
- **🧹 Duplicate programmes are removed when the guide is downloaded**
- **⚡ The Live TV list stops re-asking what is on**

## v5.0.0 — 2026-09-14

### ✨ New features

- **🔎 Set how big the interface and its text are during setup** (#179)
- **🗂️ Hide or move a category without leaving the screen** (community PR #131 by @pt5pnzghm6-sys0)
- **⏺️ Record Live TV — from the guide, the channel list or while you are watching**
- **🔁 Record every showing of a programme on a channel**
- **⏪ Save a catch-up programme from your provider's archive**
- **🔲 Multiview — up to four live channels at once**
- **🔊 Sound only: keep a channel's commentary without its picture**
- **🔌 OwnTV works out how many channels your provider allows, and warns you before refusing one**
- **ℹ️ A playlist's Test button is now Info, with Re-test behind it**
- **📂 Recordings live in Downloads, as its Live TV tab**
- **📺 Live TV shows what a programme is about, not just its name**
- **🖼️ Channel logos in the guide**
- **📅 Episodes show the day they first aired**
- **🖼️ A profile picture of your own, from this TV or sent from your phone**
- **🎨 The drawn avatars redrawn — lit, not flat**
- **🗓️ Stalker portals: the portal's own TV guide, and catch-up with it**
- **⋯ More is the sidebar's last item, with Settings its first row**
- **⋯ More rebuilt as a two-pane hub, in Settings' own shape**
- **👀 The panel says what is behind each row before you open it**
- **💾 Backup & Restore shows when your last backup was, and where it was saved**
- **⭐ Favourites: everything you starred, on one screen**
- **🕘 History, newest first, with your resume points**
- **🧹 Clear history sits on the history screen now, not inside Settings**
- **📤 Backup & Restore, Local sync, the error log and About moved to More**
- **⚙️ Settings holds settings only — the Data group is gone**
- **📁 The download folder moved from Settings to the Downloads screen**
- **🧪 Test a playlist before you trust it**
- **🔄 Auto refresh: choose your own number of days**
- **🪟 A new Glass Effect look: Aurora**
- **🖼️ Trending layout choice: detailed card or posters only**
- **🔄 Local sync: swap your data with your phone over your own Wi-Fi**
- **🔀 Send, receive or merge — you pick the direction and what travels**
- **👁️ See exactly what a sync will change before it changes anything**
- **🪦 A deletion now stays deleted on both devices**
- **🕐 The newer of two devices always wins, so a sync never moves you backwards in a show**
- **🔐 No password to invent: the two devices lock the transfer themselves, logins included**
- **✅ A device you already paired says so, and skips the PIN**
- **♻️ Pairing the same device twice updates it instead of listing it twice**
- **🏷️ Two devices of the same model are told apart by a short code**

### 🐛 Fixes

- **🧱 ExoPlayer, Room and the build toolchain updated**
- **Glass mode ignored your chosen focus highlight colour**
- **The active category's white border looked like a second cursor**
- **Customize moved the item but left the cursor behind**
- **A Multiview tile that could not be played no longer plays its sound**
- **File sizes say MB again**
- **An episode download appeared in no list at all**
- **The guide, the channel row and the preview pane no longer disagree**
- **The same programme is no longer listed twice**
- **A guide row whose data has run out now asks the provider**
- **A recording booked across a reboot is repaired when OwnTV is next opened**
- **A playlist that offers two TV guides now sets up both of them (#171)**
- **Stalker portals: no more 403 errors, endless loading and half-finished syncs**
- **Stalker portals: catch-up appears on the channels that actually have it**
- **The highlight stays where you left it in ⋯ More, and lands on the first row going in**
- **Back works on the first press again, everywhere**
- **Live TV's catch-up list now reaches back a full week**
- **The guide refreshes itself after adding, re-syncing or deleting an EPG source**
- **The guide line under a channel's name no longer goes blank after updating the app**
- **Guide auto-match now works for non-Latin channel names** (community PR by @Sekator778)
- **⚡ Guide auto-match finishes in seconds instead of minutes**
- **Blank poster tiles now show the poster OwnTV already found**

## v4.2.4 — 2026-08-27

### ✨ New features

- **🩺 A crash now leaves a report you can send**
- **⚡ Playlists import and refresh faster**
- **🚀 OwnTV opens faster**

### 🐛 Fixes

- **Live TV no longer crashes in full screen with Animations turned off**
- **The long-press menu editor can be scrolled**
- **An absurd catch-up length no longer breaks tuning**
- **Stopping a stream during a retry no longer crashes the player**
- **A refusing media session no longer takes playback with it**
- **Long-press menu Settings shows the saved order**
- **Home resume no longer trips working Auto surround into stereo or mpv**

## v4.2.3 — 2026-08-26

### ✨ New features

- **🏷️ Every merged library says which provider an item came from**
- **🔎 Customize can show All, Visible or Hidden entries**
- **🎛️ Spare remote buttons can do exactly what you choose**
- **🕰️ The Guide keeps the present in view**
- **↔️ Choose how much of Guide belongs to channels and programmes**
- **🪟 Popup boxes and popup text finally size independently**
- **✨ Glass Effect is now a complete settings screen**
- **🪟 The corner player carries one floating strip of buttons**
- **🎵 The music bar opens up when you move to it**
- **✨ Focus that reads like light, and icons that stop sharing**
- **🗂️ Settings is a spine and a sheet, with your quick switches at the top of it**
- **🔀 Arrange the long-press menus yourself**
- **▶️ The player's transport buttons sit in one pill**
- **🪟 You can reach the docked mini player again**
- **💬 A separate subtitle size for each of the two players**
- **⏱️ A dead channel says so, instead of leaving you with a black screen**
- **🎛️ Every playback setting in one place**
- **🎚️ Per-playlist Live TV player and Live latency**
- **🎧 Remember the audio sync for one channel or one film**
- **🏠 Turn off the video on the Home screen's big card**
- **⏭️ Catch-up plays on to the next programme**
- **🪟 Mini player is one popup instead of three screens**
- **🏷️ The player's buttons tell you what they are**
- **🎨 The player follows your accent colour**
- **⚡ Settings opens faster, and catch-up stops redrawing the screen**
- **🗂️ Settings is two columns, and grouped the way you'd look for things**
- **🎨 Icons that match what they do**

### 🐛 Fixes

- **Entering a Guide programme row keeps the current time in place**
- **Embedded TMDB trailers run with less interface overhead**
- **Backup & Restore preserves every Settings arrangement and global player choice**
- **CH+ / CH− always changes the channel while the Live TV or catch-up player is open**
- **Focus returns directly to the Settings row you left**
- **Home Trending no longer follows popup size and popup font controls**
- **Two settings put the highlight in the wrong place afterwards**
- **Back now goes back one level in Settings, not two**
- **Every series re-sync used to leave a dead resume position behind, for ever**
- **Removing a series from Continue watching now removes it from the Home screen too**
- **The "watch next episode" box no longer pops up for the wrong episode**
- **A deleted profile's favorites can no longer surface in someone else's account**
- **Rewinding a channel with no recording available now returns to live**
- **Choosing a category right after typing a channel number sticks**
- **Your audio sync survives a stream reconnecting**
- **The offline warning reads the connection you are actually using**
- **Nothing from the previous channel or film can survive into the next one**
- **Auto frame rate now respects your TV's own "Match content frame rate" setting**
- **Live latency now admits what a 4K channel can actually buffer**
- **A film with picture-based subtitles is less likely to be given up on early**
- **ExoPlayer no longer drops a working movie or episode into mpv after switching surround to stereo**
- **"App not installed" when updating from inside OwnTV**
- **An update that the system refuses now says why**
- **The first-run "Add a playlist" screen no longer hides Stalker**
- **Fast-forward and rewind from a Bluetooth remote or the system media notification now use your Seek step**
- **A frozen live channel moves to the other player about twice as fast**
- **The offline warning now appears when the internet is actually unreachable**
- **Online subtitle searching now filters correctly for seven more languages**
- **Track menus stop hunting for tracks that will never arrive**
- **The in-player channel list no longer mislabels itself**
- **One less timer running while you watch a recording**
- **Less background work during playback, and less of it on weaker TVs**

## v4.2.2 — 2026-08-19

### ✨ New features

- **🖼️ Episode grid — see a picture for every episode**
- **⚡ A whole show's episode details now arrive in one request**
- **🎯 Choose the colour and thickness of the focus highlight (#121)**
- **👶 Kids profiles hide adult content across OwnTV**
- **🚀 Start OwnTV on a searchable, profile-specific Live TV channel**

- **⏪ Catch-up without a TV guide — a Catch-up category and "Go back to…"**
- **🕐 A clock in the player — and, on catch-up, the time the programme actually aired**
- **🧾 Dedicated Metadata and OpenSubtitles settings**
- **📱 Send TMDB or OpenSubtitles access from another device**
- **🔑 Sign in to OpenSubtitles from another device, on one screen**
- **🔐 Your data no longer leaves the TV without a backup password**
- **🗃️ Backup & Restore now really does back up everything**
- **🔤 Subtitle font selection and Monospace**
- **🎛️ Choose the playback engine — four options, for Live TV and for Movies & Series**
- **🔒 Protected (DRM) channels now play — Widevine and ClearKey (#115)**
- **📁 Send a playlist file from your computer with Remote**

### 🐛 Fixes

- **The advanced TMDB setting is no longer labelled “via remote”**
- **Episode pictures no longer reload when returning to a season**
- **Back from a show returns focus to that show, not the category sidebar**
- **OpenSubtitles errors no longer blame your internet connection**
- **OpenSubtitles sign-in now works on IPv6-advertising networks**
- **Remote companion is no longer described as phone-only**
- **Normal profiles no longer lose adult provider or TMDB results**

- **Restoring a backup gave every Stalker playlist the same MAC address (#114)**
- **DNS choice now survives an app restart**
- **“Audio only” no longer flashes on ordinary TV channels**
- **Ambient Glow now stays dark-mode only and hides its ring when Pulse is off**
- **Preferred subtitle language now turns matching subtitles on automatically**
- **"Watch from start" needed two presses**
- **Per-channel and per-item playback settings attached to the wrong playlist after a restore**
- **Restoring onto a device that already had the playlist discarded the backup's settings for it**
- **Downloaded subtitles are now told apart, and subtitle timing changes the one you selected**
- **The default playlist could be repointed at an unrelated playlist**
- **Startup screen and the Customize PIN lock were filed under "Sources"**
- **Turning "Advanced options" off now actually stops using your own key**

## v4.2.1 — 2026-08-15

### ✨ New features

- **🎭 Cast photos in TMDB details**
- **🏷️ A fair daily share of the built-in metadata service**
- **🎧 "Audio only" — sound with no picture is now labelled, not mistaken for a fault**
- **🔊 Zoom and volume are now remembered per item**
- **Seek step**
- **Live rewind step**
- **Deinterlacing**

### 🐛 Fixes

- **Your resume position is saved reliably again — and never lands in someone else's profile**
- **A dying live channel now ends with a message instead of reconnecting forever**
- **Channels that need a custom User-Agent or Referer survive Retry and the screensaver**
- **Live rewind no longer leaves a phantom "behind live" counter running**
- **The Home screen poster no longer sticks on a spinner**
- **Catch-up you watch inside OwnTV now appears in History**
- **Opening a channel full screen from a catch-up programme keeps CH+/CH− working**
- **Cancelling Move mode restores your sort order**
- **Retrying a live channel keeps everything the first attempt had**
- **Subtitle fixes**
- **"Stay signed in" now covers subtitle downloads**
- **A subtitle search that fails now falls back to a title search**
- **Catch-up URLs build correctly for playlists that already carry a token**
- **Auto frame rate no longer leaves the previous item's refresh rate on the display**
- **The playback error log survives a corrupt file**
- **Audio focus is released while you are paused**
- **Settings → Audio sync now covers the same ±5 seconds the player does**
- **Custom DNS resolves IPv6-only hosts**
- **One channel refusing a request no longer sends a whole provider down the slow path**
- **Holding CH+ or CH− changes channel once**
- **Subtitles stay on the picture when you zoom**
- **A catch-up programme that never opens moves on instead of spinning**
- **The "Match EPG" picker responds as you type**
- **Audio sync moves in 25 ms steps**
- **The volume dialog no longer traps the remote at 0%**
- **Rename, move and delete in Customize return focus to the row you were on**
- **A film or recorded programme that won't start on the hardware decoder recovers more reliably**
- **Smaller player fixes**

## v4.2.0 — 2026-08-12

### ✨ New features

- **🫧 Complete interface and Glass Effect upgrade**
- **✨ Unified browse panels and compact navigation rail**
- **🌟 Optional Ambient Glow for the solid interface**
- **🔤 Separate interface and popup fonts**
- **🔎 Adjustable app text size**
- **💾 Font settings in backup and restore**
- **🌍 OwnTV in 24 languages** (community PR #108 by @codeVerine)
- **✨ Redesigned first-run setup with language choice**
- **🔥 Now Trending on Home — provider-playable TMDB trends**
- **🔐 Advanced Stalker device identification**
- **🧪 Test HLS support — find out whether your provider really serves HLS before you turn it on**
- **📐 Panel Width Adjustment can hide the preview or poster panel completely**
- **⚡ Faster cold start**
- **🧱 Refreshed playback and networking libraries**
- **♻️ Reset saved player choices**

### 🐛 Fixes

- **Your Movies & Series player choice is no longer overridden after a few failed streams**
- **Switching audio language mid-playback no longer makes the sound stutter**
- **The stream information overlay now says correctly when your TV is decoding the audio**
- **TMDB trailers no longer stutter**
- **The Home hero preview stops while a trailer is playing**
- **Stalker imports no longer lose a whole category when the portal drops the connection**
- **Glass Effect focus no longer leaves dark trails during rapid navigation**
- **Focused controls no longer paint a second rounded layer**
- **Now Trending has a dedicated toggle and fixed top position**
- **Guide focus can now move into the docked mini-player (#112)**
- **Stereo-fallback notices no longer remain over the next video**
- **Surround sound no longer switches itself off because of a small timing gap inside a file**
- **The stream information overlay now names the decoder that is actually running**
- **Language changes keep focus on the selected language**
- **Posters and artwork load when a TV's IPv6 route is broken**
- **Test DNS no longer succeeds through the TV's normal DNS (#111)**
- **The top-bar Search and playlist controls are compact again**
- **A channel that is briefly full now waits and starts by itself, instead of dropping you on the error screen**
- **Live channels that switch themselves to the compatibility player play again instead of turning black**
- **Prefer HLS no longer applies to catch-up**
- **Catch-up recordings now get both of their fallbacks instead of one**
- **One channel without an HLS version no longer sends every other channel's preview to the wrong format**
- **A provider that doesn't serve HLS at all is now recognised after three channels**
- **Streams that VLC plays but OwnTV didn't now get one more attempt with error tolerance turned on**
- **The HLS note under the toggle no longer implies an answer it doesn't have**
- **Turning "Prefer HLS" off could stop every channel playing on the standard player until restart**
- **Auto frame rate no longer makes the picture pause several times on one channel**
- **Auto frame rate now prefers a refresh rate the TV can reach without blanking**
- **Auto frame rate is turned off once on TVs below Android 12, and warns before it is switched back on**
- **A Live TV engine handoff is now written to the playback error log**
- **Export in the playback error log is always available**
- **Playback reports now export to the public Download folder**
- **Settings now opens with focus on Profiles, the first row**
- **Playlists whose provider blocks media players now play**
- **When a provider explains why it refused a channel, that explanation is now shown on the error screen**
- **A channel is no longer sent looking for an address that doesn't exist when the provider is simply busy**
- **The standard player can now switch stream format by itself**

## v4.1.7 — 2026-08-04

### ✨ New features

- **📐 Panel Width Adjustment — set how wide the categories, list and preview panels are**
- **🔊 Surround sound rebuilt — Auto, Stereo only, Surround, and it can no longer leave you in silence**
- **⏱️ Live latency really changes the buffer now — and a new Pre-buffer control, per playlist**
- **🎞️ Auto frame rate works out the frame rate by itself — and offers itself when 25 fps judders**
- **🗓️ Guide time offset — for a guide that is hours out, globally or for one channel**
- **🎧 Sound behaves like a TV app now — and the remote's transport keys work**
- **🩺 Diagnostics you can actually send**
- **🧩 M3U playlists: per-item headers, and catch-up that actually builds a URL**

### 🐛 Fixes

- **4K movies that failed to play on some TVs now get a real rescue instead of a wrong error**
- **A film or episode now gets every decoding option before it gives up, whichever player you prefer**
- **A file that repeatedly defeats your preferred player stops re-trying it**
- **The Home screen's background preview no longer holds a channel open on a dead stream**
- **Channels found in Search now play exactly like channels opened from Live TV**
- **Prefer HLS also applies in the TV Guide and to catch-up**
- **Retry on a movie retries the movie**
- **Long films on portal (Stalker) playlists survive their link expiring**
- **Providers that allow one stream at a time recover in the compatibility player too**
- **"Hardware decoding: Off" now applies to the standard player too**
- **Live TV channels that only allow one stream at a time no longer lock themselves out**
- **Audio and video no longer drift apart on live channels in compatibility mode**
- **Faster switch to the compatibility player when a provider refuses the standard player's stream URLs**
- **A provider that refuses playback outright is no longer hammered with the identical request**
- **Catch-up recordings that opened with sound but no picture now recover by themselves**
- **Zapping no longer slows down the Guide, artwork and playlist updates**
- **Audio Mode really switches the picture off — on both players**
- **On providers that allow one stream at a time, the preview pane now says so**
- **Subtitles are drawn in the small docked player**
- **The audio/video sync nudge is available on live channels**
- **Volume boost above 100% now works on Live TV too**
- **…and on films and episodes that play on the standard player**
- **Your preferred audio and subtitle languages now apply on the standard player as well**
- **Default zoom now applies to Live TV, and zoom no longer carries over between channels**
- **Auto frame rate is respected for films and episodes on the standard player**
- **Switching to Audio Mode during a slow start no longer shows "video could not be rendered"**
- **A live channel left in Audio Mode no longer reconnects on a loop**
- **The Home screen's background preview follows Hardware decoding and per-item headers**
- **Detailed logging now records from the moment the app starts**
- **HDR and Audio sync now say which player they apply to**
- **Coming back from Audio Mode no longer drops the picture to a few frames a second**
- **Prefer HLS no longer breaks the odd channel that has no HLS version**
- **A live channel that never opens no longer spins forever**
- **A live channel that starts and then freezes for good is handed over to the other player**
- **A channel that loads video but never starts playing is now spotted in seconds**
- **A channel that can't fill the Pre-buffer opens anyway instead of spinning**
- **Live TV gives up on a stuck channel sooner**
- **A channel that won't play now works its way through all four combinations before giving up**
- **Switching to the standard player by hand no longer strands you on a spinner**

## v4.1.6 — 2026-08-01

### ✨ New features

- **✏️ Bulk editing — rename channels, movies and series in bulk (#86)**
- **🗂️ Custom combined categories (#87)**
- **🌐 Custom DNS server — global, app-wide (#90)**

### 🐛 Fixes

- **Live TV playback switched away from the category it was opened from**
- **Auto frame rate could still cause screen blackouts when turned off**

## v4.1.5 — 2026-07-31

### ✨ New features

- **💬 Subtitle appearance — size, colour, position and background, each optional (#96)**
- **📶 Prefer HLS for Live TV — per source, with format auto-detection** (community PR #97 by @pt5pnzghm6-sys)
- **🆕 Date added — sort Movies and Series by what arrived most recently** (community PR #94 by @cotol1985)
- **↕️ Series sorting — season and episode order, set per show** (community PR #94 by @cotol1985)
- **📺 Channel numbers — type a number on the remote to tune in Live TV**
- **💾 A proper backup file — `.own`, with your wallpaper inside and real encryption**
- **🗂️ Browsing & lists — decide what Live TV, Movies and Series come back to**
- **🌍 Metadata language — descriptions and posters in your language**
- **🎞️ Auto frame rate — match the TV's refresh rate to the video**
- **🖼️ Guide channel logos — take logos from your XMLTV feed**
- **↕️ Span move — reorder a whole block of categories at once**
- **📺 Live TV full screen — redesigned top bar, and a History channel list**
- **🗂️ Category browser in the player — switch Live TV category without leaving full screen** (community PR #95 by @cotol1985)
- **📼 Catch-up from Live TV, and catch-up in the player of your choice**
- **▶️ External player — Live TV support, and a default per section**
- **🛡️ Database recovery screen — Try again or reset, instead of silent data loss**
- **🔁 Resync now vs Resync and remove missing titles**
- **⬇️ Downloads keep running in the background, with a notification**
- **🚀 Faster cold start with a branded splash screen**
- **⚡ Fast from the first launch after install, not after a few days**

### 🐛 Fixes

- **Switching category kept the previous category's scroll position**
- **The + / − buttons became unreachable once a setting hit its maximum (#88)**
- **Choosing ExoPlayer for a channel that had fallen back to mpv did not stick**
- **Auto frame rate did nothing on Android 10 and older devices (Fire OS 7)**
- **A schema problem could wipe your whole library**
- **A half-finished sync could delete your catalog**
- **A provider reorder rewrote the entire catalog**
- **Manual ordering was lost after a re-sync**
- **Interrupted restores and unreadable backups were silent**
- **Live TV gave up after a single hiccup, and stopped retrying too early**
- **Live TV did not resume by itself after a network outage**
- **Raw MPEG-TS channels dropped the connection every 10–15 seconds**
- **4K channels fell back to compatibility mode when tuning from one to the next**
- **Audio-only content showed a false playback error**
- **Compatibility mode and the engine choice did not stick on Stalker portals**
- **Short clips were marked watched at position 0**
- **New episodes never appeared in a series you had already opened**
- **A truncated guide download was trusted for 24 hours**
- **Channels added during a guide sync never got programmes**
- **Paused downloads re-downloaded data they already had**
- **A removed USB/SD card made a download continue into internal storage**
- **Subtitle timing offset froze the interface**
- **Stalker portals with a "virtual" MAC were rejected at setup**
- **Picking a new background image did nothing until the app was restarted**
- **The full-screen ◀ channel list showed the wrong channels**
- **Live channels reported "no external player found" with VLC and MX installed**
- **Switching engine during a catch-up recording jumped to the live programme**
- **"Failed on both engines" on items that played fine on the next try**
- **A live channel opened from the Guide did not appear in History**
- **Live preview played sound on surround channels with preview audio off**
- **The Preview audio setting did not apply to a preview already playing**
- **Resolution badge under-reported wide-format streams (1920×800 read as 720p)**
- **CH+ and D-pad Up went to the previous channel instead of the next in full screen (#84)**

## v4.1.4 — 2026-07-24

### ✨ New features

- **🧊 Glass Effect — frosted translucent interface over your own background photo (panels, dialogs, cards, rows, search bars & action buttons)**
- **⭐ Favorite from the player — add to Favorites without leaving the stream (live, movies & series)**
- **🗂️ Per-section sync scope — Now / Later / Off for Live, Movies & Series (#74)** (community PR #78)
- **🎨 Accent color — full HSV picker (hue bar + saturation/brightness square) with live preview**
- **🎧 Audio Mode — listen with the screen free**
- **📤 Remote Backup & Restore — move a backup between TVs over Wi-Fi**
- **📡 Live TV latency control (#72)**
- **🪟 Configurable mini-player — size & screen position**
- **🖼️ Live TV preview pane — info-only, genre dots & EPG coverage; no more accidental buttons**
- **🔄 Sync completion pill — see sync results, queued notifications** (community PR #73 by @pt5pnzghm6-sys)
- **⚡ Incremental M3U resync — faster, and favorites/history survive resyncs**

### 🐛 Fixes

- **Settings → About shows the updated Telegram group QR code**
- **Editing a source shows only its own type (no more inactive Xtream/M3U/Stalker chips)**
- **Custom accent hex codes now render exactly, not a nearby shade**
- **Accent hex field no longer hidden behind the on-screen keyboard**
- **Restored backups no longer hide all channels on first sync** (community PR #73 by @pt5pnzghm6-sys)
- **Concurrent playlist syncs no longer truncate movies / skip series** (community PR #73 by @pt5pnzghm6-sys)
- **Latency warning popup: focus returns to the Live latency row**
- **Live preview off: audio no longer keeps playing after you leave a channel**
- **4K live channels no longer lag/judder on mpv when a provider sends broken timestamps**
- **Playlists & EPG Sources menus: focus stays inside the list on entry, edit, re-sync, delete**
- **Settings dialogs: D-pad can no longer escape behind the scrim**
- **Settings / Video Player lists no longer scroll-animate from the top when a dialog closes**
- **OpenSubtitles / Network / Metadata settings: focus no longer escapes on entry or state changes**
- **Profiles / Mini-player / Customize / CH+- paging / Weather: focus returns to the row that opened a dialog**
- **Long-press menus in Movies / Series / Live / Guide trap D-pad focus**
- **Downloads: focus moves to the next download when you delete one**
- **Home & Customize category lists trap vertical D-pad focus**
- **Category rail: abbreviation badges removed (#75)**
- **OpenSubtitles sign-in & local-file buttons removed from the subtitle search overlay — sign in from Settings**
- **Catch-up dialog: D-pad focus no longer escapes the popup; picks up Lora popup styling**
- **Category rail highlight: sharper 8dp corners (Live / Series / Movies)**

## v4.1.3 — 2026-07-19

### ✨ New features

- **💬 External subtitles — OpenSubtitles search & local subtitle files**
- **👥 Profile-based backups — pick profiles to export (PIN-protected), restore now merges without wiping**
- **🔐 OpenSubtitles logins now ride in encrypted backups (per profile)**
- **🗂️ Categories grouped by provider + new-category Show/Hide control** (community PR #70 by @pt5pnzghm6-sys)
- **📱 Add a playlist from your phone (Remote setup)** (core idea from @zarga03, PR #66)
- **⏱️ EPG guide sync can Run in background during setup**
- **🔍 Default UI zoom is now 90% for a better out-of-the-box fit**
- **📺 Current programme under each channel in the Live TV list & in-player channel overlay**
- **🎯 Smarter EPG matching — picker suggests related channels first, more robust auto-match**
- **🎬 Better TMDB title cleaning for movie & series matching**
- **🔄 EPG / Guide syncs now show the background status pill**
- **📦 Smaller downloads — split arm + x86_64 APK builds**
- **⬇️ In-app updater picks the APK matching your device**
- **🔒 Customize PIN stored as a salted hash** (community PR #65 by @aravindtri)
- **📊 Measured fps, bitrate & dropped-frame stats for ExoPlayer** (community PR #67 by @pt5pnzghm6-sys)
- **📊 Bitrate in the player top-bar chips for all playback**
- **📊 "Measured stream stats" toggle (Settings → Video Player → Diagnostics)**
- **🔀 CH+ / CH− keys now page the category & item lists — incl. Settings → Customize (skip N, long-press for first/last)**
- **🗂️ One-click full storage access that works on more TVs**
- **🎨 Compact popup menus in a new serif font**

### 🐛 Fixes

- **Storage access grant no longer dead-ends on some Android 11/12 TVs**
- **Storage picker focus can no longer escape the popup**
- **Deleting an EPG source shows a "Deleting…" status and can't orphan guide data**
- **EPG match re-syncs from the network when the cache has no data for the matched channel**
- **Match EPG from Live TV now updates the preview pane immediately**
- **Focus returns to the channel after the Match EPG dialog closes**
- **Match EPG / review popups: buttons on the right, focus stays inside the popup**
- **Customize screen now respects the selected playlist**
- **Customize screen renamed to "Customize Categories & Items"**
- **Hero preview URLs redacted in error logs**
- **Live TV "Now" no longer shows a future programme on short-EPG gaps (#68)**
- **CH+ / CH− long-press disabled on the "All" list; skip-dialog buttons aligned**

## v4.1.2 — 2026-07-14

### ✨ New features

- **⚡ Run in background during the first playlist import**
- **📡 Stalker portals: live TV first, movies & series sync in the background automatically**
- **🚀 Adaptive portal speed & delta-checked faster re-syncs (Stalker)**
- **🔄 Background-sync status pill**
- **📺 Live player guide card — Before / Now playing / Next**

### 🐛 Fixes

- **Guide programme popup: last button was cut off**
- **Guide programme popup: long-press no longer selects in one go**
- **Settings → Home screen: focus lands on the first row**
- **Failed background import keeps the playlist for re-sync**

## v4.1.1 — 2026-07-14

### ✨ New features

- **📡 Stalker / Ministra portal support** — Live TV, Movies & Series from a Portal URL + MAC address
- **🧭 Sidebar Menu Customization** — auto-adapt side icons to your playlist, or hide specific ones
- **Add channels to Favourites from the TV Guide**
- **Subscription expiry shown in Manage sources (Xtream & Stalker)**
- **Deleting a playlist now shows its progress**

### 🐛 Fixes

- **Updating from an older version could crash the app at launch**
- **Hidden categories are now respected in the TV Guide**
- **Download retry & failure polish**

## v4.1.0 — 2026-07-11

### ✨ New features

- **Playback error log in Settings**
- **Custom TMDB names are now in Backup & Restore**
- **Wider interface zoom range (50%–150%)**

### 🐛 Fixes

- **Smaller app, faster cold start (R8)**
- **Less UI work while browsing**
- **Dialogs no longer get cut off on small screens**
- **A–Z sorting now applies to categories too**
- **Grids keep your place through background refreshes**
- **Much faster global search on huge catalogs**
- **Faster playlist import on huge playlists**
- **Big folders page faster**
- **Smoother UI during large syncs**
- **Posters and channel logos are cached on disk**
- **Faster, safer backup restore**
- **Faster first launch when upgrading from v3.2.0 or older**
- **Scheduled syncs now retry after network blips**
- **Player stability hardening**
- **More accurate playback error diagnosis**

### 🔧 Under the hood

- **ExoPlayer updated to 1.10.1**
- **Koin, Coil & WorkManager updated**

## v4.0.3 — 2026-07-09

### ✨ New features

- **Settings: search field & one-press quick toggles**
- **Search: launcher home (Continue / Unwatched / Channels + recent searches), list + detail pane**
- **Downloads: Active / Waiting / Completed / Failed groups, storage bar & clearer failures**
- **Download status strip on movie, series & episode poster panels**
- **Shell: shared "Continue" chip to resume your last movie / episode / channel**
- **Series: watched indicators, "Next up" card, "Hide watched" filter & manual mark-as-watched/unwatched**
- **TV Guide: "now" line, Jump-to-Now, catch-up ↻ badges, genre dots & a bottom preview strip**
- **Movies: watched ✓ & progress on posters, resume label & manual mark-as-watched/unwatched**
- **Player: next-episode countdown card with Play now / Cancel**

### 🐛 Fixes

- **All seasons now reachable on long-running series**
- **Clearer 4K decode-guard message**
- **Player seek bubble now shows the time remaining**
- **Favourite "On Now" mini-guide now covers every favourite channel** (community PR #62 by @codeVerine)
- **Home hero & Continue Watching tiles now use TMDB backdrops, logos & plot** (community PR #62 by @codeVerine)
- **Home now refreshes in place after switching the top-bar playlist** (community PR #62 by @codeVerine)
- **Manual reorder (Move positions) now included in Backup & Restore**

## v4.0.2 — 2026-07-07

### ✨ New features

- 🏠 **Customizable Home screen — reorder/hide rows, dwell-to-expand hero, On Now mini-guide** (community PR #58 by @codeVerine)
- ⚙️ **Settings menu reorganized**
- 🗂️ **Multiple playlists — switch the whole app to one playlist (or all)**
- ✨ **VOD engine fallback (movies & series play on more devices)**
- 🔄 **Per-source Auto Refresh (playlists & EPG)**
- 💾 **Backup & Restore now covers every persistent setting**
- 🎬 **TMDB metadata enrichment (Movies, Series & Episodes)**
- 🎞️ **In-app trailers for Movies & Series**
- 🙈 **Hide individual movies & series — and a Customize PIN lock**
- ✨ **External player — play movies, series & downloads in VLC / MX Player**
- 📺 **Live TV closed captions now work (#57)**
- 🌦️ **Weather settings submenu — Celsius / Fahrenheit**
- ⚠️ **Low-zoom memory warning (#51)**

### 🐛 Fixes

- **Live channel-list overlay now matches the channel you launched from Home (#55)**
- **Active nav section stays visible when focus moves away (#47)**
- **4K Live channels no longer break playback on some TVs**
- **Live engine pill now shows the engine that's actually playing**
- **Live TV zoom / aspect modes now work**
- **Fill / Crop now actually zooms in and crops**
- **Weather chip: VPN-friendly location override + hide toggle (#45)**
- **Modal D-pad focus can no longer escape into the UI behind it (#48)**
- **Focus returns to the right item after a long-press context menu (#46)**
- **Fixed D-pad navigation from the Movies/Series grid to the detail pane**
- **Fixed episode long-press menu losing focus after Refetch TMDB details**
- **Failed TMDB lookups are no longer remembered as "no match" for 7 days**

## v4.0.1 — 2026-07-03

### 🐛 Fixes

- **D-pad focus no longer jumps to the top bar while scrolling long lists**
- **Top-bar Search button now appears only while the highlight is on the left nav panel**
- **Autoplay next episode no longer fails with a "malformed or corrupted" error**
- **Player HUD no longer steals D-pad focus from overlays drawn above it**

## v4.0.0 — 2026-07-02

### ✨ New features

- ⚡ **Much faster syncing & background updates (community PR #40 by @codeVerine)**
- **Backup now covers more settings and encrypts saved passwords**
- **Manually reorder channels, movies and series**
- **Remove a single item from History**
- **Download from long-press menu**
- **Settings → Customize Category**
- **Global HTTP proxy support**
- **Home screen with Continue Watching**
- **Stream technical info overlay**
- **Volume boost to 150%**
- **Fixed, roomy layout — no more "sandwiched" Live TV**
- **Shell redesign — new sidebar, top bar, and rounded panels**
- **Clear watch history**
- **Favorite a channel straight from Search**
- **Detailed channel search results**
- **Move categories to top / bottom**
- **Animations setting (On / Off)**
- **Channel list in the player**
- **Per‑profile startup (default landing)**
- **Remembers where you were in Live TV**
- **Guide by category**
- **Favourites in the Guide**
- **List view for Movies & Series**
- **A/V sync nudge in the player**
- **One-tap guide sync after adding a playlist**
- **Long-press a channel in Live TV**
- **Closed captions (CC) on Live TV**
- **Compatibility mode (per-channel mpv engine)**
- **Movies & Series open instantly**
- **The Guide opens instantly**
- **Much faster EPG sync**
- **Leaner TV Guide internals**

### 🐛 Fixes

- **Live TV could give up reconnecting too early during a real outage**
- **Audio-plays-but-no-video no longer leaves you stuck on a black screen**
- **Favorites could disappear after a source re-sync failed partway through**
- **Live TV no longer freezes silently mid-stream**
- **EPG match no longer removes a channel from the Guide**
- **Show/Hide password toggle on all password fields**
- **Per-source User-Agent for playback**
- **No more false "Playback error" over a movie that's actually playing**
- **Startup focus rests on the nav**
- **Clear watch history now empties Movies/Series from Home too**
- **Live preview shows full stream spec**
- **Startup → Live · Favorites lands inside the list**
- **Long‑press channel menu keeps focus on the channel**
- **Clearer Surround sound warning**
- **Imports survive a provider that errors on the full Movies/Series list**
- **EPG no longer fails on a single malformed tag**
- **Playback survives the screensaver**
- **Live TV no longer freezes with no recovery**
- **No sound when opening a channel very fast**
- **One corrupted file no longer breaks all playback**
- **Audio/video drift on some movies**
- **Long-press to favourite in Movies and Series**
- **Sync no longer wipes data on failure**
- **Sync times out fast instead of spinning forever**
- **M3U VOD entries now route to Movies**
- **Offline banner now works on all devices**
- **Profile dialog focus no longer escapes**
- **Two-stage video watchdog**
- **Guide shows programmes on first open**

## v3.2.0 — 2026-06-22

### ✨ New features

- **Live rewind (timeshift)**
- **Switch profile without leaving the app**
- **Wider category folders**
- **Catch-up defaults to your device timezone**
- **Longer Guide catch-up**
- **Clearer audio-track icon**

### 🐛 Fixes

- **Audio & subtitle selection now works on Live TV**
- **No more silent playback for AC3/DTS files played as live**
- **Live audio no longer keeps playing after you exit/log out**
- **Clearer error for an unplayable movie**
- **Playback errors now show the real reason**

## v3.1.2 — 2026-06-21

### 🐛 Fixes

- **Surround sound is now off by default (opt-in), with a safety net**
- **Live TV recovers from connection drops**
- **Screen no longer sleeps during Live TV**

## v3.1.1 — 2026-06-21

### ✨ New features

- **Near-instant Live TV (two playback engines)**
- **Import a playlist from a local file**
- **EPG is now opt-in**

### 🐛 Fixes

- **Surround sound no longer stutters video**
- **M3U live channels that wouldn't play now work**
- **4K channel zapping no longer hangs**
- **Episodes now appear for every Xtream series**
- **Global search opens the right series**

## v3.1.0 — 2026-06-20

### ✨ New features

- **Catch-up straight from Live TV**
- **Hide/show a whole range of categories at once**
- **Auto-play next episode**
- **Series open on your last-watched episode**
- **Surround sound passthrough**

### 🐛 Fixes

- **Faster channel zapping**
- **Live channels that dropped out every few seconds now play continuously**
- **Smoother video on TVs**
- **Installs on non-TV devices now**
- **EPG sources that failed with a "protocol error" now load**
- **Image-based subtitles now play smoothly**
- **Big-library import no longer gets stuck**

## v3.0.0 — 2026-06-17

### ✨ New features

- **Browse the TV Guide timeline**
- **Catch-up TV (archive)**
- **Auto-match your channels to the guide**
- **Match a channel's EPG from the Guide**
- **See what's coming up in Live TV**
- **Change channels with the D-pad**
- **Sort the TV Guide**
- **See a channel's real resolution before you watch**

### 🐛 Fixes

- **New playlists show up immediately**
- **Huge playlists import fully again**
- **Faster channel switching in Live TV**
- **Left from the channel list returns to your category**
- **"Now watching" card shows the right channel**

## v2.2.4 — 2026-06-14

### ✨ New features

- **Back from a series returns to the right poster**
- **No more sidebar flicker in Settings**
- **…and no category-rail flicker**

## v2.2.3 — 2026-06-14

### ✨ New features

- **Channels that wouldn't load now play**
- **Back hides the player controls first**
- **Smarter playback retries**
- **Channel zapping from the Guide**

## v2.2.2 — 2026-06-14

### ✨ New features

- **Category rail highlight follows your focus**

## v2.2.1 — 2026-06-14

### ✨ New features

- **Search your categories**

## v2.2.0 — 2026-06-14

### ✨ New features

- **Multiple EPG sources**
- **Match a channel to a guide manually**
- **"What's New" before updating**
- **Back up your settings too**
- **Aspect-ratio button in the player**
- **D-pad is now strictly for navigation while watching live**
- **Picture-in-Picture for live TV**
- **Playlists show what's in them**

### 🐛 Fixes

- **Favorites & history survive a re-sync**
- **Hiding a group now hides its channels everywhere**
- **Plays more streams on weak boxes**
- **Movie backdrop no longer looks clipped**
- **Simpler, crash-proof video**

## v2.1.0 — 2026-06-13

### ✨ New features

- **Channel up/down with the remote**
- **TV-friendly text entry**
- **Easier Fire TV install**

## v2.0.1 — 2026-06-14

### ✨ New features

- **Keep the screen awake while watching**
- **Renderer modes**
- **Recovers from a busy decoder**
- **Smoother subtitles, quieter logs**

## v2.0.0 — 2026-06-13

### ✨ New features

- **Playlist-order sorting**
- **Full category names**
- **Content customization (per profile, survives re-syncs)**
- **Custom EPG URL per source**
- **Tune from the Guide**
- **Guide search**
- **Guide lists every channel**
- **Resume, your way**
- **In-app updates**
- **Custom accent colors**
- **Simpler Settings**
- **Selective backup & restore**
- **Restore on first launch**
- **TV-style search bars**
- **About screen**
- **EPG status**
- **Complete backup**

### 🐛 Fixes

- **Runs properly on real TVs**
- **No more freezes (ANRs)**
- **Blank player fixed**
- **Live-drop recovery**
- **Guide fixes**
- **Episode resume actually works now**
- **Crash fixed**
- **Profile PIN locks can now be removed**
- **Restoring a backup keeps you in Backup & Restore**
- **Category rail performance**
- **Layout fixes**
- **Focus fixes**
- **D-pad navigation fixed everywhere**

## v1.0.0 — First public release

### ✨ New features

- Live TV, Movies, Series with folder rail, favorites, history, and per-folder + global search
- Full **EPG guide** (time × channel grid) + now/next in the Live preview
- **libmpv (FFmpeg)**
- Multiple **profiles** with PIN lock & kids flag; sources shareable between profiles
- Offline **downloads** for movies & episodes
- **Backup & Restore**
- Material 3 design (AMOLED dark / light), accent colors, UI zoom, avatars
- Scales to huge playlists (tested ~64k channels / ~169k movies)
