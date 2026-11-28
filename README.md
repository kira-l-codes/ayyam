# Ayyam (أيام)

Enter a birthday. Ayyam shows the age in years, months and days, a live countdown to the next
birthday, the weekday it falls on, and how many days that person has lived. People are saved on the
device, sorted by who is next. Arabic and English, light and warm.

- **Web:** https://kira-l-codes.github.io/ayyam/
- **Android:** download `app-release.apk` from the latest [release](https://github.com/kira-l-codes/ayyam/releases/latest)

## What it does

- Age as whole years, months and days, with a ring that fills as the next birthday gets closer.
- Countdown in days, hours, minutes and seconds to midnight at the start of the birthday.
- On the birthday: a banner, a full ring and confetti.
- A saved list of people, each with their own colour. Add, edit and delete (delete asks twice).
- Arabic (right to left) and English, switchable in the app.
- Everything stays on the device. No account, no network calls, no analytics.

## Layout

| Path | What |
| --- | --- |
| `web/` | The web app: `index.html`, `style.css`, `logic.js` (date math), `app.js` (screens, storage) |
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

Only `main`. Merging to `main` publishes the web app after the tests pass.
