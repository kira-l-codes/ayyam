import test from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";
import { readFileSync } from "node:fs";

const dir = new URL("../", import.meta.url);
const html = readFileSync(new URL("index.html", dir), "utf8").replace(/<script src="[^"]+"><\/script>/g, "");
const logicSrc = readFileSync(new URL("logic.js", dir), "utf8");
const appSrc = readFileSync(new URL("app.js", dir), "utf8");

// A page with a fixed clock (28 Nov 2026, noon) and, optionally, a storage that survives a reload.
async function open({ now = new Date(2026, 10, 28, 12, 0, 0), store = {}, lang = "en-US" } = {}) {
  const dom = new JSDOM(html, { runScripts: "outside-only", url: "https://example.test/", pretendToBeVisual: true });
  const w = dom.window;
  Object.defineProperty(w.navigator, "language", { value: lang });
  w.AYYAM_NOW = () => now.getTime();
  for (const k of Object.keys(store)) w.localStorage.setItem(k, store[k]);
  w.HTMLCanvasElement.prototype.getContext = () => null;
  w.setInterval = () => 0; // no live ticking in tests, so the process can exit
  w.eval(logicSrc);
  w.eval(appSrc);
  if (w.document.readyState === "loading") await new Promise(r => w.document.addEventListener("DOMContentLoaded", r));
  return w;
}
const $ = (w, id) => w.document.getElementById(id);
function addPerson(w, name, date) {
  $(w, "add").click();
  $(w, "name").value = name;
  $(w, "date").value = date;
  $(w, "form").dispatchEvent(new w.Event("submit", { cancelable: true, bubbles: true }));
}

test("first launch shows the empty prompt and no list", async () => {
  const w = await open();
  assert.ok($(w, "hero").classList.contains("empty"));
  assert.equal($(w, "list").children.length, 0);
});

test("adding a person shows age, next birthday and the countdown", async () => {
  const w = await open();
  addPerson(w, "Sam", "2020-09-09");
  assert.equal($(w, "age-num").textContent, "34");
  assert.match($(w, "age-detail").textContent, /2 months and 19 days/);
  assert.match($(w, "next-date").textContent, /Thursday|Wednesday/);
  assert.match($(w, "next-date").textContent, /9 September 2027/);
  assert.match($(w, "next-date").textContent, /turning 35/);
  assert.match($(w, "chip-born").textContent, /Wednesday/);
  assert.match($(w, "chip-lived").textContent, /2,271/);
  assert.equal($(w, "tiles").children.length, 4);
  assert.equal($(w, "sheet").hidden, true);
});

test("the countdown tiles are right to the second", async () => {
  const w = await open({ now: new Date(2026, 10, 29, 22, 30, 15) });
  addPerson(w, "A", "2000-12-01");
  const t = [...$(w, "tiles").children].map(c => c.querySelector("b").textContent);
  assert.deepEqual(t, ["01", "01", "29", "45"]);
});

test("empty name, bad, future and missing dates are refused with a message", async () => {
  const w = await open();
  addPerson(w, "", "1990-01-01");
  assert.equal($(w, "error").hidden, false);
  addPerson(w, "X", "");
  assert.match($(w, "error").textContent, /Pick a date/);
  addPerson(w, "X", "2027-01-01");
  assert.match($(w, "error").textContent, /future/);
  addPerson(w, "X", "1899-12-31");
  assert.match($(w, "error").textContent, /1900/);
  addPerson(w, "X", "2023-02-29");
  assert.match($(w, "error").textContent, /Pick a date/); // a date input drops 29 Feb 2023 itself
  assert.equal($(w, "list").children.length, 0);
});

test("people survive a reload and are sorted by the next birthday", async () => {
  const w = await open();
  addPerson(w, "Late", "1990-03-01");
  addPerson(w, "Soon", "1990-12-05");
  const saved = w.localStorage.getItem("ayyam.v1");
  const w2 = await open({ store: { "ayyam.v1": saved } });
  const names = [...w2.document.querySelectorAll(".card-name")].map(n => n.textContent);
  assert.deepEqual(names, ["Soon", "Late"]);
});

test("tapping a card moves the hero to that person", async () => {
  const w = await open();
  addPerson(w, "One", "1990-03-01");
  addPerson(w, "Two", "2001-12-05");
  const card = [...w.document.querySelectorAll(".card")].find(c => c.querySelector(".card-name").textContent === "One");
  card.click();
  assert.equal($(w, "age-num").textContent, "36");
  assert.match($(w, "hero").textContent, /One/);
});

test("delete needs a second tap", async () => {
  const w = await open();
  addPerson(w, "Gone", "1990-03-01");
  const del = () => w.document.querySelector('[data-act="del"]');
  del().click();
  assert.equal(w.document.querySelectorAll(".card").length, 1);
  del().click();
  assert.equal(w.document.querySelectorAll(".card").length, 0);
  assert.ok($(w, "hero").classList.contains("empty"));
});

test("edit keeps the person and changes the date", async () => {
  const w = await open();
  addPerson(w, "Edit", "1990-03-01");
  w.document.querySelector('[data-act="edit"]').click();
  assert.equal($(w, "date").value, "1990-03-01");
  $(w, "date").value = "1991-03-01";
  $(w, "form").dispatchEvent(new w.Event("submit", { cancelable: true, bubbles: true }));
  assert.equal(w.document.querySelectorAll(".card").length, 1);
  assert.equal($(w, "age-num").textContent, "35");
});

test("birthday today shows the banner and a full ring", async () => {
  const w = await open({ now: new Date(2026, 8, 9, 9, 0, 0) });
  addPerson(w, "Sam", "2020-09-09");
  assert.ok($(w, "banner"));
  assert.equal($(w, "age-num").textContent, "34");
  assert.equal($(w, "bar").getAttribute("data-target"), "0.00");
  assert.ok(w.document.querySelector(".card.today"));
});

test("language switch flips direction and the words", async () => {
  const w = await open({ lang: "ar-LB" });
  assert.equal(w.document.documentElement.dir, "rtl");
  addPerson(w, "سام", "2020-09-09");
  assert.match($(w, "age-detail").textContent, /شهر/);
  $(w, "lang").click();
  assert.equal(w.document.documentElement.dir, "ltr");
  assert.match($(w, "age-detail").textContent, /months/);
  assert.equal(JSON.parse(w.localStorage.getItem("ayyam.v1")).lang, "en");
});

test("corrupt storage starts clean and keeps the old text aside", async () => {
  const w = await open({ store: { "ayyam.v1": "{not json" } });
  assert.ok($(w, "hero").classList.contains("empty"));
  assert.equal(w.localStorage.getItem("ayyam.v1.unreadable"), "{not json");
});

test("a stored entry with an impossible date is dropped, the rest stay", async () => {
  const good = { id: "a", name: "Ok", y: 2000, m: 1, d: 1, color: "#FF6B57" };
  const bad = { id: "b", name: "Bad", y: 2001, m: 2, d: 30, color: "#FF6B57" };
  const w = await open({ store: { "ayyam.v1": JSON.stringify({ v: 1, people: [good, bad], selected: "b", lang: "en" }) } });
  assert.equal(w.document.querySelectorAll(".card").length, 1);
  assert.match($(w, "hero").textContent, /Ok/);
});

test("names are shown as text, never as markup", async () => {
  const w = await open();
  addPerson(w, "<img src=x onerror=alert(1)>", "1990-03-01");
  assert.equal(w.document.querySelectorAll("img").length, 0);
  assert.match(w.document.querySelector(".card-name").textContent, /<img/);
});

test("an age that is a whole number of years says so instead of '0 days'", async () => {
  const w = await open({ now: new Date(2026, 8, 9, 9, 0, 0) });
  addPerson(w, "Sam", "2020-09-09");
  assert.match($(w, "age-detail").textContent, /to the day/);
});

test("search narrows the list and the month chip keeps only this month's birthdays", async () => {
  const w = await open();
  addPerson(w, "Maya", "1990-12-05");
  addPerson(w, "Omar", "1990-03-01");
  assert.equal($(w, "tools").hidden, false);
  $(w, "search").value = "oma";
  $(w, "search").dispatchEvent(new w.Event("input", { bubbles: true }));
  assert.deepEqual([...w.document.querySelectorAll(".card-name")].map(n => n.textContent), ["Omar"]);
  $(w, "search").value = "";
  $(w, "search").dispatchEvent(new w.Event("input", { bubbles: true }));
  $(w, "month").click(); // 28 Nov 2026: only December is next, so nobody is in November
  assert.equal(w.document.querySelectorAll(".card-name").length, 0);
  assert.match($(w, "list").textContent, /Nobody matches/);
});

test("the colour picked in the form is kept, and the preview shows age and days to go", async () => {
  const w = await open();
  $(w, "add").click();
  $(w, "date").value = "2020-09-09";
  $(w, "date").dispatchEvent(new w.Event("input", { bubbles: true }));
  assert.match($(w, "preview").textContent, /6 years old/);
  w.document.querySelectorAll(".swatch")[2].click();
  $(w, "name").value = "Col";
  $(w, "form").dispatchEvent(new w.Event("submit", { cancelable: true, bubbles: true }));
  assert.equal(JSON.parse(w.localStorage.getItem("ayyam.v1")).people[0].color, "#4A40E0");
});
