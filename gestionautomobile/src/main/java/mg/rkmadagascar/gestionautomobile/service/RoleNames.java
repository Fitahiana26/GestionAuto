package mg.rkmadagascar.gestionautomobile.service;

import java.util.Locale;
import java.util.Set;
import mg.rkmadagascar.gestionautomobile.entity.Role;

/** Rôles connus de l'application. Un autre libellé en base ne donne aucun droit. */
public final class RoleNames {

    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String COMMERCIAL = "COMMERCIAL";
    public static final String COMPTABLE = "COMPTABLE";
    public static final String CLIENT = "CLIENT";

    /** Rôles du personnel créés par le Super Administrateur, dont les droits viennent de user_permission. */
    public static final Set<String> STAFF = Set.of(ADMIN, COMMERCIAL, COMPTABLE);

    private RoleNames() {
    }

    /** Libellé en majuscules ; l'ancien libellé ADMINISTRATEUR vaut ADMIN. */
    public static String of(String libelle) {
        String name = libelle == null ? "" : libelle.trim().toUpperCase(Locale.ROOT);
        return name.equals("ADMINISTRATEUR") ? ADMIN : name;
    }

    public static String of(Role role) {
        return of(role == null ? null : role.getLibelle());
    }

    public static boolean isSystemRole(String libelle) {
        String name = of(libelle);
        return SUPER_ADMIN.equals(name) || CLIENT.equals(name) || STAFF.contains(name);
    }
}
