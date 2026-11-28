/* Ayyam web app. Date math lives in logic.js; this file only draws and stores. */
(function () {
  "use strict";
  var L = window.AyyamLogic;
  var KEY = "ayyam.v1";
  var PALETTE = ["#E11D48", "#F59E0B", "#4A40E0", "#059669", "#DB2777", "#0284C7"];

  var STR = {
    en: {
      brand: "Ayyam", lang: "العربية", people: "People", add: "Add", addTitle: "Add a birthday", editTitle: "Edit birthday",
      name: "Name", date: "Date of birth", cancel: "Cancel", save: "Save",
      emptyTitle: "Whose birthday?", emptyBody: "Add a date and Ayyam tells you the age and how long until the next one.",
      emptyBtn: "Add the first one", year: "year", years: "years", month: "month", months: "months", day: "day", days: "days",
      plus: "plus", and: "and", next: "Next birthday", turning: "turning", d: "days", h: "hours", m: "min", s: "sec",
      today: "Happy birthday!", todayCard: "Birthday today", bornOn: "Born on a", lived: "days lived", inDays: "in", tomorrow: "tomorrow",
      turns: "Turns", del: "Delete", sure: "Sure?", edit: "Edit",
      eName: "Type a name.", eInvalid: "That date does not exist.", eFuture: "That date is in the future.", eOld: "Dates before 1900 are not supported.", eEmpty: "Pick a date.",
      exact: "to the day", unnamed: "Birthday",
      search: "Search by name", monthTab: "This month", color: "Colour", noMatch: "Nobody matches.", left: "left", previewOld: "years old", previewNext: "next birthday in", livedShort: "Days lived", bornShort: "Born on"
    },
    ar: {
      brand: "أيام", lang: "English", people: "الأشخاص", add: "إضافة", addTitle: "أضف عيد ميلاد", editTitle: "تعديل عيد الميلاد",
      name: "الاسم", date: "تاريخ الميلاد", cancel: "إلغاء", save: "حفظ",
      emptyTitle: "عيد ميلاد مين؟", emptyBody: "حط التاريخ وأيام بتخبرك شو العمر وقديش باقي للعيد الجاي.",
      emptyBtn: "أضف أول شخص", year: "سنة", years: "سنة", month: "شهر", months: "شهر", day: "يوم", days: "يوم",
      plus: "و", and: "و", next: "عيد الميلاد الجاي", turning: "رح يصير", d: "يوم", h: "ساعة", m: "دقيقة", s: "ثانية",
      today: "كل عام وإنت بخير!", todayCard: "عيد الميلاد اليوم", bornOn: "الميلاد كان يوم", lived: "يوم من العمر", inDays: "بعد", tomorrow: "بكرا",
      turns: "رح يصير", del: "حذف", sure: "متأكد؟", edit: "تعديل",
      eName: "اكتب الاسم.", eInvalid: "هالتاريخ مش موجود.", eFuture: "هالتاريخ بالمستقبل.", eOld: "التواريخ قبل 1900 مش مدعومة.", eEmpty: "اختر تاريخ.",
      exact: "بالضبط", unnamed: "عيد ميلاد",
      search: "ابحث بالاسم", monthTab: "هالشهر", color: "اللون", noMatch: "ما في حدا بيطابق.", left: "باقي", previewOld: "سنة", previewNext: "العيد الجاي بعد", livedShort: "يوم من العمر", bornShort: "وُلد يوم"
    }
  };

  var state = { v: 1, people: [], selected: null, lang: null };
  var editingId = null;
  var armedId = null;
  var query = "";
  var monthOnly = false;
  var chosenColor = PALETTE[0];
  var lastToday = "";
  var confettiFor = "";

  function $(id) { return document.getElementById(id); }
  function nowMs() { return typeof window.AYYAM_NOW === "function" ? window.AYYAM_NOW() : Date.now(); }
  function today() { var n = new Date(nowMs()); return { y: n.getFullYear(), m: n.getMonth() + 1, d: n.getDate() }; }
  function t(k) { return STR[state.lang][k]; }
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }

  function load() {
    var raw = null;
    try { raw = window.localStorage.getItem(KEY); } catch (e) { raw = null; }
    if (raw) {
      try {
        var data = JSON.parse(raw);
        var people = Array.isArray(data.people) ? data.people : [];
        state.people = people.filter(function (p) {
          return p && typeof p.id === "string" && typeof p.name === "string" && L.check({ y: p.y, m: p.m, d: p.d }, { y: 9999, m: 12, d: 31 }) === null;
        });
        state.selected = typeof data.selected === "string" ? data.selected : null;
        state.lang = data.lang === "ar" || data.lang === "en" ? data.lang : null;
      } catch (e) {
        // Keep the unreadable text so nothing is lost silently, and start clean.
        try { window.localStorage.setItem(KEY + ".unreadable", raw); } catch (e2) { /* storage full or blocked */ }
      }
    }
    if (!state.lang) state.lang = /^ar/i.test(navigator.language || "") ? "ar" : "en";
  }

  function save() {
    try { window.localStorage.setItem(KEY, JSON.stringify({ v: 1, people: state.people, selected: state.selected, lang: state.lang })); } catch (e) { /* blocked */ }
  }

  function loc() { return state.lang === "ar" ? "ar-LB-u-nu-latn" : "en-GB"; }
  function weekdayName(i) { return new Intl.DateTimeFormat(loc(), { weekday: "long", timeZone: "UTC" }).format(new Date(Date.UTC(2023, 0, 1 + i))); }
  function longDate(dt) {
    return new Intl.DateTimeFormat(loc(), { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }).format(new Date(Date.UTC(dt.y, dt.m - 1, dt.d)));
  }
  function num(n) { return new Intl.NumberFormat("en-US").format(n); }
  function unit(n, one, many) {
    if (state.lang === "ar") return t(one);
    return n === 1 ? t(one) : t(many);
  }
  function person(p) { return { y: p.y, m: p.m, d: p.d }; }
  function sorted() { return L.sortPeople(state.people.map(function (p) { return { id: p.id, name: p.name, birth: person(p) }; }), today()).map(function (x) { return byId(x.id); }); }
  function byId(id) { for (var i = 0; i < state.people.length; i++) if (state.people[i].id === id) return state.people[i]; return null; }

  function ageDetail(info) {
    var parts = [];
    if (!info.months && !info.days) return "<b>" + esc(t("exact")) + "</b>";
    if (info.months) parts.push("<b>" + info.months + "</b> " + unit(info.months, "month", "months"));
    if (info.days || !info.months) parts.push("<b>" + info.days + "</b> " + unit(info.days, "day", "days"));
    return parts.join(" " + t("and") + " ");
  }

  function renderHero() {
    var hero = $("hero");
    var p = byId(state.selected);
    if (!p) {
      hero.className = "empty";
      hero.style.removeProperty("--tint");
      hero.innerHTML = '<div class="big" aria-hidden="true">?</div><h3>' + esc(t("emptyTitle")) + "</h3><p>" + esc(t("emptyBody")) +
        '</p><button class="solid" id="empty-add" type="button">' + esc(t("emptyBtn")) + "</button>";
      $("empty-add").addEventListener("click", function () { openSheet(null); });
      return;
    }
    var td = today();
    var info = L.describe(person(p), td);
    var R = 92;
    var circ = 2 * Math.PI * R;
    var off = circ * (1 - info.progress);
    var ang = info.progress * 2 * Math.PI - Math.PI / 2;
    var dx = 120 + R * Math.cos(ang), dy = 120 + R * Math.sin(ang);
    hero.className = "hero";
    hero.style.setProperty("--tint", p.color);
    hero.innerHTML =
      '<span class="hero-name">' + esc(p.name) + "</span>" +
      '<div class="ring-wrap"><svg class="ring" viewBox="0 0 240 240" role="img" aria-label="' + info.years + " " + esc(unit(info.years, "year", "years")) + '">' +
      '<defs><linearGradient id="grad" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FEA619"/><stop offset=".6" stop-color="#E11D48"/><stop offset="1" stop-color="#4A40E0"/></linearGradient></defs>' +
      '<circle class="dash spin" cx="120" cy="120" r="112"/>' +
      '<circle class="track" cx="120" cy="120" r="' + R + '"/>' +
      '<circle class="bar" id="bar" cx="120" cy="120" r="' + R + '" stroke-dasharray="' + circ.toFixed(2) + '" stroke-dashoffset="' + circ.toFixed(2) + '" data-target="' + off.toFixed(2) + '"/>' +
      '<circle class="dot" id="dot" cx="' + dx.toFixed(2) + '" cy="' + dy.toFixed(2) + '" r="7"/></svg>' +
      '<div class="ring-center"><div class="age-num" id="age-num">' + info.years + '</div><div class="age-unit">' + esc(unit(info.years, "year", "years")) + "</div></div></div>" +
      '<div class="age-detail" id="age-detail">' + ageDetail(info) + "</div>" +
      '<div class="next">' +
      (info.isToday ? '<div class="birthday-banner" id="banner">' + esc(t("today")) + "</div>" : "") +
      '<div class="next-title">' + esc(t("next")) + "</div>" +
      '<div class="next-date" id="next-date">' + esc(weekdayName(info.weekdayNext)) + (state.lang === "ar" ? "، " : ", ") + esc(longDate(info.next)) + " · " + esc(t("turning")) + " " + info.turning + "</div>" +
      '<div class="tiles" id="tiles"></div></div>' +
      '<div class="chips"><div class="chip" id="chip-born"><small>' + esc(t("bornShort")) + "</small>" + esc(weekdayName(info.weekdayBorn)) + "</div>" +
      '<div class="chip" id="chip-lived"><b>' + num(info.daysLived) + "</b><small>" + esc(t("livedShort")) + "</small></div></div>";
    tick();
    requestAnimationFrame(function () {
      var bar = $("bar");
      if (bar) bar.setAttribute("stroke-dashoffset", bar.getAttribute("data-target"));
    });
    var key = p.id + "|" + L.iso(td);
    if (info.isToday && confettiFor !== key) { confettiFor = key; burst(); }
  }

  function tick() {
    var p = byId(state.selected);
    var tiles = $("tiles");
    if (!p || !tiles) return;
    var info = L.describe(person(p), today());
    var c = L.countdown(info.next, nowMs());
    function tile(v, k) { return '<div class="tile"><b>' + String(v).padStart(2, "0") + "</b><span>" + esc(t(k)) + "</span></div>"; }
    tiles.innerHTML = tile(c.days, "d") + tile(c.hours, "h") + tile(c.minutes, "m") + tile(c.seconds, "s");
    var td = L.iso(today());
    if (lastToday && td !== lastToday) { lastToday = td; render(); }
  }

  function dueText(info) {
    if (info.isToday) return t("todayCard");
    if (info.daysUntil === 1) return t("turns") + " " + info.turning + " " + t("tomorrow");
    return t("turns") + " " + info.turning + " " + t("inDays") + " " + info.daysUntil + " " + unit(info.daysUntil, "day", "days");
  }

  function renderList() {
    var ul = $("list");
    var td = today();
    ul.innerHTML = "";
    $("people-title").hidden = state.people.length === 0;
    $("tools").hidden = state.people.length < 2;
    $("search").placeholder = t("search");
    $("month").textContent = t("monthTab");
    $("month").setAttribute("aria-pressed", monthOnly ? "true" : "false");
    var q = query.trim().toLowerCase();
    var shown = sorted().filter(function (p) {
      if (q && p.name.toLowerCase().indexOf(q) < 0) return false;
      if (monthOnly) { var n = L.describe(person(p), td).next; if (n.m !== td.m || n.y !== td.y) return false; }
      return true;
    });
    if (state.people.length && !shown.length) {
      var none = document.createElement("li");
      none.className = "card"; none.textContent = t("noMatch");
      ul.appendChild(none);
    }
    shown.forEach(function (p) {
      var info = L.describe(person(p), td);
      var li = document.createElement("li");
      li.className = "card" + (p.id === state.selected ? " selected" : "") + (info.isToday ? " today" : "");
      li.style.setProperty("--tint", p.color);
      li.setAttribute("data-id", p.id);
      li.tabIndex = 0;
      var initial = Array.from(p.name.trim())[0] || "?";
      var badge = info.isToday ? t("todayCard") : (info.daysUntil === 1 ? t("tomorrow") : info.daysUntil + " " + unit(info.daysUntil, "day", "days") + " " + t("left"));
      li.innerHTML = '<div class="avatar" aria-hidden="true">' + esc(initial.toUpperCase()) + '</div><div class="card-body"><div class="card-name">' + esc(p.name) + '</div><div class="card-sub">' + esc(t("turns") + " " + info.turning + " · " + weekdayName(info.weekdayNext)) +
        '</div></div><span class="badge">' + esc(badge) + '</span><div class="card-btns"><button class="icon-btn" data-act="edit" type="button" aria-label="' + esc(t("edit")) + '">✎</button>' +
        '<button class="icon-btn' + (armedId === p.id ? " armed" : "") + '" data-act="del" type="button" aria-label="' + esc(t("del")) + '">' + (armedId === p.id ? esc(t("sure")) : "✕") + "</button></div>";
      li.addEventListener("click", function (ev) {
        var btn = ev.target.closest ? ev.target.closest("button") : null;
        var act = btn && btn.getAttribute("data-act");
        if (act === "edit") { openSheet(p.id); return; }
        if (act === "del") {
          if (armedId === p.id) { remove(p.id); } else { armedId = p.id; renderList(); }
          return;
        }
        armedId = null;
        state.selected = p.id; save(); render();
      });
      li.addEventListener("keydown", function (ev) { if (ev.key === "Enter" && ev.target === li) li.click(); });
      ul.appendChild(li);
    });
  }

  function remove(id) {
    state.people = state.people.filter(function (p) { return p.id !== id; });
    armedId = null;
    if (state.selected === id) { var s = sorted(); state.selected = s.length ? s[0].id : null; }
    save(); render();
  }

  function renderStatic() {
    var html = document.documentElement;
    html.lang = state.lang; html.dir = state.lang === "ar" ? "rtl" : "ltr";
    $("brand").textContent = t("brand");
    $("lang").textContent = t("lang");
    $("people-title").textContent = t("people");
    $("add-label").textContent = t("add");
    $("name-label").textContent = t("name");
    $("date-label").textContent = t("date");
    $("color-label").textContent = t("color");
    $("cancel").textContent = t("cancel");
    $("save").textContent = t("save");
    $("sheet-title").textContent = editingId ? t("editTitle") : t("addTitle");
    document.title = state.lang === "ar" ? "أيام · Ayyam" : "Ayyam · أيام";
  }

  function render() {
    lastToday = L.iso(today());
    if (!byId(state.selected)) { var s = sorted(); state.selected = s.length ? s[0].id : null; }
    renderStatic(); renderHero(); renderList();
  }

  function openSheet(id) {
    editingId = id;
    var p = id ? byId(id) : null;
    $("name").value = p ? p.name : "";
    $("date").value = p ? L.iso(person(p)) : "";
    $("date").max = L.iso(today());
    chosenColor = p ? p.color : PALETTE[state.people.length % PALETTE.length];
    drawSwatches(); drawPreview();
    showError("");
    $("sheet-title").textContent = id ? t("editTitle") : t("addTitle");
    $("sheet").hidden = false;
    setTimeout(function () { try { $("name").focus(); } catch (e) { /* ignore */ } }, 50);
  }
  function drawSwatches() {
    var box = $("swatches");
    box.innerHTML = "";
    PALETTE.forEach(function (c) {
      var b = document.createElement("button");
      b.type = "button"; b.className = "swatch"; b.style.setProperty("--c", c);
      b.setAttribute("aria-label", c); b.setAttribute("aria-pressed", c === chosenColor ? "true" : "false");
      b.addEventListener("click", function () { chosenColor = c; drawSwatches(); });
      box.appendChild(b);
    });
  }
  function drawPreview() {
    var dt = L.parseIso($("date").value);
    var el = $("preview");
    if (!dt || L.check(dt, today())) { el.textContent = ""; el.hidden = true; return; }
    var info = L.describe(dt, today());
    el.hidden = false;
    el.textContent = info.years + " " + t("previewOld") + " · " + t("previewNext") + " " + info.daysUntil + " " + unit(info.daysUntil, "day", "days");
  }
  function closeSheet() { $("sheet").hidden = true; editingId = null; }
  function showError(msg) { var e = $("error"); e.textContent = msg; e.hidden = !msg; }

  function submit(ev) {
    ev.preventDefault();
    var name = $("name").value.trim();
    var raw = $("date").value;
    if (!name) { showError(t("eName")); return; }
    var dt = L.parseIso(raw);
    if (!dt) { showError(t("eEmpty")); return; }
    var bad = L.check(dt, today());
    if (bad) { showError(t(bad === "invalid" ? "eInvalid" : bad === "future" ? "eFuture" : "eOld")); return; }
    if (editingId) {
      var p = byId(editingId);
      p.name = name; p.y = dt.y; p.m = dt.m; p.d = dt.d; p.color = chosenColor;
      state.selected = p.id;
    } else {
      var id = "p" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
      state.people.push({ id: id, name: name, y: dt.y, m: dt.m, d: dt.d, color: chosenColor });
      state.selected = id;
    }
    save(); closeSheet(); render();
  }

  function burst() {
    if (window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    var cv = $("confetti");
    var ctx = cv.getContext && cv.getContext("2d");
    if (!ctx) return;
    cv.width = window.innerWidth; cv.height = window.innerHeight;
    var cols = ["#E11D48", "#FEA619", "#4A40E0", "#059669", "#1C192C"];
    var bits = [];
    for (var i = 0; i < 110; i++) {
      bits.push({ x: cv.width / 2, y: cv.height * 0.35, vx: (Math.random() - 0.5) * 14, vy: -Math.random() * 12 - 3, r: Math.random() * 6 + 3, a: Math.random() * 6, va: (Math.random() - 0.5) * 0.4, c: cols[i % cols.length] });
    }
    var frames = 0;
    (function step() {
      ctx.clearRect(0, 0, cv.width, cv.height);
      bits.forEach(function (b) {
        b.x += b.vx; b.y += b.vy; b.vy += 0.28; b.vx *= 0.99; b.a += b.va;
        ctx.save(); ctx.translate(b.x, b.y); ctx.rotate(b.a); ctx.fillStyle = b.c; ctx.fillRect(-b.r, -b.r / 2, b.r * 2, b.r); ctx.restore();
      });
      frames++;
      if (frames < 220) requestAnimationFrame(step); else ctx.clearRect(0, 0, cv.width, cv.height);
    })();
  }

  function init() {
    load();
    $("lang").addEventListener("click", function () { state.lang = state.lang === "ar" ? "en" : "ar"; save(); render(); });
    $("add").addEventListener("click", function () { openSheet(null); });
    $("cancel").addEventListener("click", closeSheet);
    $("scrim").addEventListener("click", closeSheet);
    $("form").addEventListener("submit", submit);
    $("date").addEventListener("input", drawPreview);
    $("search").addEventListener("input", function () { query = $("search").value; renderList(); });
    $("month").addEventListener("click", function () { monthOnly = !monthOnly; renderList(); });
    document.addEventListener("keydown", function (ev) { if (ev.key === "Escape" && !$("sheet").hidden) closeSheet(); });
    render();
    if (location.hash === "#add") openSheet(null);
    setInterval(tick, 1000);
  }

  window.Ayyam = { state: state, render: render };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init); else init();
})();
