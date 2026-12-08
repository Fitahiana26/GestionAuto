/* ---------- Vidéos Facebook (partagé par voitures (1).html et videos.html) ----------
   RKVideos.load({ limit: 6 }) : affiche les 6 premières vidéos et le bouton « Voir plus ».
   RKVideos.load()             : affiche toutes les vidéos.
   La page doit contenir #video-grid, #media-loading, #media-error, #media-empty
   et, si une limite est donnée, #video-more. */
(function () {
  "use strict";

  var ALLOWED_HOSTS = ["facebook.com", "www.facebook.com", "m.facebook.com", "fb.watch"];

  function $(id) { return document.getElementById(id); }
  function esc(s) { return String(s).replace(/[&<>"']/g, function (ch) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]; }); }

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
      if (url.protocol !== "https:" || ALLOWED_HOSTS.indexOf(url.hostname.toLowerCase()) < 0) return null;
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

  function videoCard(video) {
    var embed = "https://www.facebook.com/plugins/video.php?" +
      new URLSearchParams({ href: video.url, show_text: "false" }).toString();
    return '<a class="video-card" href="' + esc(video.url) + '" target="_blank" rel="noopener noreferrer" aria-label="Regarder cette vidéo sur Facebook (nouvel onglet)">' +
      '<div class="video-card__preview">' +
      '<iframe src="' + esc(embed) + '" title="Aperçu vidéo Facebook" loading="lazy" tabindex="-1" aria-hidden="true" referrerpolicy="strict-origin-when-cross-origin"></iframe>' +
      '<span class="video-card__play" aria-hidden="true"><svg viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg></span>' +
      '</div><div class="video-card__details"><strong>Vidéo Facebook</strong>' +
      '<time datetime="' + esc(video.date) + '">' + esc(mediaDateLabel(video.date)) + "</time></div></a>";
  }

  function load(options) {
    var limit = options && options.limit > 0 ? options.limit : Infinity;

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

        $("video-grid").innerHTML = videos.slice(0, limit).map(videoCard).join("");

        $("media-loading").hidden = true;
        $("media-empty").hidden = videos.length > 0;
        $("media-error").hidden = invalidLinks === 0;
        if (invalidLinks > 0) {
          $("media-error").textContent = invalidLinks + " lien(s) vidéo ignoré(s) : URL Base64 invalide ou non Facebook.";
        }
        if ($("video-more")) $("video-more").hidden = videos.length <= limit;
      })
      .catch(function (error) {
        $("media-loading").hidden = true;
        $("media-error").textContent = "Impossible de charger les vidéos : " + error.message;
        $("media-error").hidden = false;
        $("media-empty").hidden = true;
      });
  }

  window.RKVideos = { load: load };
})();
