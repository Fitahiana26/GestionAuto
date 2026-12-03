(function () {
  "use strict";

  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ---------- Les voitures (exemples à remplacer) ----------
     Pour chaque voiture, la partie 3D :
       model3d  : le fichier 3D de la voiture, à mettre dans le dossier "modeles" (à côté de ce fichier HTML),
                  par exemple "modeles/hilux.glb". Laisse "" tant que tu n'as pas de fichier :
                  le studio affiche alors la voiture 3D simplifiée.
                  Le fichier .js du même nom (modeles/tucson.js) sert quand on ouvre le site en double-cliquant.
       rotate3d : si la voiture recule au lieu d'avancer quand elle arrive, mets 180.
       credit3d : le nom de l'auteur du modèle 3D, par exemple "Jean Dupont, Sketchfab".
       credit3dUrl : le lien vers la page du modèle 3D (le crédit devient cliquable).
       len3d    : (facultatif) la longueur réelle de la voiture en mètres, par exemple 4.5.
  */
  var CARS = [
    { id: "tucson", brand: "Hyundai", model: "Tucson", year: 2021, body: "suv", shape: "suv", fuel: "Diesel", gear: "Automatique", km: 38000, city: "Toamasina", price: 128000000, color: "#1D4ED8", badge: "Première main", history: ["1 seul propriétaire", "Factures d'entretien disponibles", "Contrôle technique OK"], model3d: "modeles/tucson.glb", rotate3d: 0, credit3d: "Ddiaz Design, Sketchfab", credit3dUrl: "https://sketchfab.com/3d-models/2022-hyundai-tucson-l-270t-6e69767042b2453ea91d533076821636" },
    { id: "prado", brand: "Toyota", model: "Land Cruiser Prado", year: 2018, body: "suv", shape: "suv", fuel: "Diesel", gear: "Automatique", km: 98000, city: "Antananarivo", price: 185000000, color: "#3B4A5A", badge: "Vérifiée", history: ["Carnet d'entretien complet", "Pneus récents", "Jamais accidentée"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "mx5", brand: "Mazda", model: "MX-5", year: 2018, body: "sport", shape: "coupe", fuel: "Essence", gear: "Manuelle", km: 41000, city: "Antananarivo", price: 89000000, color: "#C2410C", badge: "Coup de cœur", history: ["A toujours dormi au garage", "Entretien à jour"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "hilux", brand: "Toyota", model: "Hilux", year: 2020, body: "pickup", shape: "pickup", fuel: "Diesel", gear: "Manuelle", km: 85000, city: "Mahajanga", price: 135000000, color: "#E8ECF1", badge: "Vérifiée", history: ["Usage privé", "Jamais utilisé sur chantier", "Attelage"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "swift", brand: "Suzuki", model: "Swift", year: 2022, body: "citadine", shape: "hatch", fuel: "Essence", gear: "Automatique", km: 17000, city: "Antsirabe", price: 52000000, color: "#EAB308", badge: "Presque neuve", history: ["1 seul propriétaire", "Révision faite"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "rav4", brand: "Toyota", model: "RAV4", year: 2019, body: "suv", shape: "suv", fuel: "Hybride", gear: "Automatique", km: 70000, city: "Antananarivo", price: 112000000, color: "#B91C1C", badge: "Baisse de prix", history: ["Entretien chez le concessionnaire", "Batterie hybride contrôlée"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "sportage", brand: "Kia", model: "Sportage", year: 2020, body: "suv", shape: "suv", fuel: "Diesel", gear: "Automatique", km: 55000, city: "Antananarivo", price: 98000000, color: "#0F766E", badge: "", history: ["Pneus neufs", "Contrôle technique OK"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "yaris", brand: "Toyota", model: "Yaris", year: 2019, body: "citadine", shape: "hatch", fuel: "Essence", gear: "Manuelle", km: 62000, city: "Antananarivo", price: 45000000, color: "#E63946", badge: "", history: ["Idéale en ville", "Climatisation révisée"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "classec", brand: "Mercedes-Benz", model: "Classe C Coupé", year: 2017, body: "sport", shape: "coupe", fuel: "Essence", gear: "Automatique", km: 76000, city: "Toamasina", price: 118000000, color: "#9CA3AF", badge: "Vérifiée", history: ["Carnet et factures", "Intérieur cuir"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" },
    { id: "navara", brand: "Nissan", model: "Navara", year: 2019, body: "pickup", shape: "pickup", fuel: "Diesel", gear: "Manuelle", km: 110000, city: "Fianarantsoa", price: 105000000, color: "#B45309", badge: "", history: ["Double cabine", "Attelage"], model3d: "", rotate3d: 0, credit3d: "", credit3dUrl: "" }
  ];
  var FEATURED = ["tucson", "prado", "mx5", "hilux", "swift"];
  var BODIES = [["all", "Tout"], ["suv", "SUV et 4x4"], ["pickup", "Pick-up"], ["citadine", "Citadines"], ["sport", "Sportives"]];
  var BODY_LABEL = { suv: "SUV et 4x4", pickup: "Pick-up", citadine: "Citadine", sport: "Sportive" };
  var GROUPS = [
    { key: "fuel", title: "Carburant", opts: [["Essence", "Essence"], ["Diesel", "Diesel"], ["Hybride", "Hybride"], ["Électrique", "Électrique"]], test: function (c, v) { return c.fuel === v; } },
    { key: "year", title: "Année", opts: [[2018, "2018 et plus"], [2020, "2020 et plus"], [2022, "2022 et plus"]], test: function (c, v) { return c.year >= v; } }
  ];
  var byId = {};
  CARS.forEach(function (c) { byId[c.id] = c; });
  var API_RESULTS = CARS.slice();
  var searchSequence = 0;
  var hasRenderedCatalog = false;
  var backendSortedResults = false;

  /* ---------- Outils ---------- */
  var nf = new Intl.NumberFormat("fr-FR");
  function fmt(n) { return nf.format(Math.round(n)); }
  function fmtKm(n) { return n == null ? "Non renseigné" : fmt(n) + " km"; }
  function fmtM(n) { return nf.format(Math.round(n / 1e6)) + " M"; }
  function esc(s) { return String(s).replace(/[&<>"']/g, function (ch) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]; }); }
  function $(id) { return document.getElementById(id); }
  function normalizeApiCar(car, index) {
    var category = car.category || {}, fuelType = car.fuelType || {};
    var model = car.model || car.nameCar || "Voiture";
    var categoryLabel = category.libelle || "Autre";
    var categoryId = category.id == null ? "other" : String(category.id);
    var shapeText = (categoryLabel + " " + model).toLowerCase();
    var shape = /pick.?up|navara|hilux/.test(shapeText) ? "pickup"
      : /sport|coup[eé]|mx-5|classe c/.test(shapeText) ? "coupe"
        : /citadine|hatch|swift|yaris/.test(shapeText) ? "hatch" : "suv";
    var palette = ["#1D4ED8", "#3B4A5A", "#C2410C", "#0F766E", "#B91C1C"];
    var color = typeof car.color === "string" && /^#[0-9a-f]{6}$/i.test(car.color)
      ? car.color : palette[index % palette.length];
    var dateAdded = car.dateAdded || "";
    var year = Number(car.years) || Number(dateAdded.slice(0, 4)) || 0;
    return {
      id: String(car.id),
      brand: car.brand && car.brand.libelle ? car.brand.libelle : "Marque inconnue",
      model: model,
      year: year,
      dateAdded: dateAdded,
      body: categoryId,
      categoryLabel: categoryLabel,
      shape: shape,
      fuel: fuelType.libelle || "Non renseigné",
      fuelId: fuelType.id == null ? "" : String(fuelType.id),
      gear: "Non renseignée",
      km: car.mileage == null ? null : Number(car.mileage),
      city: "Non renseignée",
      price: car.price == null ? 0 : Number(car.price),
      color: color,
      badge: "",
      history: [],
      model3d: "",
      rotate3d: 0,
      credit3d: "",
      credit3dUrl: ""
    };
  }
  function mix(a, b, t) {
    var pa = parseInt(a.slice(1), 16), pb = parseInt(b.slice(1), 16);
    return "#" + [16, 8, 0].map(function (s) {
      var x = (pa >> s) & 255, y = (pb >> s) & 255;
      return Math.round(x + (y - x) * t).toString(16).padStart(2, "0");
    }).join("");
  }
  function monthly(price, apportPct, months, rate) {
    var P = price * (1 - apportPct / 100);
    var r = rate / 100 / 12;
    return r === 0 ? P / months : P * r / (1 - Math.pow(1 + r, -months));
  }
  function tween(el, to, dur, format) {
    var from = parseFloat(el.getAttribute("data-v") || "0");
    el.setAttribute("data-v", String(to));
    if (reduce || from === to) { el.textContent = format(to); return; }
    var t0 = performance.now();
    function step(now) {
      var t = Math.min(1, (now - t0) / dur);
      var e = 1 - Math.pow(1 - t, 3);
      el.textContent = format(from + (to - from) * e);
      if (t < 1) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
  }
  var ICON = {
    heart: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"/></svg>',
    x: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>',
    xl: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>',
    check: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#9C8565" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12l4 4 10-10"/></svg>',
    turn: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 12a9 9 0 1 1-2.6-6.4"/><path d="M21 3v6h-6"/></svg>'
  };

  /* ---------- Dessin des voitures (vue de côté) ---------- */
  var SH = {
    coupe: { body: "M40 164L40 142Q42 120 72 114L192 100Q236 60 304 52L382 52Q444 56 494 94L548 106Q566 110 566 132L566 164Q563 172 550 172L512 172A52 52 0 0 0 408 172L196 172A52 52 0 0 0 92 172L54 172Q40 172 40 164Z", win: "M210 100Q246 66 304 60L334 60L334 100ZM346 60L380 60Q432 64 470 96L470 100L346 100Z", light: "M42 132Q50 122 76 118L78 126Q56 130 44 138Z", shine: "M80 126L548 118L548 122L80 131Z", tail: "M554 112h12v14h-12z", extra: "", a: 144, b: 460, y: 172, r: 42 },
    suv: { body: "M36 162L36 126Q38 106 64 102L168 94L218 48Q224 42 236 42L498 42Q518 42 528 58L556 98Q566 102 566 120L566 162Q564 170 552 170L514 170A54 54 0 0 0 406 170L198 170A54 54 0 0 0 90 170L48 170Q36 170 36 162Z", win: "M182 94L226 52L300 52L300 94ZM312 52L404 52L404 94L312 94ZM416 52L494 52Q508 52 516 64L536 94L416 94Z", light: "M38 116Q44 106 66 104L68 112Q50 114 40 122Z", shine: "M70 120L556 114L556 118L70 125Z", tail: "M556 108h10v18h-10z", extra: "M240 36h250v5h-250z", a: 144, b: 460, y: 170, r: 44 },
    hatch: { body: "M50 164L50 132Q52 114 80 110L172 100Q214 54 282 48L432 48Q470 50 498 80L530 114Q540 120 540 138L540 164Q538 172 526 172L488 172A50 50 0 0 0 388 172L208 172A50 50 0 0 0 108 172L62 172Q50 172 50 164Z", win: "M188 100Q224 62 282 56L330 56L330 100ZM342 56L428 56Q462 58 486 86L496 100L342 100Z", light: "M52 124Q58 114 82 112L84 120Q64 122 54 130Z", shine: "M84 128L534 124L534 128L84 133Z", tail: "M530 118h10v16h-10z", extra: "", a: 158, b: 438, y: 172, r: 40 },
    pickup: { body: "M30 160L30 122Q32 104 58 100L160 92L206 46Q212 40 224 40L330 40Q344 40 346 54L350 98L566 98Q572 98 572 106L572 160Q570 170 558 170L512 170A52 52 0 0 0 408 170L196 170A52 52 0 0 0 92 170L42 170Q30 170 30 160Z", win: "M174 92L214 50L262 50L262 92ZM274 50L330 50Q336 50 337 58L340 92L274 92Z", light: "M32 112Q38 102 60 100L62 108Q44 110 34 118Z", shine: "M64 118L566 114L566 118L64 123Z", tail: "M564 108h8v18h-8z", extra: "M350 98L566 98L566 106L350 106Z", a: 144, b: 460, y: 170, r: 42 }
  };
  function wheelSVG(cx, s, uid) {
    var r = s.r, r2 = Math.round(r * 0.62), out = "";
    for (var k = 0; k < 5; k++) {
      out += '<rect x="' + (cx - 3) + '" y="' + (s.y - r2 + 3) + '" width="6" height="' + (r2 - 5) + '" rx="3" fill="#6B727C" transform="rotate(' + (k * 72) + ' ' + cx + ' ' + s.y + ')"/>';
    }
    return '<g class="wheel" style="transform-origin:' + cx + 'px ' + s.y + 'px">' +
      '<circle cx="' + cx + '" cy="' + s.y + '" r="' + r + '" fill="#16181C"/>' +
      '<circle cx="' + cx + '" cy="' + s.y + '" r="' + (r - 6) + '" fill="#23262B"/>' +
      '<circle cx="' + cx + '" cy="' + s.y + '" r="' + r2 + '" fill="url(#rim-' + uid + ')"/>' + out +
      '<circle cx="' + cx + '" cy="' + s.y + '" r="' + Math.round(r * 0.17) + '" fill="#3A3E46"/></g>';
  }
  function carSVG(c, uid, label) {
    var s = SH[c.shape], col = c.color;
    var hi = mix(col, "#ffffff", 0.38), lo = mix(col, "#000000", 0.38);
    var gy = s.y + s.r;
    return '<svg class="car-svg" viewBox="0 0 600 236" ' + (label === false ? 'aria-hidden="true"' : 'role="img" aria-label="' + esc(c.brand + " " + c.model) + ', vue de côté"') + '>' +
      '<defs>' +
      '<linearGradient id="b-' + uid + '" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="' + hi + '"/><stop offset=".48" stop-color="' + col + '"/><stop offset="1" stop-color="' + lo + '"/></linearGradient>' +
      '<linearGradient id="w-' + uid + '" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#465264"/><stop offset=".5" stop-color="#141920"/><stop offset="1" stop-color="#26303C"/></linearGradient>' +
      '<radialGradient id="rim-' + uid + '" cx=".38" cy=".32" r=".85"><stop offset="0" stop-color="#EEF1F4"/><stop offset=".6" stop-color="#A3AAB4"/><stop offset="1" stop-color="#5F656E"/></radialGradient>' +
      '</defs>' +
      '<ellipse cx="300" cy="' + gy + '" rx="272" ry="10" fill="#000" opacity=".2"/>' +
      '<path d="' + s.body + '" fill="url(#b-' + uid + ')"/>' +
      '<path d="' + s.win + '" fill="url(#w-' + uid + ')"/>' +
      (s.extra ? '<path d="' + s.extra + '" fill="#000" opacity=".25"/>' : "") +
      '<path d="' + s.shine + '" fill="#fff" opacity=".38"/>' +
      '<path d="' + s.light + '" fill="#FFF7DA"/>' +
      '<path d="' + s.tail + '" fill="#E5372B"/>' +
      wheelSVG(s.a, s, uid) + wheelSVG(s.b, s, uid) +
      '</svg>';
  }

  /* ---------- État ---------- */
  var prices = CARS.map(function (c) { return c.price; });
  var PMIN = Math.floor(Math.min.apply(null, prices) / 5e6) * 5e6;
  var PMAX = Math.ceil(Math.max.apply(null, prices) / 5e6) * 5e6;
  var state = {
    q: "", body: "all", min: PMIN, max: PMAX,
    fuel: null, gear: null, year: 0, city: null,
    onlyFav: false, sort: "recent",
    favs: new Set(), cmp: new Set(), studio: FEATURED[0]
  };
  var SORTS = {
    recent: function (a, b) { return (Date.parse(b.dateAdded || "") - Date.parse(a.dateAdded || "")) || (b.year - a.year); },
    pa: function (a, b) { return a.price - b.price; },
    pd: function (a, b) { return b.price - a.price; }
  };
  function matches(c, ex) {
    var q = state.q.trim().toLowerCase();
    if (ex !== "q" && q && (c.brand + " " + c.model).toLowerCase().indexOf(q) < 0) return false;
    if (ex !== "body" && state.body !== "all" && c.body !== state.body) return false;
    if (ex !== "budget" && (c.price < state.min || c.price > state.max)) return false;
    if (ex !== "fuel" && state.fuel && c.fuelId !== state.fuel) return false;
    if (ex !== "year" && state.year && c.year < state.year) return false;
    if (ex !== "fav" && state.onlyFav && !state.favs.has(c.id)) return false;
    return true;
  }

  /* ---------- Titre animé ---------- */
  (function () {
    var h1 = $("hero-title");
    var text = h1.textContent.trim();
    var accent = (h1.getAttribute("data-accent") || "").toLowerCase(); // le mot écrit en bleu italique
    var i = 0;
    h1.setAttribute("aria-label", text);
    h1.innerHTML = '<span aria-hidden="true">' + text.split(" ").map(function (w) {
      var isAccent = accent && w.toLowerCase().replace(/[.,;:!?]+$/, "") === accent;
      return '<span class="word' + (isAccent ? " accent" : "") + '">' + Array.from(w).map(function (ch) {
        return '<span class="ch" style="--i:' + (i++) + '">' + esc(ch) + "</span>";
      }).join("") + "</span>";
    }).join(" ") + "</span>";
  })();

  /* ---------- Navigation ---------- */
  var nav = $("nav");
  function onScroll() { nav.classList.toggle("scrolled", window.scrollY > 24); }
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  /* ---------- Studio ---------- */
  var hero = $("hero"), heroInfo = $("hero-info"), featList = $("feat-list");
  featList.innerHTML = FEATURED.map(function (id) {
    var c = byId[id];
    return '<button class="feat" type="button" data-id="' + id + '" aria-pressed="false"><span class="dot" style="background:' + c.color + '"></span>' + esc(c.model) + "</button>";
  }).join("");

  function setStudio(id, first) {
    var c = byId[id];
    if (!c) return;
    state.studio = id;
    hero.style.setProperty("--paint", c.color);
    $("hero-name").textContent = c.brand + " " + c.model;
    $("hs-year").textContent = c.year;
    $("hs-km").textContent = fmtKm(c.km);
    $("hs-fuel").textContent = c.fuel;
    $("hs-price").textContent = fmt(c.price) + " Ar";
    if (!first && !reduce) {
      heroInfo.animate([{ opacity: 0, transform: "translateY(10px)" }, { opacity: 1, transform: "none" }], { duration: 500, easing: "cubic-bezier(.2,.8,.2,1)" });
    }
    featList.querySelectorAll(".feat").forEach(function (b) { b.setAttribute("aria-pressed", String(b.getAttribute("data-id") === id)); });
    var fb = $("fallback-car");
    fb.innerHTML = carSVG(c, "hero");
    if (!reduce && !document.body.classList.contains("webgl-ready")) {
      fb.animate([{ transform: "translate(calc(-50% + 180px), -50%)", opacity: 0 }, { transform: "translate(-50%, -50%)", opacity: 1 }], { duration: 800, easing: "cubic-bezier(.2,.8,.2,1)" });
    }
    window.__studioCar = c;
    window.dispatchEvent(new CustomEvent("studio:car", { detail: c }));
  }
  function stepStudio(dir) {
    var i = FEATURED.indexOf(state.studio);
    var n = i < 0 ? 0 : (i + dir + FEATURED.length) % FEATURED.length;
    setStudio(FEATURED[n]);
  }
  function sendToStudio(id) {
    var far = window.scrollY > 200;
    window.scrollTo({ top: 0, behavior: reduce ? "auto" : "smooth" });
    setTimeout(function () { setStudio(id); }, far && !reduce ? 550 : 0);
  }
  function goToReservation(id) {
    var target = "/reservation";
    if (id) target += "?carId=" + encodeURIComponent(id);
    window.top.location.href = target;
  }
  featList.addEventListener("click", function (e) {
    var b = e.target.closest(".feat");
    if (b) setStudio(b.getAttribute("data-id"));
  });
  $("feat-prev").addEventListener("click", function () { stepStudio(-1); });
  $("feat-next").addEventListener("click", function () { stepStudio(1); });
  $("hero-open").addEventListener("click", function (e) { openDetail(state.studio, e.currentTarget); });

  /* ---------- Parking : construction ---------- */
  var lot = $("lot");
  var bays = new Map();
  function buildParkingCards() {
    lot.innerHTML = CARS.map(function (c) {
      var name = esc(c.brand + " " + c.model);
      return '<article class="bay" data-id="' + esc(c.id) + '">' +
        '<div class="bay-top">' + (c.badge ? '<span class="bay-badge">' + esc(c.badge) + "</span>" : "<span></span>") +
        '<button class="icon-btn fav" type="button" data-act="fav" aria-pressed="false" aria-label="Ajouter ' + name + ' aux favoris">' + ICON.heart + "</button></div>" +
        '<div class="bay-car">' + carSVG(c, "bay-" + c.id, false) + "</div>" +
        '<h3 class="bay-name"><button class="bay-open" type="button" data-act="open">' + name + "</button></h3>" +
        '<p class="bay-meta"><span>' + c.year + "</span><span>" + fmtKm(c.km) + "</span><span>" + esc(c.fuel) + "</span><span>" + esc(c.city) + "</span></p>" +
        '<p class="bay-price">' + fmt(c.price) + " Ar</p>" +
        '<p class="bay-month">ou environ ' + fmt(Math.round(monthly(c.price, 20, 48, 12) / 1000) * 1000) + " Ar par mois avec 20 % d'apport</p>" +
        '<div class="bay-actions">' +
        '<button class="btn btn-line btn-sm" type="button" data-act="studio">' + ICON.turn + "Mettre au studio</button>" +
        '<label class="cmp"><input type="checkbox" data-act="cmp"> Comparer</label>' +
        "</div></article>";
    }).join("");
    bays = new Map();
    lot.querySelectorAll(".bay").forEach(function (el) { bays.set(el.getAttribute("data-id"), el); });
  }
  buildParkingCards();

  var seg = $("seg");
  var more = $("more");
  function buildParkingFilters() {
    seg.innerHTML = BODIES.map(function (b) {
      return '<button type="button" data-v="' + esc(b[0]) + '" aria-pressed="' + (b[0] === "all") + '">' + esc(b[1]) + ' <span class="n"></span></button>';
    }).join("");
    more.innerHTML = GROUPS.map(function (g) {
      return '<div class="group"><h3 id="g-' + g.key + '">' + esc(g.title) + '</h3><div class="chips" role="group" aria-labelledby="g-' + g.key + '">' +
        g.opts.map(function (o) {
          return '<button type="button" class="chip" data-g="' + g.key + '" data-v="' + esc(o[0]) + '" aria-pressed="false">' + esc(o[1]) + ' <span class="n"></span></button>';
        }).join("") + "</div></div>";
    }).join("");
  }
  buildParkingFilters();

  var hist = $("hist"), BINS = 12;
  hist.innerHTML = new Array(BINS + 1).join("<i></i>");
  var pmin = $("pmin"), pmax = $("pmax");
  [pmin, pmax].forEach(function (el) { el.min = PMIN; el.max = PMAX; el.step = 1e6; });
  pmin.value = PMIN; pmax.value = PMAX;

  /* ---------- Parking : affichage ---------- */
  function updateBudgetUI() {
    $("budget-val").textContent = fmtM(state.min) + " – " + fmtM(state.max) + " Ar";
    var span = Math.max(1, PMAX - PMIN);
    var a = (state.min - PMIN) / span, b = (state.max - PMIN) / span;
    var fill = $("range-fill");
    fill.style.left = "calc(12px + (100% - 24px) * " + a + ")";
    fill.style.right = "calc(12px + (100% - 24px) * " + (1 - b) + ")";
    pmin.style.zIndex = a > 0.5 ? 3 : 1;
    var binW = span / BINS, counts = new Array(BINS).fill(0);
    CARS.forEach(function (c) {
      if (!matches(c, "budget")) return;
      var k = Math.min(BINS - 1, Math.floor((c.price - PMIN) / binW));
      counts[k]++;
    });
    var top = Math.max.apply(null, counts.concat([1]));
    hist.querySelectorAll("i").forEach(function (bar, k) {
      var lo = PMIN + k * binW, hi = lo + binW;
      bar.style.height = (4 + 36 * counts[k] / top) + "px";
      bar.classList.toggle("in", hi > state.min && lo <= state.max);
    });
  }

  var shownCount = CARS.length;
  function render(instant) {
    var list = API_RESULTS.filter(function (c) { return matches(c); });
    if (!backendSortedResults) list.sort(SORTS[state.sort] || SORTS.recent);
    var animate = !reduce && !instant;
    var first = new Map();
    if (animate) bays.forEach(function (el, id) { if (!el.hidden) first.set(id, el.getBoundingClientRect()); });

    var visible = new Set(list.map(function (c) { return c.id; }));
    list.forEach(function (c) { lot.appendChild(bays.get(c.id)); });
    CARS.forEach(function (c) {
      var el = bays.get(c.id);
      el.hidden = !visible.has(c.id);
      if (el.hidden) lot.appendChild(el);
    });

    if (animate) {
      list.forEach(function (c) {
        var el = bays.get(c.id), r = el.getBoundingClientRect(), f = first.get(c.id);
        if (f) {
          var dx = f.left - r.left, dy = f.top - r.top;
          if (Math.abs(dx) + Math.abs(dy) > 1) {
            el.animate([{ transform: "translate(" + dx + "px," + dy + "px)" }, { transform: "none" }], { duration: 600, easing: "cubic-bezier(.2,.8,.2,1)" });
          }
        } else {
          el.animate([{ opacity: 0, transform: "translateY(18px)" }, { opacity: 1, transform: "none" }], { duration: 450, easing: "ease-out" });
        }
      });
    }

    var n = list.length;
    var countEl = $("count");
    countEl.hidden = n === 0;
    if (n > 0) {
      var from = shownCount;
      countEl.setAttribute("data-v", String(from));
      tween(countEl, n, 450, function (v) { return String(Math.round(v)); });
    }
    shownCount = n;
    $("count-label").textContent = n === 0 ? "Aucune voiture ne correspond" : (n === 1 ? "voiture correspond" : "voitures correspondent");
    $("empty").hidden = n > 0;

    seg.querySelectorAll("button").forEach(function (b) {
      var v = b.getAttribute("data-v");
      var cnt = CARS.filter(function (c) { return matches(c, "body") && (v === "all" || c.body === v); }).length;
      var on = state.body === v;
      b.querySelector(".n").textContent = cnt;
      b.setAttribute("aria-pressed", String(on));
      b.disabled = cnt === 0 && !on;
    });
    more.querySelectorAll(".chip").forEach(function (b) {
      var g = b.getAttribute("data-g"), raw = b.getAttribute("data-v");
      var v = g === "year" ? Number(raw) : raw;
      var group = GROUPS.filter(function (x) { return x.key === g; })[0];
      var cnt = CARS.filter(function (c) { return matches(c, g) && group.test(c, v); }).length;
      var on = state[g] === v;
      b.querySelector(".n").textContent = cnt;
      b.setAttribute("aria-pressed", String(on));
      b.disabled = cnt === 0 && !on;
    });
    updateBudgetUI();
    renderPills();
  }

  function filterCars() {
    var requestId = ++searchSequence;
    var params = new URLSearchParams();
    if (state.q.trim()) params.set("keyword", state.q.trim());
    if (state.body !== "all") params.set("categoryId", state.body);
    if (state.fuel) params.set("fuelTypeId", state.fuel);
    if (state.year) params.set("minYear", String(state.year));
    if (state.min > PMIN) params.set("minPrice", String(state.min));
    if (state.max < PMAX) params.set("maxPrice", String(state.max));

    var query = params.toString();
    var searchUrl = "/api/cars/search" + (query ? "?" + query : "");
    var sortUrl = null;
    if (state.sort === "recent" || state.sort === "bestselling" || state.sort === "lowmileage") {
      sortUrl = "/api/cars/sort?sort=" + encodeURIComponent(state.sort);
    }

    function fetchCarList(url) {
      return fetch(url).then(function (response) {
        if (!response.ok) throw new Error("GET " + url + " — HTTP " + response.status);
        return response.json();
      }).then(function (cars) {
        if (!Array.isArray(cars)) throw new Error("La réponse de l’API n’est pas une liste de voitures.");
        return cars;
      });
    }

    $("cars-loading").hidden = false;
    var requests = [fetchCarList(searchUrl)];
    if (sortUrl) requests.push(fetchCarList(sortUrl));
    Promise.all(requests)
      .then(function (responses) {
        if (requestId !== searchSequence) return;
        var cars = responses[0];
        if (sortUrl) {
          var positions = new Map();
          responses[1].forEach(function (car, index) { positions.set(String(car.id), index); });
          cars.sort(function (a, b) {
            var positionA = positions.has(String(a.id)) ? positions.get(String(a.id)) : Number.MAX_SAFE_INTEGER;
            var positionB = positions.has(String(b.id)) ? positions.get(String(b.id)) : Number.MAX_SAFE_INTEGER;
            return positionA - positionB;
          });
        }
        API_RESULTS = cars.map(normalizeApiCar);
        backendSortedResults = Boolean(sortUrl);
        $("cars-error").hidden = true;
        $("cars-loading").hidden = true;
        hasRenderedCatalog = true;
        lot.hidden = false;
        render();
      })
      .catch(function (error) {
        if (requestId !== searchSequence) return;
        $("cars-loading").hidden = true;
        $("cars-error").textContent = "Impossible de charger les voitures : " + error.message;
        $("cars-error").hidden = false;
        if (!hasRenderedCatalog) lot.hidden = true;
      });
  }

  function renderPills() {
    var p = [];
    if (state.q.trim()) p.push(["q", "« " + state.q.trim() + " »"]);
    if (state.body !== "all") p.push(["body", BODY_LABEL[state.body]]);
    if (state.min > PMIN || state.max < PMAX) p.push(["budget", fmtM(state.min) + " – " + fmtM(state.max) + " Ar"]);
    if (state.fuel) {
      var selectedFuel = CARS.filter(function (c) { return c.fuelId === state.fuel; })[0];
      p.push(["fuel", selectedFuel ? selectedFuel.fuel : state.fuel]);
    }
    if (state.year) p.push(["year", state.year + " et plus"]);
    if (state.onlyFav) p.push(["fav", "Mes favoris"]);
    $("pills").innerHTML = p.map(function (x) {
      return '<button type="button" class="pill" data-k="' + x[0] + '" aria-label="Retirer le filtre ' + esc(x[1]) + '">' + esc(x[1]) + ICON.x + "</button>";
    }).join("") + (p.length > 1 ? '<button type="button" class="linkish" data-k="all">Tout effacer</button>' : "");
  }

  function clearFilter(k) {
    if (k === "q" || k === "all") { state.q = ""; $("q").value = ""; }
    if (k === "body" || k === "all") state.body = "all";
    if (k === "budget" || k === "all") { state.min = PMIN; state.max = PMAX; pmin.value = PMIN; pmax.value = PMAX; }
    if (k === "fuel" || k === "all") state.fuel = null;
    if (k === "year" || k === "all") state.year = 0;
    if (k === "fav" || k === "all") { state.onlyFav = false; $("fav-toggle").setAttribute("aria-pressed", "false"); }
    filterCars();
  }

  /* ---------- Parking : interactions ---------- */
  var searchTimer;
  $("q").addEventListener("input", function (e) {
    state.q = e.target.value;
    clearTimeout(searchTimer);
    searchTimer = setTimeout(filterCars, 250);
  });
  $("sort").addEventListener("change", function (e) { state.sort = e.target.value; filterCars(); });
  seg.addEventListener("click", function (e) {
    var b = e.target.closest("button");
    if (!b || b.disabled) return;
    state.body = b.getAttribute("data-v");
    filterCars();
  });
  more.addEventListener("click", function (e) {
    var b = e.target.closest(".chip");
    if (!b || b.disabled) return;
    var g = b.getAttribute("data-g"), raw = b.getAttribute("data-v");
    var v = g === "year" ? Number(raw) : raw;
    state[g] = state[g] === v ? (g === "year" ? 0 : null) : v;
    filterCars();
  });
  $("more-btn").addEventListener("click", function (e) {
    var open = more.hidden;
    more.hidden = !open;
    e.currentTarget.setAttribute("aria-expanded", String(open));
    e.currentTarget.textContent = open ? "Moins de filtres" : "Plus de filtres";
    if (open && !reduce) more.animate([{ opacity: 0, transform: "translateY(-8px)" }, { opacity: 1, transform: "none" }], { duration: 300, easing: "ease-out" });
  });
  var budgetTimer;
  function onBudget(e) {
    var a = Number(pmin.value), b = Number(pmax.value), gap = 5e6;
    if (a > b - gap) {
      if (e.target === pmin) { a = Math.max(PMIN, b - gap); pmin.value = a; }
      else { b = Math.min(PMAX, a + gap); pmax.value = b; }
    }
    state.min = a; state.max = b;
    updateBudgetUI();
    clearTimeout(budgetTimer);
    budgetTimer = setTimeout(filterCars, 250);
  }
  pmin.addEventListener("input", onBudget);
  pmax.addEventListener("input", onBudget);
  $("pills").addEventListener("click", function (e) {
    var b = e.target.closest("[data-k]");
    if (b) clearFilter(b.getAttribute("data-k"));
  });
  $("empty-reset").addEventListener("click", function () { clearFilter("all"); });

  lot.addEventListener("click", function (e) {
    var t = e.target.closest("[data-act]");
    if (!t) return;
    var bay = t.closest(".bay"), id = bay.getAttribute("data-id"), act = t.getAttribute("data-act");
    if (act === "fav") toggleFav(id, t);
    else if (act === "studio") sendToStudio(id);
    else if (act === "open") openDetail(id, bay);
  });
  lot.addEventListener("change", function (e) {
    var t = e.target;
    if (t.getAttribute("data-act") !== "cmp") return;
    toggleCmp(t.closest(".bay").getAttribute("data-id"), t.checked, t);
  });

  /* ---------- Favoris ---------- */
  function toggleFav(id, btn) {
    var on = !state.favs.has(id);
    if (on) state.favs.add(id); else state.favs.delete(id);
    btn.setAttribute("aria-pressed", String(on));
    var c = byId[id];
    btn.setAttribute("aria-label", (on ? "Retirer " : "Ajouter ") + c.brand + " " + c.model + (on ? " des favoris" : " aux favoris"));
    if (on && !reduce) btn.animate([{ transform: "scale(1)" }, { transform: "scale(1.35)" }, { transform: "scale(1)" }], { duration: 380, easing: "cubic-bezier(.3,1.6,.5,1)" });
    $("fav-count").textContent = state.favs.size;
    if (state.onlyFav) render();
  }
  $("fav-toggle").addEventListener("click", function (e) {
    if (!state.favs.size && !state.onlyFav) { toast("Touche le cœur d'une voiture pour l'ajouter à tes favoris."); return; }
    state.onlyFav = !state.onlyFav;
    e.currentTarget.setAttribute("aria-pressed", String(state.onlyFav));
    render();
    $("parking").scrollIntoView({ behavior: reduce ? "auto" : "smooth" });
  });

  /* ---------- Comparateur ---------- */
  var tray = $("tray");
  function toggleCmp(id, on, input) {
    if (on && state.cmp.size >= 3) {
      input.checked = false;
      toast("Tu peux comparer 3 voitures au maximum.");
      return;
    }
    if (on) state.cmp.add(id); else state.cmp.delete(id);
    updateTray();
  }
  function updateTray() {
    var n = state.cmp.size;
    tray.classList.toggle("show", n > 0);
    $("tray-dots").innerHTML = Array.from(state.cmp).map(function (id) { return '<span class="dot" style="background:' + byId[id].color + '"></span>'; }).join("");
    $("tray-text").textContent = n === 1 ? "1 voiture choisie, ajoute-en une autre" : n + " voitures à comparer";
    $("tray-open").disabled = n < 2;
    lot.querySelectorAll('[data-act="cmp"]').forEach(function (cb) { cb.checked = state.cmp.has(cb.closest(".bay").getAttribute("data-id")); });
  }
  $("tray-clear").addEventListener("click", function () { state.cmp.clear(); updateTray(); });
  $("tray-open").addEventListener("click", function (e) { openCompare(e.currentTarget); });

  var cmpDlg = $("compare");
  function openCompare(origin) {
    var cars = Array.from(state.cmp).map(function (id) { return byId[id]; });
    if (cars.length < 2) return;
    function best(key, low) {
      var vals = cars.map(function (c) { return c[key]; });
      return low ? Math.min.apply(null, vals) : Math.max.apply(null, vals);
    }
    function numRow(label, key, low, tag, unit) {
      var top = Math.max.apply(null, cars.map(function (c) { return c[key]; }));
      var b = best(key, low);
      var minV = Math.min.apply(null, cars.map(function (c) { return c[key]; }));
      return "<tr><th scope=\"row\">" + label + "</th>" + cars.map(function (c) {
        var w = key === "year" ? 40 + 60 * (c.year - minV + 1) / (top - minV + 1) : 100 * c[key] / top;
        return '<td><span class="cmp-val">' + (key === "year" ? c.year : fmt(c[key]) + unit) + '</span><div class="bar"><i style="width:' + w.toFixed(1) + '%"></i></div>' +
          (c[key] === b && cars.filter(function (x) { return x[key] === b; }).length === 1 ? '<span class="best">' + tag + "</span>" : "") + "</td>";
      }).join("") + "</tr>";
    }
    function txtRow(label, key) {
      return "<tr><th scope=\"row\">" + label + "</th>" + cars.map(function (c) { return "<td>" + esc(c[key]) + "</td>"; }).join("") + "</tr>";
    }
    lastFocus = document.activeElement;
    cmpDlg.innerHTML =
      '<div class="close-row"><button class="close" type="button" data-close aria-label="Fermer">' + ICON.xl + "</button></div>" +
      '<div class="cmp-wrap"><h2 class="cmp-title" id="cmp-title">Comparaison</h2><div class="cmp-scroll"><table class="cmp-table">' +
      '<thead><tr><th scope="col"><span class="sr">Critère</span></th>' + cars.map(function (c) {
        return '<th scope="col"><div class="cmp-mini">' + carSVG(c, "cmp-" + c.id, false) + "</div>" + esc(c.brand + " " + c.model) + "</th>";
      }).join("") + "</tr></thead><tbody>" +
      numRow("Prix", "price", true, "Moins chère", " Ar") +
      numRow("Année", "year", false, "Plus récente", "") +
      numRow("Kilométrage", "km", true, "Moins de km", " km") +
      txtRow("Carburant", "fuel") + txtRow("Boîte", "gear") + txtRow("Ville", "city") +
      "<tr><th scope=\"row\"></th>" + cars.map(function (c) { return '<td><button class="btn btn-line btn-sm" type="button" data-open="' + c.id + '">Voir la fiche</button></td>'; }).join("") + "</tr>" +
      "</tbody></table></div></div>";
    cmpDlg.showModal();
    popIn(cmpDlg, origin);
    if (!reduce) cmpDlg.querySelectorAll(".bar i").forEach(function (b, k) {
      b.animate([{ transform: "scaleX(0)" }, { transform: "scaleX(1)" }], { duration: 700, delay: 200 + k * 40, easing: "cubic-bezier(.2,.8,.2,1)", fill: "backwards" });
    });
  }
  cmpDlg.addEventListener("click", function (e) {
    if (e.target === cmpDlg || e.target.closest("[data-close]")) { cmpDlg.close(); return; }
    var o = e.target.closest("[data-open]");
    if (o) { var id = o.getAttribute("data-open"); cmpDlg.close(); openDetail(id, null); }
  });

  /* ---------- Fiche voiture ---------- */
  var dlg = $("detail"), lastFocus = null;
  function popIn(d, origin) {
    if (reduce) return;
    var b = d.getBoundingClientRect();
    if (origin) {
      var a = origin.getBoundingClientRect();
      var s = Math.max(0.15, Math.min(1, a.width / b.width));
      var dx = (a.left + a.width / 2) - (b.left + b.width / 2);
      var dy = (a.top + a.height / 2) - (b.top + b.height / 2);
      d.animate([{ transform: "translate(" + dx + "px," + dy + "px) scale(" + s + ")", opacity: 0.2 }, { transform: "none", opacity: 1 }], { duration: 520, easing: "cubic-bezier(.2,.8,.2,1)" });
    } else {
      d.animate([{ transform: "translateY(30px) scale(.97)", opacity: 0 }, { transform: "none", opacity: 1 }], { duration: 380, easing: "cubic-bezier(.2,.8,.2,1)" });
    }
  }
  [dlg, cmpDlg].forEach(function (d) {
    d.addEventListener("close", function () {
      if (lastFocus && document.contains(lastFocus)) lastFocus.focus();
    });
  });
  function openDetail(id, origin) {
    var c = byId[id];
    if (!c) return;
    if (dlg.open) dlg.close();
    lastFocus = document.activeElement;
    dlg.style.setProperty("--c", c.color);
    dlg.innerHTML =
      '<div class="close-row"><button class="close" type="button" data-close aria-label="Fermer">' + ICON.xl + "</button></div>" +
      '<div class="sheet">' +
        '<div class="sheet-left">' +
          (c.badge ? '<p class="d-badge">' + esc(c.badge) + "</p>" : "") +
          '<h2 class="d-title" id="d-title">' + esc(c.brand + " " + c.model) + "</h2>" +
          '<div class="d-car">' + carSVG(c, "d-" + c.id) + "</div>" +
          '<dl class="d-specs">' +
            "<div><dt>Année</dt><dd>" + c.year + "</dd></div>" +
            "<div><dt>Kilométrage</dt><dd>" + fmtKm(c.km) + "</dd></div>" +
            "<div><dt>Carburant</dt><dd>" + esc(c.fuel) + "</dd></div>" +
            "<div><dt>Boîte</dt><dd>" + esc(c.gear) + "</dd></div>" +
            "<div><dt>Ville</dt><dd>" + esc(c.city) + "</dd></div>" +
            "<div><dt>Type</dt><dd>" + esc(BODY_LABEL[c.body]) + "</dd></div>" +
          "</dl>" +
          '<div><h3 class="d-h3">Historique</h3><ul class="d-hist">' + c.history.map(function (h) { return "<li>" + ICON.check + "<span>" + esc(h) + "</span></li>"; }).join("") + "</ul></div>" +
          '<div><button class="btn btn-line" type="button" data-studio>' + ICON.turn + "Faire le tour en 3D</button></div>" +
        "</div>" +
        '<div class="sheet-right">' +
          '<div><p class="d-price">' + fmt(c.price) + ' Ar</p><p class="d-note">Prix de vente</p></div>' +
          '<section aria-labelledby="fin-h"><h3 class="d-h3" id="fin-h">Payer en plusieurs fois</h3>' +
            '<div class="fin-row"><label class="lbl" for="f-ap">Apport <output id="o-ap" for="f-ap"></output></label><input type="range" id="f-ap" min="0" max="50" step="5" value="20"></div>' +
            '<div class="fin-row"><label class="lbl" for="f-du">Durée <output id="o-du" for="f-du"></output></label><input type="range" id="f-du" min="12" max="72" step="12" value="48"></div>' +
            '<div class="fin-row"><label class="lbl" for="f-tx">Taux annuel (exemple à adapter) <output id="o-tx" for="f-tx"></output></label><input type="range" id="f-tx" min="0" max="20" step="0.5" value="12"></div>' +
            '<p class="fin-result"><strong id="f-m" data-v="0">0</strong><span>Ar par mois</span></p>' +
            '<p class="d-note">Simulation indicative. Le vrai taux dépend de ton dossier.</p>' +
          "</section>" +
          '<section aria-labelledby="book-h"><h3 class="d-h3" id="book-h">Réserver cette voiture</h3>' +
            '<p class="d-note">Connectez-vous à votre compte client pour envoyer une demande de réservation.</p>' +
            '<button class="btn btn-primary" type="button" data-reserve>Continuer vers la réservation</button>' +
          "</section>" +
        "</div>" +
      "</div>";

    function fin() {
      var ap = Number($("f-ap").value), du = Number($("f-du").value), tx = Number($("f-tx").value);
      $("o-ap").textContent = ap + " % (" + fmt(c.price * ap / 100) + " Ar)";
      $("o-du").textContent = du + " mois";
      $("o-tx").textContent = String(tx).replace(".", ",") + " %";
      tween($("f-m"), monthly(c.price, ap, du, tx), 420, function (v) { return fmt(Math.round(v / 1000) * 1000); });
    }
    ["f-ap", "f-du", "f-tx"].forEach(function (k) { $(k).addEventListener("input", fin); });
    fin();

    dlg.onclick = function (e) {
      if (e.target === dlg || e.target.closest("[data-close]")) { dlg.close(); return; }
      if (e.target.closest("[data-studio]")) { dlg.close(); sendToStudio(id); return; }
      if (e.target.closest("[data-reserve]")) goToReservation(id);
    };

    dlg.showModal();
    dlg.scrollTop = 0;
    popIn(dlg, origin);
  }

  /* ---------- Message et confettis ---------- */
  var toastEl = $("toast"), toastTimer;
  function toast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toastEl.classList.remove("show"); }, 4500);
  }

  function decodeMediaUrl(value) {
    if (typeof value !== "string" || !value.trim()) return null;
    var decoded = value.trim();

    try {
      if (!/^https?:\/\//i.test(decoded)) {
        decoded = decoded.replace(/^data:[^,]*;base64,/i, "")
          .replace(/-/g, "+")
          .replace(/_/g, "/")
          .replace(/\s/g, "");
        while (decoded.length % 4) decoded += "=";

        var binary = window.atob(decoded);
        var bytes = new Uint8Array(binary.length);
        for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        decoded = new TextDecoder("utf-8").decode(bytes).trim();
      }

      var url = new URL(decoded);
      var allowedHosts = ["facebook.com", "www.facebook.com", "m.facebook.com", "fb.watch"];
      if (url.protocol !== "https:" || allowedHosts.indexOf(url.hostname.toLowerCase()) < 0) return null;
      return url.href;
    } catch (error) {
      return null;
    }
  }

  function mediaDateLabel(value) {
    if (!value) return "Date non renseignée";
    var date = new Date(value + "T00:00:00");
    return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleDateString("fr-FR");
  }

  function loadMedia() {
    fetch("/api/medias")
      .then(function (response) {
        if (!response.ok) throw new Error("GET /api/medias — HTTP " + response.status);
        return response.json();
      })
      .then(function (media) {
        if (!Array.isArray(media)) throw new Error("La réponse de l’API Media n’est pas une liste.");

        var invalidLinks = 0;
        var videos = media.map(function (item) {
          var url = decodeMediaUrl(item.url);
          if (!url) invalidLinks++;
          return { id: String(item.id || ""), url: url, date: item.date || "" };
        }).filter(function (item) { return item.url; });

        $("video-grid").innerHTML = videos.map(function (video) {
          var embed = "https://www.facebook.com/plugins/video.php?" +
            new URLSearchParams({ href: video.url, show_text: "false" }).toString();
          var dateLabel = mediaDateLabel(video.date);
          return '<a class="video-card" href="' + esc(video.url) + '" target="_top" aria-label="Regarder cette vidéo sur Facebook">' +
            '<div class="video-card__preview">' +
            '<iframe src="' + esc(embed) + '" title="Aperçu vidéo Facebook" loading="lazy" tabindex="-1" aria-hidden="true" referrerpolicy="strict-origin-when-cross-origin"></iframe>' +
            '<span class="video-card__play" aria-hidden="true"><svg viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg></span>' +
            '</div><div class="video-card__details"><strong>Vidéo Facebook</strong>' +
            '<time datetime="' + esc(video.date) + '">' + esc(dateLabel) + "</time></div></a>";
        }).join("");

        $("media-loading").hidden = true;
        $("media-empty").hidden = videos.length > 0;
        $("media-error").hidden = invalidLinks === 0;
        if (invalidLinks > 0) {
          $("media-error").textContent = invalidLinks + " lien(s) vidéo ignoré(s) : URL Base64 invalide ou non Facebook.";
        }
      })
      .catch(function (error) {
        $("media-loading").hidden = true;
        $("media-error").textContent = "Impossible de charger les vidéos : " + error.message;
        $("media-error").hidden = false;
        $("media-empty").hidden = true;
      });
  }

  function confetti(x, y, colors) {
    if (reduce) return;
    var cv = document.createElement("canvas"), dpr = Math.min(window.devicePixelRatio || 1, 2);
    cv.style.cssText = "position:fixed;inset:0;width:100%;height:100%;pointer-events:none;z-index:300";
    cv.width = innerWidth * dpr; cv.height = innerHeight * dpr;
    document.body.appendChild(cv);
    var g = cv.getContext("2d");
    g.scale(dpr, dpr);
    var parts = [];
    for (var i = 0; i < 150; i++) {
      var ang = -Math.PI / 2 + (Math.random() - 0.5) * 1.9, sp = 7 + Math.random() * 10;
      parts.push({ x: x, y: y, vx: Math.cos(ang) * sp, vy: Math.sin(ang) * sp, w: 6 + Math.random() * 7, h: 4 + Math.random() * 5, r: Math.random() * 6, vr: (Math.random() - 0.5) * 0.4, c: colors[i % colors.length] });
    }
    var t0 = performance.now();
    (function frame(now) {
      var t = now - t0;
      g.clearRect(0, 0, innerWidth, innerHeight);
      parts.forEach(function (p) {
        p.vy += 0.32; p.vx *= 0.985; p.x += p.vx; p.y += p.vy; p.r += p.vr;
        g.save(); g.translate(p.x, p.y); g.rotate(p.r);
        g.globalAlpha = Math.max(0, 1 - t / 1800);
        g.fillStyle = p.c; g.fillRect(-p.w / 2, -p.h / 2, p.w, p.h);
        g.restore();
      });
      if (t < 1800) requestAnimationFrame(frame); else cv.remove();
    })(t0);
  }

  function loadCatalog() {
    fetch("/api/cars")
      .then(function (response) {
        if (!response.ok) throw new Error("GET /api/cars — HTTP " + response.status);
        return response.json();
      })
      .then(function (cars) {
        if (!Array.isArray(cars)) throw new Error("La réponse de l’API n’est pas une liste de voitures.");

        CARS = cars.map(normalizeApiCar);
        byId = {};
        CARS.forEach(function (car) { byId[car.id] = car; });

        BODIES = [["all", "Tout"]];
        BODY_LABEL = {};
        CARS.forEach(function (car) {
          if (!car.body || car.body === "other" || BODY_LABEL[car.body]) return;
          BODY_LABEL[car.body] = car.categoryLabel;
          BODIES.push([car.body, car.categoryLabel]);
        });

        var fuelOptions = [];
        CARS.forEach(function (car) {
          if (!car.fuelId || fuelOptions.some(function (option) { return option[0] === car.fuelId; })) return;
          fuelOptions.push([car.fuelId, car.fuel]);
        });
        GROUPS = [
          { key: "fuel", title: "Carburant", opts: fuelOptions, test: function (car, value) { return car.fuelId === value; } },
          { key: "year", title: "Année", opts: [[2018, "2018 et plus"], [2020, "2020 et plus"], [2022, "2022 et plus"]], test: function (car, value) { return car.year >= value; } }
        ];

        var prices = CARS.map(function (car) { return car.price; }).filter(function (price) { return Number.isFinite(price) && price > 0; });
        PMIN = prices.length ? Math.floor(Math.min.apply(null, prices) / 5e6) * 5e6 : 0;
        PMAX = prices.length ? Math.ceil(Math.max.apply(null, prices) / 5e6) * 5e6 : 1e6;
        if (PMAX <= PMIN) PMAX = PMIN + 1e6;
        state.min = PMIN;
        state.max = PMAX;
        state.body = "all";
        state.fuel = null;
        state.year = 0;
        state.q = "";
        state.sort = "recent";
        $("q").value = "";
        $("sort").value = "recent";
        pmin.min = PMIN;
        pmin.max = PMAX;
        pmax.min = PMIN;
        pmax.max = PMAX;
        pmin.value = PMIN;
        pmax.value = PMAX;

        state.favs.clear();
        state.cmp.clear();
        $("fav-count").textContent = "0";
        FEATURED = CARS.slice(0, 5).map(function (car) { return car.id; });
        state.studio = FEATURED[0] || "";
        featList.innerHTML = FEATURED.map(function (id) {
          var car = byId[id];
          return '<button class="feat" type="button" data-id="' + esc(id) + '" aria-pressed="false"><span class="dot" style="background:' + car.color + '"></span>' + esc(car.model) + "</button>";
        }).join("");
        buildParkingCards();
        buildParkingFilters();
        if (FEATURED.length) setStudio(FEATURED[0], true);

        API_RESULTS = CARS.slice();
        backendSortedResults = false;
        $("catalog-controls").hidden = false;
        $("cars-error").hidden = true;
        lot.hidden = false;
        lot.hidden = false;
        hasRenderedCatalog = true;
        $("cars-loading").hidden = true;
        render(true);
        updateTray();
      })
      .catch(function (error) {
        $("cars-loading").hidden = true;
        $("cars-error").textContent = "Impossible de charger les voitures : " + error.message;
        $("cars-error").hidden = false;
        $("empty").hidden = true;
        lot.hidden = true;
      });
  }

  /* ---------- Départ ---------- */
  $("year").textContent = new Date().getFullYear();
  updateTray();
  loadCatalog();
  loadMedia();
})();
