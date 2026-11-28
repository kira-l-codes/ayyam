# Changelog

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
