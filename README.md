# Ayyam (أيام)

Enter a birthday. Ayyam shows the age in years, months and days, a live countdown to the next
birthday, the weekday it falls on, and how many days that person has lived. People are saved on the
device, sorted by who is next. A plain, native-looking app: system fonts, one blue accent.

- **Web:** GitHub Pages, switched on when the project goes public (the deploy workflow is manual until then)
- **Android:** download `app-release.apk` from the latest [release](https://github.com/kira-l-codes/ayyam/releases/latest)

## What it does

- A list of people sorted by the next birthday, with search. Each row shows the age they turn and "in N days", or "Today".
- A detail screen: age in years, then exact age (years, months, days), days lived, the weekday born, the next birthday (date, weekday, turning) and a live countdown in days, hours, minutes and seconds.
- Add and edit with a date picker (the browser's on the web, Material on Android). Delete asks twice.
- Android only: birthday reminders (on the day and a day before, at a time you choose) and two home screen widgets (nearest birthday, nearest three).
- English only. Everything stays on the device. No account, no network calls, no analytics.

The look comes from Google Stitch (project "Ayyam Birthday Tracker"): grouped lists, large title, one accent colour (#0058bc).

## Layout

| Path | What |
| --- | --- |
| `web/` | The web app: `index.html`, `style.css`, `logic.js` (date math), `app.js` (screens, storage), no dependencies and no fonts to load |
| `app/` | The Android app (Kotlin, Jetpack Compose) |
| `docs/CONTRACT.md` | The date rules both apps follow |
| `docs/vectors.json` | Expected answers for 41 date cases, read by both test suites |
| `docs/DECISIONS.md` | Why things are the way they are |

## Tests

```
cd web && npm ci && npm test        # date math, vectors and the whole page (jsdom)
./gradlew :app:testDebugUnitTest    # the same vectors on Android, plus storage and screen captures
```

`docs/gen_vectors.py` regenerates `docs/vectors.json` from plain Python dates, independent of both apps.

## Releasing the Android app

Push a tag like `v1.0.0`. The `Release APK` workflow runs the tests, builds the signed APK and
attaches it, with screen captures, to the release. The signing key is stored as repository secrets
and is never in the repo. Keep the key backup: an update only installs over an older version if it
is signed with the same key.

## Single branch

Only `main`. Tests run on every push. Publishing the web app to Pages is a manual run of the `web` workflow for now.
