# WD

A monochrome ctOS resource terminal. It lists OSINT and ctOS-inspired tools
with external links only, and it has a small tools hub that runs local modules.

## Run

```sh
python3 -m http.server 3001
```

Open <http://localhost:3001>.

## Test

```sh
node --test tests/*.test.mjs
```

## Tools hub

Every tool follows one adapter contract in `src/tools/adapter.js`:

```js
{ id, name, category, capabilities[], status, isAvailable(), launch(input), healthCheck() }
```

Statuses: `integrated`, `needs-config`, `external`, `blocked`. The hub asks the
registry for the status, so no tool can report a status it does not have.

| Tool | Category | Status | What it does |
| --- | --- | --- | --- |
| Profiler (demo) | Direct ctOS Replicas | Integrated | Builds a target card from generated demo data. |
| Catalog search | OSINT Tools | Integrated | Searches the 12 catalog entries offline. |
| Query builder | People Search | Integrated | Builds search strings from fields you enter. |
| Shodan client | Camera Access | Needs config | Calls the official Shodan API with your key. |
| doctorfree/osint, OSINT Framework, Insecam | — | External only | Opens the source site in a new tab. |
| fivem-ctOS, zallaevan/ctOS, blume-ctOS, TSM-061/ctOS | Direct ctOS Replicas | Blocked | No licence, or GPL-3.0, or needs a game server. |
| PeopleScraper, Fugitive | People Search | Blocked | No licence, and a static page cannot run Python. |

Every launch is written to a local audit log (tool id, outcome, time; no input
text). The hub also keeps the one-time lawful-use notice.

## Shodan key

The key is typed into the Shodan module and kept in this browser's local
storage. It is never committed. The app makes one request about every second and
does not proxy or cache the response. Browser CORS access to the API was not
confirmed during this build: if the browser blocks the request, the module
shows the error and stays in `Needs config`.

## Android APK

`wd.apk` is a WebView shell. The site is bundled into the APK, so it works
offline. Minimum Android 7.0 (API 24); target API 34.

Build (needs JDK 17 and Android SDK build-tools 34 plus platform 34):

```sh
export JAVA_HOME=/path/to/jdk
export ANDROID_SDK=/path/to/sdk
bash scripts/build-apk.sh
```

Install:

```sh
adb install -r wd.apk
```

The build makes its own signing key on first run, at
`~/.wd-android/wd-release.keystore`, with a random password in
`~/.wd-android/wd-release.pass`. The key stays out of the repo. Back up both
files: a new key cannot update the installed app. Set `WD_KEYSTORE` to use a
key in another folder. The build was not tried on a phone here; only the APK
contents, signature and bundled page were checked.

## Structure

- `index.html` — app shell, boot splash, HUD readouts, tools hub
- `src/app.js` — filtering, sorting, rendering and visual effects
- `src/data/resources.js` — the resource catalog data
- `src/theme/tokens.css` — monochrome colours, type, spacing and keyframes
- `src/styles.css` — the ctOS interface styles
- `src/ui/` — MatrixBackground, ScrambleText, GlitchText, ScanlineOverlay, HudPanel
- `src/tools/` — adapter, registry, tool modules and the hub UI
- `tests/` — catalog and tool adapter tests
- `android/` — manifest, activity, resources, icon
- `scripts/` — offline asset bundler and APK build
- `THIRD-PARTY-LICENSES.md` — audit table, licences, pinned commits
