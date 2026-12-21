/* Runs before first paint: language (saved, ?lang=, or the browser's) and theme (light unless dark was picked). */
(function () {
  var d = document.documentElement;
  var lang = "en";
  try {
    var q = new URLSearchParams(location.search).get("lang");
    var saved = localStorage.getItem("dm-lang");
    lang = q === "bn" || q === "en" ? q : saved || ((navigator.language || "").toLowerCase().indexOf("bn") === 0 ? "bn" : "en");
    var theme = localStorage.getItem("dm-theme");
    d.setAttribute("data-theme", theme === "dark" ? "dark" : "light");
  } catch (e) {}
  d.setAttribute("data-lang", lang);
  d.setAttribute("lang", lang);
})();
