/* Disturb Me website: language and theme toggles, scroll reveal, gallery, the live Cover screen demo, docs helpers. */
(function () {
  "use strict";
  var d = document.documentElement;
  var reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var $ = function (s, r) { return (r || document).querySelector(s); };
  var $$ = function (s, r) { return Array.prototype.slice.call((r || document).querySelectorAll(s)); };
  var lang = function () { return d.getAttribute("data-lang") || "en"; };
  var store = function (k, v) { try { localStorage.setItem(k, v); } catch (e) {} };

  /* Page title in the chosen language: <html data-title-en="…" data-title-bn="…"> */
  function syncTitle() {
    var t = d.getAttribute("data-title-" + lang());
    if (t) document.title = t;
  }

  /* Language */
  function setLang(l) {
    d.setAttribute("data-lang", l);
    d.setAttribute("lang", l);
    store("dm-lang", l);
    syncTitle();
    $$("[data-action='lang']").forEach(function (b) {
      b.setAttribute("aria-label", l === "bn" ? "Switch to English" : "বাংলায় দেখুন");
    });
    document.dispatchEvent(new CustomEvent("dm:lang"));
  }
  $$("[data-action='lang']").forEach(function (b) {
    b.addEventListener("click", function () { setLang(lang() === "bn" ? "en" : "bn"); });
  });
  setLang(lang());

  /* Theme: light unless the visitor picked dark. */
  function isDark() {
    return d.getAttribute("data-theme") === "dark";
  }
  function syncThemeButtons() {
    $$("[data-action='theme']").forEach(function (b) {
      b.setAttribute("aria-pressed", String(isDark()));
      b.setAttribute("aria-label", isDark() ? "Use light theme" : "Use dark theme");
    });
    var meta = $("meta[name='theme-color']");
    if (meta) meta.setAttribute("content", isDark() ? "#0b1412" : "#f7f5f0");
  }
  $$("[data-action='theme']").forEach(function (b) {
    b.addEventListener("click", function () {
      var next = isDark() ? "light" : "dark";
      d.setAttribute("data-theme", next);
      store("dm-theme", next);
      syncThemeButtons();
    });
  });
  syncThemeButtons();

  /* Header: border once scrolled; mobile menu */
  var header = $(".site-header");
  if (header) {
    var onScroll = function () { header.classList.toggle("scrolled", window.scrollY > 8); };
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
  }
  var menuBtn = $("[data-action='menu']");
  var nav = $(".nav");
  if (menuBtn && nav) {
    menuBtn.addEventListener("click", function () {
      var open = nav.classList.toggle("open");
      menuBtn.setAttribute("aria-expanded", String(open));
    });
    $$("a", nav).forEach(function (a) {
      a.addEventListener("click", function () { nav.classList.remove("open"); menuBtn.setAttribute("aria-expanded", "false"); });
    });
  }

  /* Reveal on scroll */
  if ("IntersectionObserver" in window && !reduceMotion) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); } });
    }, { rootMargin: "0px 0px -8% 0px" });
    $$(".reveal").forEach(function (el) { io.observe(el); });
  } else {
    $$(".reveal").forEach(function (el) { el.classList.add("in"); });
  }

  /* Hero phone shows the screenshot in the chosen language */
  function syncHeroShot() {
    var img = $("[data-shot-en]");
    if (img) img.src = img.getAttribute("data-shot-" + lang());
  }
  document.addEventListener("dm:lang", syncHeroShot);
  syncHeroShot();

  /* Gallery arrows */
  var shots = $(".shots");
  $$("[data-scroll]").forEach(function (b) {
    b.addEventListener("click", function () {
      if (!shots) return;
      var step = shots.firstElementChild ? shots.firstElementChild.getBoundingClientRect().width + 22 : 260;
      shots.scrollBy({ left: Number(b.getAttribute("data-scroll")) * step, behavior: reduceMotion ? "auto" : "smooth" });
    });
  });

  $$("[data-year]").forEach(function (el) { el.textContent = String(new Date().getFullYear()); });

  /* ---------- Live Cover screen demo (mirrors the app's rules) ---------- */
  var demo = $("[data-demo]");
  if (demo) initDemo(demo);

  function initDemo(root) {
    var total = 10 * 60;
    var left = total;
    var level = "normal";
    var bar = $(".ring .bar", root);
    var time = $(".ring .time b", root);
    var reasons = $(".reasons", root);
    var toast = $(".toast", root);
    var sos = $(".round.sos", root);
    var holdRing = $(".round.sos .hold circle", root);
    var holdHint = $("[data-hold-hint]", root);
    var CIRC = 427;
    var HOLD_CIRC = 201;
    var paused = false;
    var toastTimer;

    function digits(s) {
      return lang() === "bn" ? s.replace(/\d/g, function (c) { return "০১২৩৪৫৬৭৮৯"[c]; }) : s;
    }
    function render() {
      var m = Math.floor(left / 60), s = left % 60;
      time.textContent = digits(m + ":" + (s < 10 ? "0" : "") + s);
      bar.style.strokeDashoffset = String(CIRC * (1 - left / total));
    }
    setInterval(function () {
      if (paused) return;
      left = left > 0 ? left - 1 : total;
      render();
    }, 1000);
    document.addEventListener("dm:lang", render);
    render();

    function showToast(key) {
      $$("[data-toast]", toast).forEach(function (t) { t.hidden = t.getAttribute("data-toast") !== key; });
      toast.classList.add("show");
      clearTimeout(toastTimer);
      toastTimer = setTimeout(function () { toast.classList.remove("show"); }, 2600);
    }

    /* Strictness switch: changes how Emergency behaves, like in the app */
    $$("[data-level]").forEach(function (b) {
      b.addEventListener("click", function () {
        level = b.getAttribute("data-level");
        $$("[data-level]").forEach(function (x) { x.setAttribute("aria-pressed", String(x === b)); });
        $$("[data-level-text]").forEach(function (t) { t.hidden = t.getAttribute("data-level-text") !== level; });
        if (holdHint) holdHint.hidden = level !== "normal";
        resetHold();
      });
    });

    $("[data-demo-call]", root).addEventListener("click", function () { showToast("call"); });
    $("[data-demo-sms]", root).addEventListener("click", function () { showToast("sms"); });

    function openReasons() { paused = true; reasons.classList.add("show"); var f = $("button", reasons); if (f) f.focus(); }
    function closeReasons() { reasons.classList.remove("show"); paused = false; sos.focus(); }
    $$("[data-reason]", reasons).forEach(function (b) {
      b.addEventListener("click", function () { closeReasons(); showToast("aside"); });
    });
    $("[data-reason-cancel]", reasons).addEventListener("click", closeReasons);

    /* Easy: a tap opens the reasons. Normal: hold for 5 seconds; letting go early empties the ring. */
    var raf = 0, start = 0, holding = false;
    function resetHold() {
      holding = false;
      cancelAnimationFrame(raf);
      holdRing.style.strokeDashoffset = String(HOLD_CIRC);
    }
    function frame(now) {
      if (!holding) return;
      var p = Math.min(1, (now - start) / 5000);
      holdRing.style.strokeDashoffset = String(HOLD_CIRC * (1 - p));
      if (p >= 1) {
        resetHold();
        if (navigator.vibrate) navigator.vibrate(60);
        openReasons();
        return;
      }
      raf = requestAnimationFrame(frame);
    }
    sos.addEventListener("pointerdown", function (e) {
      if (level === "easy") return;
      e.preventDefault();
      holding = true;
      start = performance.now();
      raf = requestAnimationFrame(frame);
    });
    ["pointerup", "pointerleave", "pointercancel"].forEach(function (ev) {
      sos.addEventListener(ev, function () { if (holding) { resetHold(); showToast("keep"); } });
    });
    sos.addEventListener("click", function () { if (level === "easy") openReasons(); });
    /* Keyboard: Enter or Space held works like a finger. */
    sos.addEventListener("keydown", function (e) {
      if ((e.key === "Enter" || e.key === " ") && !e.repeat) {
        e.preventDefault();
        if (level === "easy") { openReasons(); return; }
        holding = true; start = performance.now(); raf = requestAnimationFrame(frame);
      }
    });
    sos.addEventListener("keyup", function (e) {
      if ((e.key === "Enter" || e.key === " ") && holding) { resetHold(); showToast("keep"); }
    });
    reasons.addEventListener("keydown", function (e) { if (e.key === "Escape") closeReasons(); });
  }

  /* ---------- Docs: active section, filter, brand guides ---------- */
  var toc = $(".toc");
  if (toc) {
    var links = $$("a[href^='#']", toc);
    var sections = links.map(function (a) { return document.getElementById(a.getAttribute("href").slice(1)); }).filter(Boolean);
    if ("IntersectionObserver" in window) {
      var spy = new IntersectionObserver(function (entries) {
        entries.forEach(function (e) {
          if (!e.isIntersecting) return;
          links.forEach(function (a) { a.classList.toggle("active", a.getAttribute("href") === "#" + e.target.id); });
        });
      }, { rootMargin: "-20% 0px -70% 0px" });
      sections.forEach(function (s) { spy.observe(s); });
    }
    var filter = $("input[type='search']", toc);
    if (filter) {
      filter.addEventListener("input", function () {
        var q = filter.value.trim().toLowerCase();
        sections.forEach(function (s, i) {
          var hit = !q || s.textContent.toLowerCase().indexOf(q) !== -1;
          s.hidden = !hit;
          links[i].parentElement.hidden = !hit;
        });
      });
    }
  }
  $$("[data-brand]").forEach(function (b) {
    b.addEventListener("click", function () {
      var id = b.getAttribute("data-brand");
      $$("[data-brand]").forEach(function (x) { x.setAttribute("aria-pressed", String(x === b)); });
      $$("[data-brand-panel]").forEach(function (p) { p.hidden = p.getAttribute("data-brand-panel") !== id; });
    });
  });
})();
