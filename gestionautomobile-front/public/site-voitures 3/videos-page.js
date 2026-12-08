/* Page « Toutes nos vidéos » : affiche toutes les vidéos, sans limite. */
(function () {
  "use strict";

  RKVideos.load();

  /* « Retour » revient à la page précédente si on vient du site ;
     sinon (lien ouvert directement), le lien mène à la section vidéos de l'accueil. */
  document.getElementById("videos-back").addEventListener("click", function (event) {
    var fromSite = document.referrer && new URL(document.referrer).origin === window.location.origin;
    if (fromSite && window.history.length > 1) {
      event.preventDefault();
      window.history.back();
    }
  });
})();
