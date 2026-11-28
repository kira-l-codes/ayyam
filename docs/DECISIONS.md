# Decisions and notes

## Name (decided 2026-11-28)
Ayyam (أيام, "days"). Repository `ayyam`.

## Same stack as currency-app, different look
Android in Kotlin with Jetpack Compose, web as plain HTML/JS on GitHub Pages, JVM and Node tests,
one `main` branch. The look is deliberately not currency-app's: light and warm (cream, coral, sun
yellow, turquoise), a very large age number inside a ring, a coloured card per person.

## First version is small
Date in, age and countdown out, a saved list. Reminders (notifications before a birthday) are left
for later and only if the first version gets used.

## One set of test vectors
`docs/vectors.json` is written by `docs/gen_vectors.py` using plain Python dates and brute force, so
it does not share code with either app. Both apps run every row. The wrong age is the one thing
that would make the app useless, so that is what the tests guard hardest.

## 29 February
Celebrated on 28 February in common years (what `java.time` does too). Alternative was 1 March.

## Countdown vs "days until"
The tiles count real time to midnight at the start of the birthday. The card text counts calendar
days. They can differ by one, and that is intended.

## Local only
No account, no server, no analytics. Data lives in the browser's storage or the app's preferences.
Clearing site data or uninstalling the app removes the list. There is no export yet.

## Android date entry
Three number fields (day, month, year) instead of the system date picker: it works the same on every
phone, is easy to test, and typing a birth year is faster than scrolling to 1992.

## Signing
The Android app is signed with its own key, generated for this project. The key is stored as
repository secrets and backed up by email. It is not in the repo.

## Web is not checked on a real phone yet
Layout was checked in a headless browser at phone size. Confetti timing and touch feel need a real device.
