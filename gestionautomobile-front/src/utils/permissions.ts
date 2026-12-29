import type { AuthUser } from "../types/Auth";
import type { Permission } from "../types/Permission";

const STAFF_ROLES = ["SUPER_ADMIN", "ADMIN", "COMMERCIAL", "COMPTABLE"];

/** Même règle que RoleNames.of côté backend. */
export function roleOf(user: AuthUser | null): string | null {
  const role = user?.role?.libelle?.trim().toUpperCase();
  if (!role) return null;
  return role === "ADMINISTRATEUR" ? "ADMIN" : role;
}

export function isStaffUser(user: AuthUser | null): boolean {
  return STAFF_ROLES.includes(roleOf(user) ?? "");
}

/** Pages d'accueil possibles, par ordre de préférence. */
const LANDING_PAGES: [Permission, string][] = [
  ["TABLEAU_DE_BORD_CONSULTER", "/admin/dashboard"],
  ["STATISTIQUES_CONSULTER", "/admin/dashboard"],
  ["RESERVATIONS_CONSULTER", "/admin/reservations/non-confirmees"],
  ["VENTES_CONSULTER", "/admin/ventes-paiements"],
  ["VEHICULES_CONSULTER", "/admin/voitures"],
  ["DEPENSES_CONSULTER", "/admin/depenses"],
  ["MESSAGES_CONSULTER", "/admin/messages"],
  ["CONTENU_SITE_CONSULTER", "/admin/faq"],
  ["PARAMETRES_CONSULTER", "/admin/parametres"],
];

/** Première page que l'utilisateur a le droit de voir. */
export function landingPath(user: AuthUser | null): string {
  const page = LANDING_PAGES.find(([permission]) => user?.permissions?.includes(permission));
  return page?.[1] ?? "/admin/dashboard";
}

/** Permissions cochées, plus celles dont elles dépendent. */
export function withRequired(
  permissions: Iterable<string>,
  required: Record<string, string[]>,
): Set<string> {
  const result = new Set<string>();
  const pending = [...permissions];
  while (pending.length > 0) {
    const permission = pending.pop()!;
    if (result.has(permission)) continue;
    result.add(permission);
    pending.push(...(required[permission] ?? []));
  }
  return result;
}

/** Retire une permission et toutes celles qui en dépendent. */
export function withoutPermission(
  permissions: Iterable<string>,
  removed: string,
  required: Record<string, string[]>,
): Set<string> {
  return new Set(
    [...permissions].filter((permission) => !withRequired([permission], required).has(removed)),
  );
}
