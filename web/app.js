/* Ayyam web app. Date math lives in logic.js; this file only draws and stores. */
(function () {
  "use strict";
  var L = window.AyyamLogic;
  var KEY = "ayyam.v1";

  var state = { people: [] };
  var openId = null;     // person shown on the detail screen
  var editingId = null;  // person being edited in the sheet, null when adding
  var armed = false;     // delete needs a second tap
  var query = "";
  var tagPick = 0;
  var TAGS = ["#d63a22", "#f2b134", "#8fb996", "#5b8db8", "#8c6bb1"];
  function wishText(name) { var first = name.trim().split(/\s+/)[0] || ""; return first ? "Happy birthday, " + first + "! \uD83C\uDF82" : "Happy birthday! \uD83C\uDF82"; }
  function sendWishes(p) {
    var text = wishText(p.name);
    if (navigator.share) { navigator.share({ text: text }).catch(function () {}); return; }
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).catch(function () {});
    toast("Message copied");
  }
  function toast(msg) { var t = $("toast"); t.textContent = msg; t.hidden = false; clearTimeout(toast.h); toast.h = setTimeout(function () { t.hidden = true; }, 2200); }
  function monthLabel(info, td) { return info.next.y === td.y && info.next.m === td.m ? "This month" : new Intl.DateTimeFormat("en-GB", { month: "long", year: info.next.y !== td.y ? "numeric" : undefined, timeZone: "UTC" }).format(utc(info.next)); }

  function $(id) { return document.getElementById(id); }
  function nowMs() { return typeof window.AYYAM_NOW === "function" ? window.AYYAM_NOW() : Date.now(); }
  function today() { var n = new Date(nowMs()); return { y: n.getFullYear(), m: n.getMonth() + 1, d: n.getDate() }; }
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function num(n) { return new Intl.NumberFormat("en-US").format(n); }
  function plural(n, one, many) { return n === 1 ? one : many; }
  function byId(id) { for (var i = 0; i < state.people.length; i++) if (state.people[i].id === id) return state.people[i]; return null; }
  function birth(p) { return { y: p.y, m: p.m, d: p.d }; }
  function utc(dt) { return new Date(Date.UTC(dt.y, dt.m - 1, dt.d)); }
  function weekdayName(i) { return new Intl.DateTimeFormat("en-GB", { weekday: "long", timeZone: "UTC" }).format(new Date(Date.UTC(2023, 0, 1 + i))); }
  function shortDate(dt) { return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", timeZone: "UTC" }).format(utc(dt)); }
  function longDate(dt) { return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }).format(utc(dt)); }
  function initials(name) {
    var parts = name.trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "?";
    var first = Array.from(parts[0])[0];
    var last = parts.length > 1 ? Array.from(parts[parts.length - 1])[0] : "";
    return (first + last).toUpperCase();
  }

  function load() {
    var raw = null;
    try { raw = window.localStorage.getItem(KEY); } catch (e) { raw = null; }
    if (!raw) return;
    try {
      var data = JSON.parse(raw);
      var people = Array.isArray(data.people) ? data.people : [];
      state.people = people.filter(function (p) {
        return p && typeof p.id === "string" && typeof p.name === "string" && L.check({ y: p.y, m: p.m, d: p.d }, { y: 9999, m: 12, d: 31 }) === null;
      }).map(function (p) { var t = Number(p.tag); return { id: p.id, name: p.name, y: p.y, m: p.m, d: p.d, tag: t >= 0 && t <= 4 ? Math.floor(t) : 0 }; });
    } catch (e) {
      // Keep the unreadable text so nothing is lost silently, and start clean.
      try { window.localStorage.setItem(KEY + ".unreadable", raw); } catch (e2) { /* storage full or blocked */ }
    }
  }
  function save() {
    try { window.localStorage.setItem(KEY, JSON.stringify({ v: 2, people: state.people })); } catch (e) { /* blocked */ }
  }

  function sorted() {
    return L.sortPeople(state.people.map(function (p) { return { id: p.id, name: p.name, birth: birth(p) }; }), today()).map(function (x) { return byId(x.id); });
  }

  function dueText(info) {
    if (info.isToday) return "Today";
    if (info.daysUntil === 1) return "Tomorrow";
    return "in " + info.daysUntil + " days";
  }

  function renderList() {
    var td = today();
    var all = sorted();
    var q = query.trim().toLowerCase();
    var shown = all.filter(function (p) { return !q || p.name.toLowerCase().indexOf(q) >= 0; });
    var hero = $("hero");
    hero.hidden = all.length > 0;
    if (!all.length) {
      hero.innerHTML = '<svg class="glyph" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true"><rect x="3.5" y="5" width="17" height="15.5" rx="3"/><path d="M3.5 10h17M8 3v4M16 3v4"/></svg>' +
        '<h2>No birthdays yet</h2><p>Add a date of birth to see the exact age and a countdown to the next birthday.</p>' +
        '<button class="primary" id="empty-add" type="button">Add birthday</button>';
      $("empty-add").addEventListener("click", function () { openSheet(null); });
    }
    $("search-wrap").hidden = all.length < 2;
    $("people-title").hidden = true;
    $("people-title").textContent = "Upcoming (" + all.length + ")";
    var ul = $("list");
    ul.innerHTML = "";
    ul.hidden = all.length === 0;
    if (all.length && !shown.length) {
      var none = document.createElement("li");
      none.className = "row"; none.innerHTML = '<span class="sub">No matches</span>';
      ul.appendChild(none);
    }
    var np = $("next");
    np.hidden = !all.length || !!q;
    if (!np.hidden) {
      var h = all[0], hi = L.describe(birth(h), td);
      np.className = "next page" + (hi.isToday ? " is-today" : "");
      np.innerHTML = (hi.isToday ? confettiHtml() : "") + '<div class="eyebrow">Next birthday</div><div class="mon">' + esc(new Intl.DateTimeFormat("en-GB", { month: "long", timeZone: "UTC" }).format(utc(hi.next))) + '</div><div class="bigday">' + hi.next.d + '</div><div class="nm">' + esc(h.name) + '</div><div class="turns">Turns ' + hi.turning + '</div>' +
        (hi.isToday ? '<button class="wish" id="hero-wish" type="button">Send wishes</button>' : '<div class="stamp">' + esc(dueText(hi)) + '</div>');
      np.onclick = function () { show(h.id); };
      var hw = $("hero-wish");
      if (hw) hw.addEventListener("click", function (ev) { ev.stopPropagation(); sendWishes(h); });
    }
    var lastKey = null;
    shown.forEach(function (p) {
      var info = L.describe(birth(p), td);
      var key = q ? "m" : info.next.y * 12 + info.next.m;
      if (key !== lastKey) {
        lastKey = key;
        var head = document.createElement("li");
        head.className = "month-head";
        head.textContent = q ? "Matches" : monthLabel(info, td);
        ul.appendChild(head);
      }
      var li = document.createElement("li");
      li.className = "row person";
      li.setAttribute("data-id", p.id);
      li.tabIndex = 0;
      li.setAttribute("role", "button");
      li.innerHTML = '<span class="stub" aria-hidden="true"><b>' + info.next.d + '</b><i>' + esc(weekdayName(info.weekdayNext).slice(0, 3)) + '</i></span>' +
        '<span class="grow"><div class="name">' + esc(p.name) + '</div><div class="sub">Turns ' + info.turning + " &middot; " + esc(weekdayName(info.weekdayNext) + ", " + shortDate(info.next)) + '</div></span>' +
        '<span class="due' + (info.isToday ? " today" : "") + '">' + esc(dueText(info)) + "</span>" +
        '<span class="tagbar" style="background:' + TAGS[p.tag || 0] + '"></span>';
      li.addEventListener("click", function () { show(p.id); });
      li.addEventListener("keydown", function (ev) { if (ev.key === "Enter") show(p.id); });
      ul.appendChild(li);
    });
    $("footer").textContent = all.length ? all.length + " " + plural(all.length, "birthday", "birthdays") + " saved" : "";
  }

  function confettiHtml() {
    var cols = ["#f2b134", "#fff4e0", "#8fb996", "#f7c9bc"], out = "", seed = 7;
    function r() { seed = (seed * 9301 + 49297) % 233280; return seed / 233280; }
    for (var i = 0; i < 26; i++) out += '<i class="conf" style="left:' + Math.round(r() * 100) + "%;top:" + Math.round(r() * 100) + "%;background:" + cols[i % 4] + ";transform:rotate(" + Math.round(r() * 90) + 'deg)"></i>';
    return out;
  }
  function kv(label, value, id, cls) {
    return '<li class="row kv"><span>' + esc(label) + '</span><span class="v' + (cls ? " " + cls : "") + '"' + (id ? ' id="' + id + '"' : "") + ">" + esc(value) + "</span></li>";
  }
  function countdownText() {
    var p = byId(openId);
    if (!p) return "";
    var info = L.describe(birth(p), today());
    if (info.isToday) return "Today";
    var c = L.countdown(info.next, nowMs());
    function two(n) { return String(n).padStart(2, "0"); }
    return c.days + "d " + two(c.hours) + "h " + two(c.minutes) + "m " + two(c.seconds) + "s";
  }

  function renderDetail() {
    var p = byId(openId);
    if (!p) { show(null); return; }
    var info = L.describe(birth(p), today());
    var exact = info.years + " " + plural(info.years, "year", "years") + ", " + info.months + " " + plural(info.months, "month", "months") + ", " + info.days + " " + plural(info.days, "day", "days");
    $("detail").innerHTML =
      '<div class="who page"><div class="years" id="age-num">' + info.years + " " + plural(info.years, "year", "years") + '</div>' +
      '<h2 id="d-name"><i class="dot" style="background:' + TAGS[p.tag || 0] + '"></i>' + esc(p.name) + "</h2>" +
      '<p class="meta" id="born-line">Born ' + esc(weekdayName(info.weekdayBorn) + ", " + longDate(birth(p))) + "</p></div>" +
      '<h2 class="section">Age</h2><ul class="group">' +
      kv("Exact age", exact, "age-exact") + kv("Days lived", num(info.daysLived) + " days", "days-lived") + kv("Born on", weekdayName(info.weekdayBorn), "born-on") + "</ul>" +
      '<h2 class="section">Next birthday</h2><ul class="group">' +
      kv("Date", longDate(info.next), "next-date") + kv("Day of week", weekdayName(info.weekdayNext), "next-day") + kv("Turning", String(info.turning), "next-turning") +
      kv("Countdown", countdownText(), "countdown", info.isToday ? "accent" : "") + "</ul>" +
      '<button class="wish solid" id="wish" type="button">Send wishes</button>' +
      '<div class="actions"><button class="danger' + (armed ? " armed" : "") + '" id="delete" type="button">' + (armed ? "Tap again to delete" : "Delete") + "</button></div>";
    $("wish").addEventListener("click", function () { sendWishes(p); });
    $("delete").addEventListener("click", function () {
      if (!armed) { armed = true; renderDetail(); return; }
      state.people = state.people.filter(function (x) { return x.id !== openId; });
      armed = false; save(); show(null);
    });
  }

  function show(id) {
    openId = id; armed = false;
    $("list-view").hidden = !!id;
    $("detail-view").hidden = !id;
    if (id) renderDetail(); else renderList();
    try { window.scrollTo(0, 0); } catch (e) { /* jsdom */ }
  }

  function tick() {
    var el = $("countdown");
    if (openId && el) el.textContent = countdownText();
  }

  function openSheet(id) {
    editingId = id;
    var p = id ? byId(id) : null;
    $("name").value = p ? p.name : "";
    $("date").value = p ? L.iso(birth(p)) : "";
    $("date").max = L.iso(today());
    $("sheet-title").textContent = id ? "Edit Birthday" : "New Birthday";
    tagPick = p ? (p.tag || 0) : 0;
    drawTags();
    showError("");
    drawPreview();
    $("sheet").hidden = false;
    setTimeout(function () { try { $("name").focus(); } catch (e) { /* ignore */ } }, 50);
  }
  function drawTags() {
    var box = $("tags");
    box.innerHTML = "";
    TAGS.forEach(function (c, i) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "sw" + (i === tagPick ? " on" : ""); b.style.background = c;
      b.setAttribute("aria-label", "Colour " + (i + 1));
      b.addEventListener("click", function () { tagPick = i; drawTags(); });
      box.appendChild(b);
    });
  }
  function closeSheet() { $("sheet").hidden = true; editingId = null; }
  function showError(msg) { var e = $("error"); e.textContent = msg; e.hidden = !msg; }
  function drawPreview() {
    var dt = L.parseIso($("date").value);
    var el = $("preview");
    if (!dt || L.check(dt, today())) { el.textContent = ""; return; }
    var info = L.describe(dt, today());
    el.textContent = info.years + " " + plural(info.years, "year", "years") + " old. Next birthday in " + info.daysUntil + " " + plural(info.daysUntil, "day", "days") + ".";
  }

  var ERR = { invalid: "That date does not exist.", future: "That date is in the future.", old: "Dates before 1900 are not supported." };
  function submit(ev) {
    ev.preventDefault();
    var name = $("name").value.trim();
    var dt = L.parseIso($("date").value);
    if (!name) { showError("Type a name."); return; }
    if (!dt) { showError("Pick a date."); return; }
    var bad = L.check(dt, today());
    if (bad) { showError(ERR[bad]); return; }
    var id = editingId;
    if (id) {
      var p = byId(id);
      p.name = name; p.y = dt.y; p.m = dt.m; p.d = dt.d; p.tag = tagPick;
    } else {
      id = "p" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
      state.people.push({ id: id, name: name, y: dt.y, m: dt.m, d: dt.d, tag: tagPick });
    }
    save(); closeSheet();
    if (openId) show(openId); else show(null);
  }

  function init() {
    load();
    $("add").addEventListener("click", function () { openSheet(null); });
    $("back").addEventListener("click", function () { show(null); });
    $("edit").addEventListener("click", function () { openSheet(openId); });
    $("cancel").addEventListener("click", closeSheet);
    $("scrim").addEventListener("click", closeSheet);
    $("form").addEventListener("submit", submit);
    $("date").addEventListener("input", drawPreview);
    $("search").addEventListener("input", function () { query = $("search").value; renderList(); });
    document.addEventListener("keydown", function (ev) { if (ev.key === "Escape" && !$("sheet").hidden) closeSheet(); });
    show(null);
    // Screenshot helpers: #detail opens the first person, #add opens the sheet.
    if (location.hash === "#detail" && state.people.length) show(sorted()[0].id);
    if (location.hash === "#add") openSheet(null);
    setInterval(tick, 1000);
  }

  window.Ayyam = { state: state, show: show };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init); else init();
})();
