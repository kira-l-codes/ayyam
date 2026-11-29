# Decisions and notes

## Name (decided 2026-11-28)
Ayyam (أيام, "days"). Repository `ayyam`.

## Same stack as currency-app, different look
Android in Kotlin with Jetpack Compose, web as plain HTML/JS on GitHub Pages, JVM and Node tests,
one `main` branch.

## The look: three tries, the last one stays (2026-11-28)
1. A warm cream/coral/turquoise design made by hand. Rejected.
2. A Google Stitch design with crimson, amber and indigo, display fonts, gradients, a ring and confetti. Rejected as decorative and "AI looking".
3. A second Stitch design asked for restraint: one blue accent (#0058bc), system fonts, no gradients, grouped lists, large title, bottom sheet. Approved for 1.0 to 1.2.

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

## Reminders use AlarmManager, not WorkManager
One daily inexact alarm (`setAndAllowWhileIdle`) at the chosen time, re-armed each time it fires and
after boot, app update, a clock or time-zone change, and any change in the app. Inexact means it can
be a few minutes late, which is fine for a birthday, and it needs no special permission. WorkManager
would add a dependency for the same result. Alternative: exact alarms, rejected because Android 14
asks the user to grant them.

## The notice is chosen on the day
The alarm only wakes the app. What to say is decided from the list and today's date at that moment,
so an edit made after the alarm was set cannot produce a stale message. The same rules run in
`Reminders.notices` and are unit tested.

## Notification permission
Android 13 and later needs the user's yes. The app asks once after the first save, and again when the
user turns reminders on. If it is refused, the Notifications screen still works but nothing is shown.

## Widgets use plain RemoteViews, not Glance
Two small layouts and no new dependency. Glance is more code and another library to keep current for
a card with four lines of text. RemoteViews also cannot inflate a plain `View`, so spacers and
dividers are `FrameLayout`.

## Widgets refresh once a day
A second alarm just after midnight moves "in 2 days" to "Tomorrow". They also refresh when the list
changes. `updatePeriodMillis` is 0, so the system does no extra updates.

## Reminders are Android only
The web app would need a server or an open tab to remind anyone, and it has neither.

## Public repository (2026-11-28)
The repository is public. Test data uses made-up people and dates only, and no keys or personal data are
in the code or the history. Pages publishes the web app on every push that touches `web/`.

## In-app updates (2026-11-28)
Android cannot install an app silently, so the app downloads the APK and opens the system install
screen; the user taps Install once. The first time, Android also asks to allow "Install unknown apps"
for Ayyam. The app never installs anything without that tap.

The check is one request to the GitHub API for the latest release, on every app open (and when you come back to it), at most once every 3 minutes,
on by default with a switch. It is the app's only network use, so the README no longer says "no
network calls". GitHub sees the phone's IP address, nothing else is sent.

The download must come from this repository's releases over https, match the size and SHA-256 that
GitHub reports, be the same package, have a higher version code and carry the same signing key. If
GitHub gives no checksum the other checks still run, and Android refuses a different key on its own.
Alternatives rejected: PackageInstaller sessions (more code, still needs the user's tap for a
normal app), a Play Store listing (not wanted), a self-hosted update server (another thing to run).

Versions up to 1.1.0 have no updater, so 1.2.0 is installed by hand once.

## Update check on every open (decided 2026-11-28)
The owner opened the app after a release and saw nothing until he pressed Check now, because the check ran once a day. It now runs each time the app opens or comes to the front, with a 3 minute gap so quick reopening does not repeat the request. GitHub allows 60 unauthenticated requests an hour per address, far above this. A network failure shows nothing. The switch in Updates still turns it off.

## Update card returns on every open (decided 2026-11-28)
The owner wants to be reminded each time. "Later" hides the card only until the next app open or return, counted by the updater (a counter that changes on every resume), not for the rest of the process. The card stays out of the way while the Updates screen is open.

## 1.3.0: paper-calendar redesign
The blue grouped-list look was called flat and generic. A third Stitch design, "Ayyam Tactile Ephemera", was approved: paper pages, ink, tomato red, serif numerals (system serif font, no font files), a hero page for the next birthday, a list grouped by month, a red Today page with confetti.
Three additions were approved with it: Send wishes (share sheet on Android, share or copy on web), a colour tag per person (5 colours, a `tag` number in the stored person, ignored by older versions), and the Today screen.
Kept from before: the Material date picker, reminders, widgets, the updater, search and the two-tap delete. Stitch extras (search icons, "Close kin" text, wheel pickers) were not built.

## 1.3.1: widgets in the paper-calendar look
The owner approved a Stitch design for the widgets. Small: a mini calendar page (red month strip, big serif day, name, "In N days · Turns N"); on the day itself the whole widget is tomato red with "Today". Wide: the next three as calendar stubs with the person's colour edge and an "In N days" pill, "Today" in red. Same cream, ink and red as the app, system serif font. Still plain RemoteViews, so no confetti and no custom fonts. Stitch's small calendar icon on the wide widget is not a feature and was dropped; dividers are plain thin lines, since RemoteViews cannot draw dotted ones reliably.

## 1.3.2: the small widget turns pages
The owner asked for a moving widget. Android widgets cannot run real animations of their own, but a ViewFlipper inside RemoteViews can, because the launcher runs it. So the small widget holds up to three pages (the next three birthdays) and the launcher turns one every 6 seconds with a fold-up / drop-down scale animation. The launcher only runs it while the home screen is showing and the screen is on, so it costs no battery in the app and no alarm or service. A tap sends a tiny broadcast that calls showNext through a partial update, so the tap flips instead of opening the app (with one page it still opens the app). When anyone's birthday is today the widget shows only those pages and does not cycle to other days, so Today stays red. Cannot be tested on the JVM: the animation itself. CI only checks the three pages, the 6 second interval and auto-start. Wide widget: missing rows are INVISIBLE rather than GONE when the list is not empty, so each row keeps a third of the height.

## 1.4.0: occasion types

- Types are a small registry: four presets plus user-made custom types. An entry stores a type id; an unknown or missing id means birthday, so old data needs no migration step.
- Three count modes cover every case: Age (birth dates), Years since (anniversaries, graduations, remembrances), Countdown (a future date, which is the only mode that allows one).
- A custom type can be deleted only while unused, and its mode is locked while entries use it, so no saved entry can change meaning.
- The home hero is a pager over the next five occasions instead of a single card. Motion is short and calm, and is switched off under reduce-motion.
- Android and web share the rules through docs/vectors.json (countdown, ordinals, valid and invalid countdown dates).
