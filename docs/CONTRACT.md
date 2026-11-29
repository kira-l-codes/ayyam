# Contract: what both apps must do the same

If the web and Android apps differ on anything here, that is a bug. `docs/vectors.json` holds the
expected answers and both test suites run every row.

Dates are calendar dates with no time zone. "Today" is the device's local date.

## Age
Take the most whole months that fit between the birth date and today, adding months with the day
clamped to the length of the month (31 Jan + 1 month = 28 Feb). Years = months / 12, months = months
mod 12, days = days from that point to today.
Example: born 31 Jan 2000, today 28 Feb 2026 is 26 years, 1 month, 0 days.

## Next birthday
The first occurrence on or after today in a year after the birth year. A 29 February birthday falls
on 28 February in a common year. Someone born today has age 0 and their next birthday is a year
away: it is not shown as "today".
- Days until = calendar days between today and that date.
- Turning = that year minus the birth year.
- Ring progress = days since the previous birthday / days between the two birthdays. On the birthday
  the ring is full.

## Countdown
Real time from now to midnight at the start of the birthday, in days, hours, minutes and seconds.
It can read one day less than "days until", because "days until" counts calendar days.

## Weekday
Sunday is 0. Both the weekday of birth and of the next birthday are shown.

## Valid dates
A real calendar date, not in the future, year 1900 or later. Errors are `invalid`, `future` or `old`.

## Storage
Saved on the device as `{v, people:[{id,name,y,m,d,color}], selected, lang}`. Entries with an
impossible date are dropped on load. Unreadable storage is kept aside and the app starts empty.
Names are limited to 40 characters and are always shown as plain text.

## Occasion types (1.4.0)

- Every entry has a type: birthday, anniversary, graduation, remembrance, or a custom id. Missing or unknown means birthday.
- Modes: Age (as above), Years (next = next yearly date, turning = the nth occurrence, years = completed years), Countdown (next = the date itself while it is today or later, then nothing to count).
- Only Countdown accepts a future date; Age and Years refuse it. Ordinals are 1st, 2nd, 3rd, 4th, 11th to 13th as th.
- Storage v3: {"v":3,"people":[{..., "type":"id"}],"types":[{"id","name","label","icon","mode","tag"}]}. Entries whose date is invalid for their type are dropped; invalid custom types are dropped.
