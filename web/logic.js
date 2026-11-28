/* Ayyam date math. Pure functions, no DOM, no clock: "today" is always passed in.
   The rules are written down in docs/CONTRACT.md and checked against docs/vectors.json,
   which the Android app reads too. Dates are {y, m, d} with m = 1..12. */
(function (root) {
  "use strict";

  var MIN_YEAR = 1900;

  function isLeap(y) { return (y % 4 === 0 && y % 100 !== 0) || y % 400 === 0; }

  function daysInMonth(y, m) {
    return [31, isLeap(y) ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31][m - 1];
  }

  // Whole days since 1970-01-01, UTC based so daylight saving can never shift a day.
  function dayNumber(dt) { return Math.round(Date.UTC(dt.y, dt.m - 1, dt.d) / 86400000); }

  function cmp(a, b) { return dayNumber(a) - dayNumber(b); }

  function weekday(dt) { return new Date(Date.UTC(dt.y, dt.m - 1, dt.d)).getUTCDay(); } // 0 = Sunday

  function iso(dt) {
    var p = function (n, w) { return String(n).padStart(w, "0"); };
    return p(dt.y, 4) + "-" + p(dt.m, 2) + "-" + p(dt.d, 2);
  }

  function parseIso(s) {
    var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(s || ""));
    return m ? { y: +m[1], m: +m[2], d: +m[3] } : null;
  }

  // 1 January 2000 + 1 month = 1 February; 31 January + 1 month = 28/29 February (clamped).
  function addMonths(dt, n) {
    var t = dt.y * 12 + (dt.m - 1) + n;
    var y = Math.floor(t / 12), m = (t % 12) + 1;
    return { y: y, m: m, d: Math.min(dt.d, daysInMonth(y, m)) };
  }

  // The birthday in year y. A 29 February birthday falls on 28 February in a common year.
  function occurrence(birth, y) {
    return { y: y, m: birth.m, d: Math.min(birth.d, daysInMonth(y, birth.m)) };
  }

  // Returns null when fine, otherwise "invalid" | "future" | "old".
  function check(dt, today) {
    if (!dt || !Number.isInteger(dt.y) || !Number.isInteger(dt.m) || !Number.isInteger(dt.d)) return "invalid";
    if (dt.m < 1 || dt.m > 12 || dt.d < 1 || dt.y < 1 || dt.y > 9999) return "invalid";
    if (dt.d > daysInMonth(dt.y, dt.m)) return "invalid";
    if (cmp(dt, today) > 0) return "future";
    if (dt.y < MIN_YEAR) return "old";
    return null;
  }

  // Age as whole years, months and days: the most whole months that fit, then the leftover days.
  function age(birth, today) {
    var months = (today.y - birth.y) * 12 + (today.m - birth.m);
    if (cmp(addMonths(birth, months), today) > 0) months -= 1;
    var anchor = addMonths(birth, months);
    return {
      years: Math.floor(months / 12),
      months: months % 12,
      days: dayNumber(today) - dayNumber(anchor),
      daysLived: dayNumber(today) - dayNumber(birth)
    };
  }

  // The next birthday on or after today, always in a year after the birth year.
  function nextBirthday(birth, today) {
    var y = Math.max(today.y, birth.y + 1);
    var next = occurrence(birth, y);
    if (cmp(next, today) < 0) { y += 1; next = occurrence(birth, y); }
    var last = y - 1 > birth.y ? occurrence(birth, y - 1) : { y: birth.y, m: birth.m, d: birth.d };
    var span = dayNumber(next) - dayNumber(last);
    var done = dayNumber(today) - dayNumber(last);
    return {
      date: next,
      last: last,
      daysUntil: dayNumber(next) - dayNumber(today),
      turning: next.y - birth.y,
      isToday: cmp(next, today) === 0,
      progress: span > 0 ? Math.min(1, Math.max(0, done / span)) : 0,
      weekday: weekday(next)
    };
  }

  // Everything the screens need about one person.
  function describe(birth, today) {
    var a = age(birth, today);
    var n = nextBirthday(birth, today);
    return {
      years: a.years, months: a.months, days: a.days, daysLived: a.daysLived,
      next: n.date, last: n.last, daysUntil: n.daysUntil, turning: n.turning,
      isToday: n.isToday, progress: n.isToday ? 1 : n.progress,
      weekdayBorn: weekday(birth), weekdayNext: n.weekday
    };
  }

  // Soonest birthday first; ties keep name order so the list never jumps around.
  function sortPeople(people, today) {
    return people.slice().map(function (p) {
      return { p: p, n: nextBirthday(p.birth || { y: p.y, m: p.m, d: p.d }, today).daysUntil };
    }).sort(function (a, b) {
      return a.n - b.n || String(a.p.name).localeCompare(String(b.p.name));
    }).map(function (x) { return x.p; });
  }

  // Time left to midnight at the start of the birthday, from a real clock reading.
  function countdown(next, nowMs) {
    var ms = new Date(next.y, next.m - 1, next.d).getTime() - nowMs;
    if (ms < 0) ms = 0;
    var s = Math.floor(ms / 1000);
    return { days: Math.floor(s / 86400), hours: Math.floor(s / 3600) % 24, minutes: Math.floor(s / 60) % 60, seconds: s % 60 };
  }

  var api = {
    MIN_YEAR: MIN_YEAR, isLeap: isLeap, daysInMonth: daysInMonth, dayNumber: dayNumber, cmp: cmp,
    weekday: weekday, iso: iso, parseIso: parseIso, addMonths: addMonths, occurrence: occurrence,
    check: check, age: age, nextBirthday: nextBirthday, describe: describe, sortPeople: sortPeople,
    countdown: countdown
  };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.AyyamLogic = api;
})(typeof window !== "undefined" ? window : globalThis);
