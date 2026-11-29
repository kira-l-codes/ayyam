# Changelog

## 1.4.0 (2026-11-29)

Android and web.

- **More than birthdays.** Four ready-made types: Birthday, Anniversary, Graduation and Remembrance. Add your own with a name, a date label, an icon, a colour and how it counts: Age (years, months, days), Years since (the 9th anniversary), or Countdown (days until a future date). Existing birthdays carry over unchanged.
- **A livelier home page.** The hero card is a pager: swipe, tap the arrows or the dots to turn through your next occasions, with a page-fold animation. Filter chips narrow the list by type. Rows rise in one after another, screens slide between list and detail, buttons press in, and a little confetti drifts on the day itself. All of it respects the reduce-motion setting.
- Reminders and widgets use the type's wording, for example "9th anniversary today".
- Storage moves to version 3 (types and a type per entry). Older data loads as birthdays.

## 1.3.2 (2026-11-28)

Android only.

- **The small widget turns pages.** It flips by itself between your next three birthdays, like turning a calendar page, every few seconds while the home screen is on. Tap it to turn to the next one now. On a birthday it stays on the red Today page. With only one birthday saved it is a single page and a tap opens Ayyam.
- **Wide widget spacing.** With one or two birthdays the rows no longer stretch apart; they sit the same distance as when there are three.

## 1.3.1 (2026-11-28)

Android only.

- **Widgets match the new look.** The small widget is a mini paper calendar page: red month strip, a big serif day number, the name and "In 4 days · Turns 30". On the day itself it turns tomato red with "Today". The wide widget lists the next three birthdays as calendar stubs with the person's colour edge and an "In N days" pill. Both use the same cream, ink and red as the app, and tapping still opens Ayyam.

## 1.3.0 (2026-11-28)

Android and web.

- **A new look: a paper calendar.** Cream pages, dark ink, one tomato red, serif numbers. The next birthday is a big paper page with the month, a huge day number, the name and an "In N days" stamp. The rest of the list sits below it, grouped by month, each row a little calendar stub.
- **Today screen.** On the day itself the page turns red, with paper confetti and a Send wishes button.
- **Send wishes.** On Android it opens the share sheet with a ready message ("Happy birthday, Sam!"). On the web it shares or copies the message.
- **Colour tags.** Pick one of five colours for each person when you add or edit. It shows as a coloured edge on the row and a dot on the detail page. Kept on the device only.
- A clearer detail page: big age, a live countdown in tiles, days lived and the weekday born.
- Everything else stays: reminders, widgets, updates, search, edit, the two-tap delete.

## 1.2.3 (2026-11-28)

Android only.

- **The update card comes back.** "Later" now hides the card only until the next time you open the app or come back to it. While a newer version exists, the card shows on every open.

## 1.2.2 (2026-11-28)

Android only.

- **Updates show up when you open the app.** The check now runs every time the app opens (or you come back to it), not once a day, so the "Version X is available" card appears on its own. It waits at least 3 minutes between checks so reopening quickly does not ask GitHub again, and it says nothing if the network is down. The "Check for updates automatically" switch still turns it off.

## 1.2.1 (2026-11-28)

Android only.

- No visible change. This release exists to try the in-app updater end to end: 1.2.0 finds it, downloads it and installs it over itself.

## 1.2.0 (2026-11-28)

Android only. The web app is updated by reloading the page.

- Update from inside the app. Once a day, when the app opens, it asks GitHub whether a newer release exists. If so, a banner shows on the list ("Version 1.2.0 is available", Update, Later), and the new Updates screen shows the release notes and a "Download and install" button.
- The download is shown with a progress bar and can be cancelled. It is checked (size, SHA-256 from GitHub, package name, newer version, same signing key) before Android's own install screen opens, where the user taps Install once.
- Updates screen, reached from a new row under the list: current version, a switch for automatic checks (on by default), "Check now" and the time of the last check.
- First install of an update asks Android to allow "Install unknown apps" for Ayyam, once.
- New permissions: internet and install packages. The only request the app makes is the update check and the download from GitHub. Nothing else leaves the phone.
- Release notes on GitHub now come from this file.
- Version 1.1.0 and older cannot update themselves: install 1.2.0 by hand once.

## 1.1.0 (2026-11-28)

Android only. The web app has no notifications or widgets.

- Birthday reminders: a notification on the day ("Sarah turns 28 today") and one the day before ("Sarah turns 28 tomorrow"). Each can be turned off, and the time is chosen on the new Notifications screen (default 9:00 AM, both on).
- Notifications screen, reached from a row under the list. Shows what the two notifications will look like.
- Home screen widgets: 2x2 with the nearest birthday ("in 9 days" or "Today"), and 4x2 with the nearest three. Tapping opens the app. They refresh just after midnight and whenever the list changes.
- Designed in Google Stitch, same restrained look.
- New tests for the reminder rules (today, tomorrow, 29 February, New Year, switches, next alarm time) and the widget text.

## 1.0.0 (2026-11-28)

First version.

- List of people sorted by the next birthday, with search. "Today" marks a birthday on the day.
- Detail screen: age in years, exact age in years, months and days, days lived, weekday born, next birthday (date, weekday, turning) and a live countdown.
- Add, edit and delete on the device. Date picker for the date of birth.
- English only, system fonts, one accent colour. Designed in Google Stitch.
- Web app (GitHub Pages, manual deploy) and a signed Android app.
- Shared date test vectors checked by both clients.
