package mg.rkmadagascar.gestionautomobile.service;

import static mg.rkmadagascar.gestionautomobile.service.PermissionAction.CONSULTER;
import static mg.rkmadagascar.gestionautomobile.service.PermissionAction.CREER;
import static mg.rkmadagascar.gestionautomobile.service.PermissionAction.MODIFIER;
import static mg.rkmadagascar.gestionautomobile.service.PermissionAction.SUPPRIMER;

import java.util.List;
import lombok.Getter;

/**
 * Modules de l'application et actions possibles sur chacun.
 * Une permission s'écrit MODULE_ACTION (ex. VENTES_CREER) : c'est l'autorité vérifiée par SecurityConfig.
 */
@Getter
public enum AppModule {
    TABLEAU_DE_BORD("Tableau de bord", CONSULTER),
    STATISTIQUES("Statistiques", CONSULTER),
    VEHICULES("Véhicules et stock", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    RESERVATIONS("Réservations", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    VENTES("Ventes", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    PAIEMENTS("Paiements", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    DEPENSES("Dépenses", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    UTILISATEURS("Clients et utilisateurs", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    // Les messages sont créés par les clients, jamais par le personnel.
    MESSAGES("Messages", CONSULTER, MODIFIER, SUPPRIMER),
    DOCUMENTS("Documents", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    CONTENU_SITE("FAQ et vidéos", CONSULTER, CREER, MODIFIER, SUPPRIMER),
    PARAMETRES("Paramètres et entreprise", CONSULTER, CREER, MODIFIER, SUPPRIMER);

    private final String libelle;
    private final List<PermissionAction> actions;

    AppModule(String libelle, PermissionAction... actions) {
        this.libelle = libelle;
        this.actions = List.of(actions);
    }

    public String permission(PermissionAction action) {
        return name() + "_" + action.name();
    }
}
