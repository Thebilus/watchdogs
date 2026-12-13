# Third-party licences and audit

Audit date: 2026-12-13. No third-party code is copied into this app. This file
records the audit, the pinned commit and the integration decision for each
project. The source lines below are licence facts, not instructions.

## Audit table

| Repo | Licence (SPDX) | Language | Kind | Strategy | Feasibility | Pinned SHA | Result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| XJMLN/fivem-ctOS | None (all rights reserved) | Lua | FiveM game-server resource | D | none | `4d8ca9ceadbb` | Blocked. No licence; needs a FiveM server. Profiler demo rebuilds the idea. |
| zallaevan/ctOS | None | none detected | Web/UI replica | D | low | `a43362bd6cde` | Blocked. No licence file. |
| 0nsec/blume-ctOS | None | none detected | IoT security web project | D | low | `e7d90ab81b05` | Blocked. No licence; scanner must not target unknown networks. |
| TSM-061/ctOS | GPL-3.0 | QML | Desktop UI | D | medium | `06e67f79417e` | Blocked. Copyleft; copying would relicense this app. |
| doctorfree/osint | MIT | Markdown | Curated list | D | high | `85fbad3515bd` | External link. Not vendored. |
| lockfale/OSINT-Framework | MIT | JavaScript | Taxonomy web UI | D | medium | `08720d5b594c` | External link. Not imported. |
| HelloByeLetsNot/PeopleScraper | None | Python | Desktop GUI | D | low | `7dba093f3666` | Blocked. No licence; needs a Python runtime. |
| osintshifu/querytool (was oryon-osint/querytool) | None | HTML | Google Sheets framework | A (new code) | medium | `1c154e307941` | Query builder reimplemented from scratch. No sheet or code copied. |
| RetroPackets/Fugitive | None | Python | OSINT desktop tool | D | low | `5ecb711a117e` | Blocked. No licence; needs a Python runtime. |
| Insecam (website) | No licence, no API | — | Camera directory | D | none | — | External only. The app does not crawl it. |
| Shodan (API) | Commercial API terms | — | API service | C | high | — | Client in `src/tools/shodan.js`. Key entered by the user. |

GEOINT camera tools: no canonical repository could be confirmed. It stays an
unresolved catalog placeholder and is not integrated.

## What is vendored

Nothing. Every module in `src/tools/` is new code written for this app. The
fonts (Rajdhani, Share Tech Mono) come from Google Fonts under the SIL Open
Font License; the Android build downloads them into the APK, so they stay
visible in `android/assets/www/fonts`.

## Runtime dependencies

None. The app uses the browser platform and Node's built-in test runner only.

## Licences of this app

The app code is original work. No signing key is in the repo. The build makes a
private key on the build machine at `~/.wd-android/wd-release.keystore` and
ignores that file. Each machine signs with its own key, so keep the key and its
password file if you want to update an installed app.

## Update procedure

To audit a project again, note its commit SHA, read its `LICENSE`, and repeat
the decision above. Do not add copied code unless the licence allows it and a
notice is added to this file.
