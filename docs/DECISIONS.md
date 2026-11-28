# Decisions and notes

## Name (decided 2026-11-28)
Ayyam (أيام, "days"). Repository `ayyam`.

## Same stack as currency-app, different look
Android in Kotlin with Jetpack Compose, web as plain HTML/JS on GitHub Pages, JVM and Node tests,
one `main` branch.

## The look: three tries, the last one stays (2026-11-28)
1. A warm cream/coral/turquoise design made by hand. Rejected.
2. A Google Stitch design with crimson, amber and indigo, display fonts, gradients, a ring and confetti. Rejected as decorative and "AI looking".
3. A second Stitch design asked for restraint: one blue accent (#0058bc), system fonts, no gradients, grouped lists, large title, bottom sheet. Approved. This is what ships.

Scope taken from it: list with search, detail, add/edit with a date picker, empty state.
Left out on purpose: the tabs, bottom navigation, reminders, import from contacts, cloud archival, share
(Stitch added them, they are not real features here), and the Arabic/RTL UI (English only now).
The Stitch HTML was used as the reference for spacing and colours; the apps are hand-written.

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

## Date entry
Web uses the browser's date input. Android uses the Material date picker (year list from 1900). The
date is checked with the shared rules either way, so a bad date still gets a clear message.

## No per-person colour, no language switch
Both were part of the rejected designs. Old saved data that still has those fields loads fine and the
fields are ignored.

## Signing
The Android app is signed with its own key, generated for this project. The key is stored as
repository secrets and backed up by email. It is not in the repo.

## Web is not checked on a real phone yet
Layout was checked in a headless browser at phone size. Confetti timing and touch feel need a real device.
