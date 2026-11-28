import test from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";
import { readFileSync } from "node:fs";

const dir = new URL("../", import.meta.url);
const html = readFileSync(new URL("index.html", dir), "utf8").replace(/<script src="[^"]+"><\/script>/g, "");
const logicSrc = readFileSync(new URL("logic.js", dir), "utf8");
const appSrc = readFileSync(new URL("app.js", dir), "utf8");

// A page with a fixed clock (28 Nov 2026, noon) and, optionally, a storage that survives a reload.
async function open({ now = new Date(2026, 10, 28, 12, 0, 0), store = {} } = {}) {
  const dom = new JSDOM(html, { runScripts: "outside-only", url: "https://example.test/", pretendToBeVisual: true });
  const w = dom.window;
  w.AYYAM_NOW = () => now.getTime();
  for (const k of Object.keys(store)) w.localStorage.setItem(k, store[k]);
  w.setInterval = () => 0; // no live ticking in tests, so the process can exit
  w.scrollTo = () => {};
  w.eval(logicSrc);
  w.eval(appSrc);
  if (w.document.readyState === "loading") await new Promise(r => w.document.addEventListener("DOMContentLoaded", r));
  return w;
}
const $ = (w, id) => w.document.getElementById(id);
const names = w => [...w.document.querySelectorAll("#list .name")].map(n => n.textContent);
function submitSheet(w) { $(w, "form").dispatchEvent(new w.Event("submit", { cancelable: true, bubbles: true })); }
function addPerson(w, name, date) {
  $(w, "add").click();
  $(w, "name").value = name;
  $(w, "date").value = date;
  submitSheet(w);
}
const openFirst = w => w.document.querySelector("#list .person").click();

test("first launch shows the empty state and no list or search", async () => {
  const w = await open();
  assert.equal($(w, "hero").hidden, false);
  assert.match($(w, "hero").textContent, /No birthdays yet/);
  assert.equal($(w, "list").children.length, 0);
  assert.equal($(w, "search-wrap").hidden, true);
});

test("adding a person puts a row in the list with age, date and days to go", async () => {
  const w = await open();
  addPerson(w, "Sam", "2020-09-09");
  assert.equal($(w, "sheet").hidden, true);
  assert.equal($(w, "hero").hidden, true);
  const row = w.document.querySelector("#list .person");
  assert.match(row.textContent, /Sam/);
  assert.match(row.textContent, /Turns 7/);
  assert.match(row.textContent, /Thursday, 9 Sept/);
  assert.match(row.querySelector(".due").textContent, /in 285 days/);
  assert.equal($(w, "footer").textContent, "1 birthday saved");
});

test("the detail screen shows exact age, days lived, next birthday and the countdown", async () => {
  const w = await open();
  addPerson(w, "Sam", "2020-09-09");
  openFirst(w);
  assert.equal($(w, "detail-view").hidden, false);
  assert.equal($(w, "list-view").hidden, true);
  assert.equal($(w, "age-num").textContent, "6 years");
  assert.equal($(w, "age-exact").textContent, "6 years, 2 months, 19 days");
  assert.equal($(w, "days-lived").textContent, "2,271 days");
  assert.equal($(w, "born-on").textContent, "Wednesday");
  assert.equal($(w, "next-date").textContent, "9 September 2027");
  assert.equal($(w, "next-day").textContent, "Thursday");
  assert.equal($(w, "next-turning").textContent, "7");
  assert.match($(w, "countdown").textContent, /^28[45]d \d\dh 00m 00s$/);
  $(w, "back").click();
  assert.equal($(w, "list-view").hidden, false);
});

test("the countdown is right to the second", async () => {
  const w = await open({ now: new Date(2026, 10, 29, 22, 30, 15) });
  addPerson(w, "A", "2000-12-01");
  openFirst(w);
  assert.equal($(w, "countdown").textContent, "1d 01h 29m 45s");
});

test("empty name, bad, future and missing dates are refused with a message", async () => {
  const w = await open();
  addPerson(w, "", "1990-01-01");
  assert.match($(w, "error").textContent, /Type a name/);
  addPerson(w, "X", "");
  assert.match($(w, "error").textContent, /Pick a date/);
  addPerson(w, "X", "2027-01-01");
  assert.match($(w, "error").textContent, /future/);
  addPerson(w, "X", "1899-12-31");
  assert.match($(w, "error").textContent, /1900/);
  addPerson(w, "X", "2023-02-29");
  assert.match($(w, "error").textContent, /Pick a date/); // a date input drops 29 Feb 2023 itself
  assert.equal($(w, "list").children.length, 0);
  assert.equal($(w, "sheet").hidden, false);
});

test("people survive a reload and are sorted by the next birthday", async () => {
  const w = await open();
  addPerson(w, "Late", "1990-03-01");
  addPerson(w, "Soon", "1990-12-05");
  const saved = w.localStorage.getItem("ayyam.v1");
  const w2 = await open({ store: { "ayyam.v1": saved } });
  assert.deepEqual(names(w2), ["Soon", "Late"]);
});

test("search narrows the list and says when nothing matches", async () => {
  const w = await open();
  addPerson(w, "Maya", "1990-12-05");
  addPerson(w, "Omar", "1990-03-01");
  assert.equal($(w, "search-wrap").hidden, false);
  $(w, "search").value = "oma";
  $(w, "search").dispatchEvent(new w.Event("input", { bubbles: true }));
  assert.deepEqual(names(w), ["Omar"]);
  $(w, "search").value = "zzz";
  $(w, "search").dispatchEvent(new w.Event("input", { bubbles: true }));
  assert.match($(w, "list").textContent, /No matches/);
});

test("edit from the detail screen keeps the person and changes the date", async () => {
  const w = await open();
  addPerson(w, "Edit", "1990-03-01");
  openFirst(w);
  $(w, "edit").click();
  assert.equal($(w, "date").value, "1990-03-01");
  assert.equal($(w, "sheet-title").textContent, "Edit Birthday");
  $(w, "date").value = "1991-03-01";
  submitSheet(w);
  assert.equal($(w, "age-num").textContent, "35 years");
  $(w, "back").click();
  assert.equal(w.document.querySelectorAll("#list .person").length, 1);
});

test("delete needs a second tap and returns to the empty state", async () => {
  const w = await open();
  addPerson(w, "Gone", "1990-03-01");
  openFirst(w);
  $(w, "delete").click();
  assert.match($(w, "delete").textContent, /Tap again/);
  assert.equal(JSON.parse(w.localStorage.getItem("ayyam.v1")).people.length, 1);
  $(w, "delete").click();
  assert.equal($(w, "list-view").hidden, false);
  assert.equal($(w, "list").children.length, 0);
  assert.equal($(w, "hero").hidden, false);
  assert.equal(JSON.parse(w.localStorage.getItem("ayyam.v1")).people.length, 0);
});

test("a birthday today says Today in the list and on the detail screen", async () => {
  const w = await open({ now: new Date(2026, 8, 9, 9, 0, 0) });
  addPerson(w, "Sam", "2020-09-09");
  const due = w.document.querySelector("#list .due");
  assert.equal(due.textContent, "Today");
  assert.ok(due.classList.contains("today"));
  openFirst(w);
  assert.equal($(w, "age-num").textContent, "6 years");
  assert.equal($(w, "countdown").textContent, "Today");
  assert.equal($(w, "age-exact").textContent, "6 years, 0 months, 0 days");
});

test("the form previews the age while a date is picked", async () => {
  const w = await open();
  $(w, "add").click();
  $(w, "date").value = "2020-09-09";
  $(w, "date").dispatchEvent(new w.Event("input", { bubbles: true }));
  assert.match($(w, "preview").textContent, /6 years old\. Next birthday in 285 days/);
});

test("corrupt storage starts clean and keeps the old text aside", async () => {
  const w = await open({ store: { "ayyam.v1": "{not json" } });
  assert.equal($(w, "hero").hidden, false);
  assert.equal(w.localStorage.getItem("ayyam.v1.unreadable"), "{not json");
});

test("an entry with an impossible date is dropped, and older saved data with extra fields still loads", async () => {
  const good = { id: "a", name: "Ok", y: 2000, m: 1, d: 1, color: "#FF6B57" };
  const bad = { id: "b", name: "Bad", y: 2001, m: 2, d: 30, color: "#FF6B57" };
  const w = await open({ store: { "ayyam.v1": JSON.stringify({ v: 1, people: [good, bad], selected: "b", lang: "ar" }) } });
  assert.deepEqual(names(w), ["Ok"]);
});

test("names are shown as text, never as markup", async () => {
  const w = await open();
  addPerson(w, "<img src=x onerror=alert(1)>", "1990-03-01");
  assert.equal(w.document.querySelectorAll("#list img").length, 0);
  assert.match(w.document.querySelector("#list .name").textContent, /<img/);
  openFirst(w);
  assert.equal(w.document.querySelectorAll("#detail img").length, 0);
});

test("a colour tag is saved with the person and groups show month headings", async () => {
  const w = await open();
  addPerson(w, "sarah  jane jenkins", "1990-03-01");
  assert.equal(w.document.querySelectorAll("#list .month-head").length, 1);
  assert.equal(w.document.querySelector("#next .nm").textContent, "sarah  jane jenkins");
  $(w, "add").click();
  $(w, "name").value = "Tagged";
  $(w, "date").value = "1992-09-09";
  w.document.querySelectorAll("#tags .sw")[3].click();
  submitSheet(w);
  const saved = JSON.parse(w.localStorage.getItem("ayyam.v1"));
  assert.equal(saved.people.find(p => p.name === "Tagged").tag, 3);
  assert.equal(saved.people.find(p => p.name !== "Tagged").tag, 0);
});

test("send wishes copies a ready message", async () => {
  const w = await open();
  let copied = "";
  Object.defineProperty(w.navigator, "clipboard", { value: { writeText: t => { copied = t; return Promise.resolve(); } }, configurable: true });
  addPerson(w, "Sarah Jenkins", "1990-03-01");
  openFirst(w);
  $(w, "wish").click();
  assert.match(copied, /^Happy birthday, Sarah!/);
  assert.equal($(w, "toast").hidden, false);
});
