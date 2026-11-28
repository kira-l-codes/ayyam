import test from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";
import { readFileSync } from "node:fs";

const require = createRequire(import.meta.url);
const L = require("../logic.js");
const V = JSON.parse(readFileSync(new URL("../../docs/vectors.json", import.meta.url), "utf8"));

for (const c of V.cases) {
  test(`vector ${c.birth} on ${c.today}`, () => {
    const b = L.parseIso(c.birth), t = L.parseIso(c.today), e = c.expect;
    const r = L.describe(b, t);
    assert.deepEqual([r.years, r.months, r.days], [e.years, e.months, e.days]);
    assert.equal(r.daysLived, e.daysLived);
    assert.equal(L.iso(r.next), e.next);
    assert.equal(r.daysUntil, e.daysUntil);
    assert.equal(r.turning, e.turning);
    assert.equal(r.isToday, e.isToday);
    assert.equal(L.iso(r.last), e.last);
    assert.equal(r.weekdayBorn, e.weekdayBorn);
    assert.equal(r.weekdayNext, e.weekdayNext);
    assert.ok(r.progress >= 0 && r.progress <= 1);
  });
}

test("invalid and future dates are refused with the right reason", () => {
  for (const i of V.invalid) {
    const want = i.error;
    const got = L.check({ y: i.y, m: i.m, d: i.d }, L.parseIso(i.today));
    assert.equal(got, want, JSON.stringify(i));
  }
  for (const v of V.valid) assert.equal(L.check({ y: v.y, m: v.m, d: v.d }, L.parseIso(v.today)), null);
});

test("29 February: celebrated on 28 February in a common year, 29 in a leap year", () => {
  const b = { y: 2000, m: 2, d: 29 };
  assert.deepEqual(L.nextBirthday(b, { y: 2027, m: 1, d: 10 }).date, { y: 2027, m: 2, d: 28 });
  assert.deepEqual(L.nextBirthday(b, { y: 2027, m: 3, d: 1 }).date, { y: 2028, m: 2, d: 29 });
});

test("born today: age zero, next birthday is a full year away and not 'today'", () => {
  const t = { y: 2026, m: 11, d: 28 };
  const r = L.describe(t, t);
  assert.equal(r.isToday, false);
  assert.equal(r.daysUntil, 365);
  assert.equal(r.progress, 0);
});

test("birthday today fills the ring", () => {
  const r = L.describe({ y: 2020, m: 9, d: 9 }, { y: 2026, m: 9, d: 9 });
  assert.equal(r.isToday, true);
  assert.equal(r.progress, 1);
});

test("progress grows through the year", () => {
  const b = { y: 2020, m: 9, d: 9 };
  const a = L.describe(b, { y: 2026, m: 10, d: 1 }).progress;
  const c = L.describe(b, { y: 2027, m: 6, d: 1 }).progress;
  assert.ok(a < c);
});

test("sortPeople puts the soonest birthday first", () => {
  const today = { y: 2026, m: 11, d: 28 };
  const list = [
    { name: "B", birth: { y: 1990, m: 3, d: 1 } },
    { name: "A", birth: { y: 1990, m: 12, d: 1 } },
    { name: "C", birth: { y: 1990, m: 11, d: 28 } },
  ];
  assert.deepEqual(L.sortPeople(list, today).map(p => p.name), ["C", "A", "B"]);
});

test("countdown splits a clock difference", () => {
  const next = { y: 2026, m: 12, d: 1 };
  const now = new Date(2026, 10, 29, 22, 30, 15).getTime();
  const c = L.countdown(next, now);
  assert.deepEqual(c, { days: 1, hours: 1, minutes: 29, seconds: 45 });
  assert.deepEqual(L.countdown(next, new Date(2027, 0, 1).getTime()), { days: 0, hours: 0, minutes: 0, seconds: 0 });
});
