# Ayyam (أيام)

Enter a birthday. Ayyam shows the age in years, months and days, a live countdown to the next
birthday, the weekday it falls on, and how many days that person has lived. People are saved on the
device, sorted by who is next. A paper-calendar look: cream pages, dark ink, one tomato red, system serif numbers.

- **Web:** https://kira-l-codes.github.io/ayyam/
- **Android:** download `app-release.apk` from the latest [release](https://github.com/kira-l-codes/ayyam/releases/latest)

## What it does

- Occasion types: Birthday, Anniversary, Graduation, Remembrance, and your own custom types (Age, Years since or Countdown). A pager hero card, type filter chips and gentle animations.
- A list of people sorted by the next birthday, with search. Each row shows the age they turn and "in N days", or "Today".
- A detail screen: age in years, then exact age (years, months, days), days lived, the weekday born, the next birthday (date, weekday, turning) and a live countdown in days, hours, minutes and seconds.
- Add and edit with a date picker (the browser's on the web, Material on Android). Delete asks twice.
- Android only: birthday reminders (on the day and a day before, at a time you choose) and two home screen widgets in the same paper-calendar look (the small one turns pages through the next three birthdays, tap to turn; the wide one lists the nearest three).
- Android only: update from inside the app. The app asks GitHub each time it opens, at most every 3 minutes (switch in Updates), whether a newer release exists and installs it after the user confirms.
- English only. Everything stays on the device. No account, no analytics. The only network request is the update check and download from this repository's releases (Android).

The look comes from Google Stitch (project "Ayyam Birthday Tracker App", style "Ayyam Tactile Ephemera"): a paper page for the next birthday, a list grouped by month, a red Today page, tomato red (#d63a22) on cream (#f5eddd). Each person can carry one of five colour tags, kept on the device.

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

Only `main`. Tests run on every push. A push to `main` that changes `web/` publishes the web app to GitHub Pages.
