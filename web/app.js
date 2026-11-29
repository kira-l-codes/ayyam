/* Ayyam web app. Date math lives in logic.js; this file only draws and stores. */
(function () {
  "use strict";
  var L = window.AyyamLogic;
  var KEY = "ayyam.v1";

  var TAGS = ["#d63a22", "#f2b134", "#8fb996", "#5b8db8", "#8c6bb1"];
  // Built-in types. "mode": age = "turns N", years = Nth / N years since, countdown = just the date.
  var BUILTIN = [
    { id: "birthday", name: "Birthday", label: "Date of birth", icon: "\u273A", mode: "age", tag: 0, ordinal: false, builtin: true },
    { id: "anniversary", name: "Anniversary", label: "Anniversary date", icon: "\u2665", mode: "years", tag: 2, ordinal: true, builtin: true },
    { id: "graduation", name: "Graduation", label: "Graduation date", icon: "\u270E", mode: "years", tag: 1, ordinal: false, builtin: true },
    { id: "remembrance", name: "Remembrance", label: "Date", icon: "\u2727", mode: "years", tag: 3, ordinal: false, builtin: true }
  ];
  var ICONS = ["\u2605", "\u2302", "\u2708", "\u2709", "\u2764", "\u2731", "\u265B", "\u2740", "\u2600", "\u263E", "\u266B", "\u2691"];
  var MODES = [
    { id: "age", name: "Age", note: "Shows the age and \u201Cturns N\u201D, like a birthday." },
    { id: "years", name: "Years since", note: "Shows the years passed and the Nth time (9 years)." },
    { id: "countdown", name: "Countdown", note: "Just the date and the countdown. No count." }
  ];
  var MAX_HERO = 5;

  var state = { people: [], types: [] };
  var openId = null;      // entry shown on the detail screen
  var editingId = null;   // entry being edited in the sheet, null when adding
  var editingType = null; // custom type being edited, null when making a new one
  var armed = false;      // delete needs a second tap
  var query = "";
  var filter = null;      // type id the list is narrowed to, null = all
  var heroIdx = 0;
  var tagPick = 0, tagTouched = false, typePick = "birthday";
  var tTag = 0, tIcon = ICONS[0], tMode = "years";

  function $(id) { return document.getElementById(id); }
  function nowMs() { return typeof window.AYYAM_NOW === "function" ? window.AYYAM_NOW() : Date.now(); }
  function today() { var n = new Date(nowMs()); return { y: n.getFullYear(), m: n.getMonth() + 1, d: n.getDate() }; }
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function num(n) { return new Intl.NumberFormat("en-US").format(n); }
  function plural(n, one, many) { return n === 1 ? one : many; }
  function reduced() { return !window.matchMedia || window.matchMedia("(prefers-reduced-motion: reduce)").matches; }

  function types() { return BUILTIN.concat(state.types); }
  function typeOf(id) { var all = types(); for (var i = 0; i < all.length; i++) if (all[i].id === id) return all[i]; return BUILTIN[0]; }
  function typeIsUsed(id) { return state.people.some(function (p) { return p.type === id; }); }
  function byId(id) { for (var i = 0; i < state.people.length; i++) if (state.people[i].id === id) return state.people[i]; return null; }
  function birth(p) { return { y: p.y, m: p.m, d: p.d }; }
  function infoOf(p, td) { return L.describe(birth(p), td, typeOf(p.type).mode); }
  function utc(dt) { return new Date(Date.UTC(dt.y, dt.m - 1, dt.d)); }
  function weekdayName(i) { return new Intl.DateTimeFormat("en-GB", { weekday: "long", timeZone: "UTC" }).format(new Date(Date.UTC(2023, 0, 1 + i))); }
  function shortDate(dt) { return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", timeZone: "UTC" }).format(utc(dt)); }
  function longDate(dt) { return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }).format(utc(dt)); }
  function monthLabel(info, td) { return info.next.y === td.y && info.next.m === td.m ? "This month" : new Intl.DateTimeFormat("en-GB", { month: "long", year: info.next.y !== td.y ? "numeric" : undefined, timeZone: "UTC" }).format(utc(info.next)); }

  // The wording that follows the type.
  function countText(t, info) {
    if (t.mode === "age") return "Turns " + info.turning;
    if (t.mode === "years") return t.ordinal ? L.ordinal(info.turning) : info.turning + " " + plural(info.turning, "year", "years");
    return shortDate(info.next);
  }
  function heroLine(t, info) {
    if (t.mode === "age") return "Turns " + info.turning;
    if (t.mode === "years") return t.ordinal ? L.ordinal(info.turning) + " " + t.name.toLowerCase() : info.turning + " " + plural(info.turning, "year", "years");
    return weekdayName(info.weekdayNext) + ", " + shortDate(info.next);
  }
  function wishText(t, name) {
    var first = name.trim().split(/\s+/)[0] || "";
    var who = first ? ", " + first : "";
    if (t.id === "birthday") return "Happy birthday" + who + "! \uD83C\uDF82";
    if (t.id === "anniversary") return "Happy anniversary" + who + "! \uD83E\uDD42";
    if (t.id === "graduation") return "Congratulations" + who + "! \uD83C\uDF93";
    return "";
  }
  function sendWishes(p) {
    var text = wishText(typeOf(p.type), p.name);
    if (!text) return;
    if (navigator.share) { navigator.share({ text: text }).catch(function () {}); return; }
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).catch(function () {});
    toast("Message copied");
  }
  function toast(msg) { var t = $("toast"); t.textContent = msg; t.hidden = false; clearTimeout(toast.h); toast.h = setTimeout(function () { t.hidden = true; }, 2200); }
  function initials(name) {
    var parts = name.trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "?";
    var first = Array.from(parts[0])[0];
    var last = parts.length > 1 ? Array.from(parts[parts.length - 1])[0] : "";
    return (first + last).toUpperCase();
  }

  // ---------- storage ----------
  function cleanType(t) {
    if (!t || typeof t.id !== "string" || typeof t.name !== "string" || !t.name.trim()) return null;
    if (!/^c[a-z0-9]{3,20}$/.test(t.id)) return null;
    var mode = MODES.some(function (m) { return m.id === t.mode; }) ? t.mode : "years";
    var tag = Number(t.tag);
    return {
      id: t.id, name: t.name.trim().slice(0, 24), label: (typeof t.label === "string" && t.label.trim() ? t.label.trim() : "Date").slice(0, 24),
      icon: typeof t.icon === "string" && t.icon ? Array.from(t.icon).slice(0, 2).join("") : ICONS[0], mode: mode,
      tag: tag >= 0 && tag <= 4 ? Math.floor(tag) : 0, ordinal: false
    };
  }
  function load() {
    var raw = null;
    try { raw = window.localStorage.getItem(KEY); } catch (e) { raw = null; }
    if (!raw) return;
    try {
      var data = JSON.parse(raw);
      var ts = Array.isArray(data.types) ? data.types.map(cleanType).filter(Boolean) : [];
      state.types = ts;
      var people = Array.isArray(data.people) ? data.people : [];
      state.people = people.filter(function (p) {
        if (!p || typeof p.id !== "string" || typeof p.name !== "string") return false;
        var t = typeOf(typeof p.type === "string" ? p.type : "birthday");
        return L.checkEvent({ y: p.y, m: p.m, d: p.d }, { y: 9999, m: 12, d: 31 }, t.mode) === null;
      }).map(function (p) {
        var t = Number(p.tag);
        return { id: p.id, name: p.name, y: p.y, m: p.m, d: p.d, tag: t >= 0 && t <= 4 ? Math.floor(t) : 0, type: typeOf(typeof p.type === "string" ? p.type : "birthday").id };
      });
    } catch (e) {
      // Keep the unreadable text so nothing is lost silently, and start clean.
      try { window.localStorage.setItem(KEY + ".unreadable", raw); } catch (e2) { /* storage full or blocked */ }
    }
  }
  function save() {
    var customs = state.types.map(function (t) { return { id: t.id, name: t.name, label: t.label, icon: t.icon, mode: t.mode, tag: t.tag }; });
    try { window.localStorage.setItem(KEY, JSON.stringify({ v: 3, people: state.people, types: customs })); } catch (e) { /* blocked */ }
  }

  function sorted() {
    return L.sortPeople(state.people.map(function (p) { return { id: p.id, name: p.name, birth: birth(p), mode: typeOf(p.type).mode }; }), today()).map(function (x) { return byId(x.id); });
  }
  function filtered() {
    var all = sorted();
    return filter ? all.filter(function (p) { return p.type === filter; }) : all;
  }

  function dueText(info) {
    if (info.isToday) return "Today";
    if (info.daysUntil === 1) return "Tomorrow";
    return "in " + info.daysUntil + " days";
  }

  // ---------- list screen ----------
  function confettiHtml() {
    var cols = ["#f2b134", "#fff4e0", "#8fb996", "#f7c9bc"], out = "", seed = 7;
    function r() { seed = (seed * 9301 + 49297) % 233280; return seed / 233280; }
    for (var i = 0; i < 26; i++) out += '<i class="conf" style="left:' + Math.round(r() * 100) + "%;top:" + Math.round(r() * 100) + "%;background:" + cols[i % 4] + ";transform:rotate(" + Math.round(r() * 90) + "deg);animation-delay:-" + (r() * 3).toFixed(2) + 's"></i>';
    return out;
  }

  // The hero is a small stack of tear-off pages: the next few occasions. Swipe, tap the arrows or the dots to turn.
  function heroItems() { return filtered().slice(0, MAX_HERO); }
  function drawHero(dir, animate) {
    var items = heroItems();
    var np = $("next");
    var pager = $("pager");
    pager.hidden = !items.length || !!query.trim();
    if (pager.hidden) return;
    if (heroIdx >= items.length) heroIdx = 0;
    var td = today();
    var h = items[heroIdx], t = typeOf(h.type), hi = infoOf(h, td);
    function paint() {
      np.className = "next page" + (hi.isToday ? " is-today" : "");
      np.innerHTML = (hi.isToday ? confettiHtml() : "") +
        '<div class="eyebrow"><span class="kind-icon">' + esc(t.icon) + "</span> " + (heroIdx === 0 && !filter ? "Next \u00B7 " : "") + esc(t.name) + '</div>' +
        '<div class="mon">' + esc(new Intl.DateTimeFormat("en-GB", { month: "long", timeZone: "UTC" }).format(utc(hi.next))) + '</div><div class="bigday">' + hi.next.d + '</div><div class="nm">' + esc(h.name) + '</div><div class="turns">' + esc(heroLine(t, hi)) + '</div>' +
        (hi.isToday && wishText(t, h.name) ? '<button class="wish" id="hero-wish" type="button">Send wishes</button>' : '<div class="stamp">' + esc(dueText(hi)) + '</div>');
      var hw = $("hero-wish");
      if (hw) hw.addEventListener("click", function (ev) { ev.stopPropagation(); sendWishes(h); });
      var dots = $("dots");
      dots.innerHTML = "";
      items.forEach(function (_, i) {
        var b = document.createElement("button");
        b.type = "button"; b.className = "dot-btn" + (i === heroIdx ? " on" : ""); b.setAttribute("aria-label", "Occasion " + (i + 1) + " of " + items.length);
        b.addEventListener("click", function () { turnTo(i); });
        dots.appendChild(b);
      });
      $("pg-prev").hidden = $("pg-next").hidden = items.length < 2;
      dots.hidden = items.length < 2;
    }
    np.dataset.id = h.id;
    if (!dir || reduced()) { paint(); if (!dir && animate && !reduced()) enter(np, "drop"); return; }
    // Page turn: the old page folds away at the top, the new one drops in.
    np.classList.add("fold-" + dir);
    setTimeout(function () { np.classList.remove("fold-next", "fold-prev"); paint(); enter(np, "drop-" + dir); }, 170);
  }
  function enter(el, cls) {
    el.classList.remove("drop", "drop-next", "drop-prev");
    void el.offsetWidth;
    el.classList.add(cls);
  }
  function turnTo(i) {
    var n = heroItems().length;
    if (!n) return;
    var next = ((i % n) + n) % n;
    if (next === heroIdx) return;
    var dir = next > heroIdx ? "next" : "prev";
    if (i < 0 || i >= n) dir = i < 0 ? "prev" : "next";
    heroIdx = next;
    drawHero(dir);
  }

  function drawFilters() {
    var box = $("filters");
    var used = types().filter(function (t) { return typeIsUsed(t.id); });
    if (filter && !typeIsUsed(filter)) filter = null;
    box.hidden = used.length < 2;
    box.innerHTML = "";
    if (box.hidden) return;
    function chip(id, label, count) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "chip" + (filter === id ? " on" : "");
      b.setAttribute("data-type", id || "all");
      b.textContent = label + " " + count;
      b.addEventListener("click", function () { filter = filter === id ? null : id; heroIdx = 0; renderList(true); });
      box.appendChild(b);
    }
    chip(null, "All", state.people.length);
    used.forEach(function (t) { chip(t.id, t.icon + " " + t.name, state.people.filter(function (p) { return p.type === t.id; }).length); });
  }

  function renderList(animate) {
    var td = today();
    var all = sorted();
    var pool = filter && all.some(function (p) { return p.type === filter; }) ? all.filter(function (p) { return p.type === filter; }) : (filter = null, all);
    var q = query.trim().toLowerCase();
    var shown = pool.filter(function (p) { return !q || p.name.toLowerCase().indexOf(q) >= 0; });
    var hero = $("hero");
    hero.hidden = all.length > 0;
    if (!all.length) {
      hero.innerHTML = '<svg class="glyph" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true"><rect x="3.5" y="5" width="17" height="15.5" rx="3"/><path d="M3.5 10h17M8 3v4M16 3v4"/></svg>' +
        '<h2>No occasions yet</h2><p>Add a birthday, an anniversary or any date to see how long it has been and a countdown to the next one.</p>' +
        '<button class="primary" id="empty-add" type="button">Add occasion</button>';
      $("empty-add").addEventListener("click", function () { openSheet(null); });
    }
    $("search-wrap").hidden = all.length < 2;
    $("people-title").hidden = true;
    drawFilters();
    var ul = $("list");
    ul.innerHTML = "";
    ul.hidden = all.length === 0;
    if (all.length && !shown.length) {
      var none = document.createElement("li");
      none.className = "row"; none.innerHTML = '<span class="sub">No matches</span>';
      ul.appendChild(none);
    }
    drawHero(null, animate);
    var lastKey = null, n = 0;
    var heroIds = {};
    shown.forEach(function (p) {
      var t = typeOf(p.type), info = infoOf(p, td);
      var key = q ? "m" : info.next.y * 12 + info.next.m;
      if (key !== lastKey) {
        lastKey = key;
        var head = document.createElement("li");
        head.className = "month-head";
        head.textContent = q ? "Matches" : monthLabel(info, td);
        ul.appendChild(head);
      }
      var li = document.createElement("li");
      li.className = "row person" + (animate ? " rise" : "");
      if (animate) li.style.animationDelay = Math.min(n, 9) * 45 + "ms";
      n++;
      li.setAttribute("data-id", p.id);
      li.setAttribute("data-type", t.id);
      li.tabIndex = 0;
      li.setAttribute("role", "button");
      li.innerHTML = '<span class="stub" aria-hidden="true"><b>' + info.next.d + '</b><i>' + esc(weekdayName(info.weekdayNext).slice(0, 3)) + '</i></span>' +
        '<span class="grow"><div class="name">' + esc(p.name) + '</div><div class="sub"><span class="kind-icon">' + esc(t.icon) + "</span> " + esc(t.name) + " &middot; " + esc(countText(t, info)) + '</div></span>' +
        '<span class="due' + (info.isToday ? " today" : "") + '">' + esc(dueText(info)) + "</span>" +
        '<span class="tagbar" style="background:' + TAGS[p.tag || 0] + '"></span>';
      li.addEventListener("click", function () { show(p.id); });
      li.addEventListener("keydown", function (ev) { if (ev.key === "Enter") show(p.id); });
      ul.appendChild(li);
    });
    $("footer").textContent = all.length ? all.length + " " + plural(all.length, "occasion", "occasions") + " saved" : "";
  }

  // ---------- detail screen ----------
  function kv(label, value, id, cls) {
    return '<li class="row kv"><span>' + esc(label) + '</span><span class="v' + (cls ? " " + cls : "") + '"' + (id ? ' id="' + id + '"' : "") + ">" + esc(value) + "</span></li>";
  }
  function countdownText() {
    var p = byId(openId);
    if (!p) return "";
    var info = infoOf(p, today());
    if (info.isToday) return "Today";
    var c = L.countdown(info.next, nowMs());
    function two(n) { return String(n).padStart(2, "0"); }
    return c.days + "d " + two(c.hours) + "h " + two(c.minutes) + "m " + two(c.seconds) + "s";
  }

  function renderDetail() {
    var p = byId(openId);
    if (!p) { show(null); return; }
    var t = typeOf(p.type), td = today();
    var info = infoOf(p, td);
    var hasWish = !!wishText(t, p.name);
    var dot = '<i class="dot" style="background:' + TAGS[p.tag || 0] + '"></i>';
    var big, sub1, rows;
    var started = L.describe(birth(p), td, t.mode);
    if (t.mode === "age") {
      var exact = info.years + " " + plural(info.years, "year", "years") + ", " + info.months + " " + plural(info.months, "month", "months") + ", " + info.days + " " + plural(info.days, "day", "days");
      big = info.years + " " + plural(info.years, "year", "years");
      sub1 = "Born " + weekdayName(info.weekdayBorn) + ", " + longDate(birth(p));
      rows = '<h2 class="section">Age</h2><ul class="group">' +
        kv("Exact age", exact, "age-exact") + kv("Days lived", num(info.daysLived) + " days", "days-lived") + kv("Born on", weekdayName(info.weekdayBorn), "born-on") + "</ul>" +
        '<h2 class="section">Next birthday</h2><ul class="group">' +
        kv("Date", longDate(info.next), "next-date") + kv("Day of week", weekdayName(info.weekdayNext), "next-day") + kv("Turning", String(info.turning), "next-turning") +
        kv("Countdown", countdownText(), "countdown", info.isToday ? "accent" : "") + "</ul>";
    } else if (t.mode === "years") {
      var passed = info.years + " " + plural(info.years, "year", "years") + ", " + info.months + " " + plural(info.months, "month", "months") + ", " + info.days + " " + plural(info.days, "day", "days");
      big = info.years + " " + plural(info.years, "year", "years");
      sub1 = t.label + ": " + weekdayName(info.weekdayBorn) + ", " + longDate(birth(p));
      rows = '<h2 class="section">Since</h2><ul class="group">' +
        kv("Time passed", passed, "age-exact") + kv("Days since", num(info.daysLived) + " days", "days-lived") + kv("Weekday", weekdayName(info.weekdayBorn), "born-on") + "</ul>" +
        '<h2 class="section">Next ' + esc(t.name.toLowerCase()) + '</h2><ul class="group">' +
        kv("Date", longDate(info.next), "next-date") + kv("Day of week", weekdayName(info.weekdayNext), "next-day") + kv(t.ordinal ? "Number" : "Years", t.ordinal ? L.ordinal(info.turning) : String(info.turning), "next-turning") +
        kv("Countdown", countdownText(), "countdown", info.isToday ? "accent" : "") + "</ul>";
    } else {
      big = info.isToday ? "Today" : info.daysUntil + " " + plural(info.daysUntil, "day", "days");
      sub1 = (L.cmp(birth(p), td) > 0 ? "Starts " : "Since ") + weekdayName(info.weekdayBorn) + ", " + longDate(birth(p));
      rows = '<h2 class="section">Next ' + esc(t.name.toLowerCase()) + '</h2><ul class="group">' +
        kv(t.label, longDate(birth(p)), "born-on") + kv("Next date", longDate(info.next), "next-date") + kv("Day of week", weekdayName(info.weekdayNext), "next-day") +
        kv("Countdown", countdownText(), "countdown", info.isToday ? "accent" : "") + "</ul>";
    }
    $("detail").innerHTML =
      '<div class="who page"><div class="eyebrow"><span class="kind-icon">' + esc(t.icon) + "</span> " + esc(t.name) + '</div><div class="years" id="age-num">' + esc(big) + '</div>' +
      '<h2 id="d-name">' + dot + esc(p.name) + "</h2>" +
      '<p class="meta" id="born-line">' + esc(sub1) + "</p></div>" + rows +
      (hasWish ? '<button class="wish solid" id="wish" type="button">Send wishes</button>' : "") +
      '<div class="actions"><button class="danger' + (armed ? " armed" : "") + '" id="delete" type="button">' + (armed ? "Tap again to delete" : "Delete") + "</button></div>";
    if (hasWish) $("wish").addEventListener("click", function () { sendWishes(p); });
    $("delete").addEventListener("click", function () {
      if (!armed) { armed = true; renderDetail(); return; }
      state.people = state.people.filter(function (x) { return x.id !== openId; });
      armed = false; save(); show(null);
    });
  }

  function show(id) {
    var wasDetail = !!openId;
    openId = id; armed = false;
    $("list-view").hidden = !!id;
    $("detail-view").hidden = !id;
    var view = $(id ? "detail-view" : "list-view");
    view.classList.remove("slide-in", "slide-back");
    if (!reduced() && (id || wasDetail)) { void view.offsetWidth; view.classList.add(id ? "slide-in" : "slide-back"); }
    if (id) renderDetail(); else renderList(!reduced());
    try { window.scrollTo(0, 0); } catch (e) { /* jsdom */ }
  }

  function tick() {
    var el = $("countdown");
    if (openId && el) el.textContent = countdownText();
  }

  // ---------- add / edit sheet ----------
  function openSheet(id) {
    editingId = id;
    var p = id ? byId(id) : null;
    typePick = p ? p.type : (filter && typeOf(filter) ? filter : "birthday");
    $("name").value = p ? p.name : "";
    $("date").value = p ? L.iso(birth(p)) : "";
    $("sheet-title").textContent = id ? "Edit occasion" : "New occasion";
    tagPick = p ? (p.tag || 0) : typeOf(typePick).tag;
    tagTouched = !!p;
    drawTypes();
    drawTags();
    syncType();
    showError("");
    drawPreview();
    $("sheet").hidden = false;
    setTimeout(function () { try { $("name").focus(); } catch (e) { /* ignore */ } }, 50);
  }
  function drawTypes() {
    var box = $("types");
    box.innerHTML = "";
    types().forEach(function (t) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "chip" + (t.id === typePick ? " on" : ""); b.setAttribute("data-type", t.id);
      b.textContent = t.icon + " " + t.name;
      b.addEventListener("click", function () {
        typePick = t.id;
        if (!tagTouched) tagPick = t.tag;
        drawTypes(); drawTags(); syncType(); drawPreview();
      });
      box.appendChild(b);
    });
    var add = document.createElement("button");
    add.type = "button"; add.className = "chip add"; add.id = "new-type"; add.textContent = "+ New type";
    add.addEventListener("click", function () { openTypeSheet(null); });
    box.appendChild(add);
  }
  function syncType() {
    var t = typeOf(typePick);
    $("date-label").textContent = t.label;
    $("edit-type").hidden = !!t.builtin;
    var d = $("date");
    if (t.mode === "countdown") d.removeAttribute("max"); else d.max = L.iso(today());
  }
  function drawTags() {
    var box = $("tags");
    box.innerHTML = "";
    TAGS.forEach(function (c, i) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "sw" + (i === tagPick ? " on" : ""); b.style.background = c;
      b.setAttribute("aria-label", "Colour " + (i + 1));
      b.addEventListener("click", function () { tagPick = i; tagTouched = true; drawTags(); });
      box.appendChild(b);
    });
  }
  function closeSheet() { $("sheet").hidden = true; editingId = null; }
  function showError(msg) { var e = $("error"); e.textContent = msg; e.hidden = !msg; }
  function drawPreview() {
    var t = typeOf(typePick);
    var dt = L.parseIso($("date").value);
    var el = $("preview");
    if (!dt || L.checkEvent(dt, today(), t.mode)) { el.textContent = ""; return; }
    var info = L.describe(dt, today(), t.mode);
    var when = info.daysUntil + " " + plural(info.daysUntil, "day", "days");
    if (t.mode === "age") el.textContent = info.years + " " + plural(info.years, "year", "years") + " old. Next birthday in " + when + ".";
    else if (t.mode === "years") el.textContent = info.years + " " + plural(info.years, "year", "years") + " so far. " + (t.ordinal ? L.ordinal(info.turning) : info.turning + " " + plural(info.turning, "year", "years")) + " in " + when + ".";
    else el.textContent = "Next on " + shortDate(info.next) + ", in " + when + ".";
  }

  var ERR = { invalid: "That date does not exist.", future: "That date is in the future.", old: "Dates before 1900 are not supported." };
  function submit(ev) {
    ev.preventDefault();
    var t = typeOf(typePick);
    var name = $("name").value.trim();
    var dt = L.parseIso($("date").value);
    if (!name) { showError("Type a name."); return; }
    if (!dt) { showError("Pick a date."); return; }
    var bad = L.checkEvent(dt, today(), t.mode);
    if (bad) { showError(ERR[bad]); return; }
    var id = editingId;
    if (id) {
      var p = byId(id);
      p.name = name; p.y = dt.y; p.m = dt.m; p.d = dt.d; p.tag = tagPick; p.type = t.id;
    } else {
      id = "p" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
      state.people.push({ id: id, name: name, y: dt.y, m: dt.m, d: dt.d, tag: tagPick, type: t.id });
    }
    save(); closeSheet();
    if (openId) show(openId); else { heroIdx = 0; renderList(false); }
  }

  // ---------- custom type sheet ----------
  function openTypeSheet(id) {
    editingType = id;
    var t = id ? typeOf(id) : null;
    $("t-title").textContent = t ? "Edit type" : "New type";
    $("t-name").value = t ? t.name : "";
    $("t-label").value = t ? t.label : "";
    tTag = t ? t.tag : 0; tIcon = t ? t.icon : ICONS[0]; tMode = t ? t.mode : "years";
    var used = !!t && typeIsUsed(t.id);
    drawTypeSheet(used);
    $("t-error").hidden = true;
    $("t-delete").hidden = !t;
    $("t-delete").disabled = used;
    $("t-delete-note").hidden = !used;
    $("t-delete-note").textContent = used ? "Entries use this type, so it cannot be deleted or change how it counts." : "";
    $("t-delete").textContent = "Delete this type";
    $("type-sheet").hidden = false;
  }
  function drawTypeSheet(locked) {
    var modes = $("t-modes"), icons = $("t-icons"), tags = $("t-tags");
    modes.innerHTML = icons.innerHTML = tags.innerHTML = "";
    MODES.forEach(function (m) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "chip" + (m.id === tMode ? " on" : ""); b.textContent = m.name; b.setAttribute("data-mode", m.id);
      b.disabled = !!locked && m.id !== tMode;
      b.addEventListener("click", function () { tMode = m.id; drawTypeSheet(locked); });
      modes.appendChild(b);
    });
    $("t-mode-note").textContent = MODES.filter(function (m) { return m.id === tMode; })[0].note;
    ICONS.forEach(function (ic) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "chip icon" + (ic === tIcon ? " on" : ""); b.textContent = ic;
      b.setAttribute("aria-label", "Icon " + ic);
      b.addEventListener("click", function () { tIcon = ic; drawTypeSheet(locked); });
      icons.appendChild(b);
    });
    TAGS.forEach(function (c, i) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "sw" + (i === tTag ? " on" : ""); b.style.background = c; b.setAttribute("aria-label", "Colour " + (i + 1));
      b.addEventListener("click", function () { tTag = i; drawTypeSheet(locked); });
      tags.appendChild(b);
    });
  }
  function closeTypeSheet() { $("type-sheet").hidden = true; editingType = null; }
  function submitType(ev) {
    ev.preventDefault();
    var name = $("t-name").value.trim().slice(0, 24);
    var label = $("t-label").value.trim().slice(0, 24) || "Date";
    var err = $("t-error");
    if (!name) { err.textContent = "Type a name for the type."; err.hidden = false; return; }
    var clash = types().some(function (t) { return t.id !== editingType && t.name.toLowerCase() === name.toLowerCase(); });
    if (clash) { err.textContent = "A type with that name already exists."; err.hidden = false; return; }
    var t;
    if (editingType) {
      t = typeOf(editingType);
      t.name = name; t.label = label; t.icon = tIcon; t.tag = tTag;
      if (!typeIsUsed(t.id)) t.mode = tMode;
    } else {
      t = { id: "c" + Date.now().toString(36) + Math.random().toString(36).slice(2, 5), name: name, label: label, icon: tIcon, mode: tMode, tag: tTag, ordinal: false };
      state.types.push(t);
    }
    save();
    closeTypeSheet();
    if (!$("sheet").hidden) { typePick = t.id; if (!tagTouched) tagPick = t.tag; drawTypes(); drawTags(); syncType(); drawPreview(); }
    renderListSoft();
  }
  function renderListSoft() { if (!openId) renderList(false); else renderDetail(); }
  function deleteType() {
    var t = editingType && typeOf(editingType);
    if (!t || t.builtin || typeIsUsed(t.id)) return;
    state.types = state.types.filter(function (x) { return x.id !== t.id; });
    save();
    closeTypeSheet();
    if (typePick === t.id) typePick = "birthday";
    if (!$("sheet").hidden) { drawTypes(); syncType(); drawPreview(); }
  }

  // ---------- swipe on the hero ----------
  function wireHero() {
    var np = $("next"), x0 = null, y0 = 0, moved = false;
    np.addEventListener("pointerdown", function (ev) { x0 = ev.clientX; y0 = ev.clientY; moved = false; });
    np.addEventListener("pointermove", function (ev) { if (x0 !== null && Math.abs(ev.clientX - x0) > 10) moved = true; });
    np.addEventListener("pointerup", function (ev) {
      if (x0 === null) return;
      var dx = ev.clientX - x0, dy = ev.clientY - y0;
      x0 = null;
      if (Math.abs(dx) > 40 && Math.abs(dx) > Math.abs(dy)) { turnTo(heroIdx + (dx < 0 ? 1 : -1)); np.dataset.swiped = "1"; }
    });
    np.addEventListener("pointercancel", function () { x0 = null; });
    np.addEventListener("click", function (ev) {
      if (np.dataset.swiped) { delete np.dataset.swiped; return; }
      if (moved) return;
      var id = np.dataset.id;
      if (id && byId(id)) show(id);
    });
    np.addEventListener("keydown", function (ev) {
      if (ev.key === "ArrowRight") { ev.preventDefault(); turnTo(heroIdx + 1); }
      else if (ev.key === "ArrowLeft") { ev.preventDefault(); turnTo(heroIdx - 1); }
      else if (ev.key === "Enter" && np.dataset.id) show(np.dataset.id);
    });
    $("pg-next").addEventListener("click", function () { turnTo(heroIdx + 1); });
    $("pg-prev").addEventListener("click", function () { turnTo(heroIdx - 1); });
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
    $("edit-type").addEventListener("click", function () { openTypeSheet(typePick); });
    $("type-form").addEventListener("submit", submitType);
    $("t-cancel").addEventListener("click", closeTypeSheet);
    $("t-scrim").addEventListener("click", closeTypeSheet);
    $("t-delete").addEventListener("click", deleteType);
    $("search").addEventListener("input", function () { query = $("search").value; renderList(false); });
    document.addEventListener("keydown", function (ev) {
      if (ev.key !== "Escape") return;
      if (!$("type-sheet").hidden) closeTypeSheet(); else if (!$("sheet").hidden) closeSheet();
    });
    wireHero();
    show(null);
    // Screenshot helpers: #detail opens the first entry, #add opens the sheet, #type opens the new-type sheet.
    if (location.hash === "#detail" && state.people.length) show(sorted()[0].id);
    if (location.hash === "#add") openSheet(null);
    if (location.hash === "#type") { openSheet(null); openTypeSheet(null); }
    setInterval(tick, 1000);
  }

  window.Ayyam = { state: state, show: show, turnTo: turnTo };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init); else init();
})();
