import type { PermissionAction, PermissionCatalog } from "../types/Permission";
import { withRequired, withoutPermission } from "../utils/permissions";

const ACTIONS: { code: PermissionAction; label: string }[] = [
  { code: "CONSULTER", label: "Consulter" },
  { code: "CREER", label: "Créer" },
  { code: "MODIFIER", label: "Modifier" },
  { code: "SUPPRIMER", label: "Supprimer" },
];

interface Props {
  catalog: PermissionCatalog;
  value: Set<string>;
  /** Permissions obligatoires pour le rôle : cochées et verrouillées. */
  locked: string[];
  onChange: (value: Set<string>) => void;
}

/** Grille module × action. Cocher une action coche aussi celles dont elle a besoin. */
export default function PermissionGrid({ catalog, value, locked, onChange }: Props) {
  const effective = withRequired([...value, ...locked], catalog.required);
  const lockedSet = withRequired(locked, catalog.required);

  function toggle(permission: string, checked: boolean) {
    onChange(checked
      ? withRequired([...effective, permission], catalog.required)
      : withoutPermission(effective, permission, catalog.required));
  }

  function toggleModule(permissions: string[], checked: boolean) {
    if (checked) {
      onChange(withRequired([...effective, ...permissions], catalog.required));
      return;
    }
    let next = effective;
    for (const permission of permissions) {
      if (!lockedSet.has(permission)) next = withoutPermission(next, permission, catalog.required);
    }
    onChange(next);
  }

  return (
    <div className="settings-table-wrapper">
      <table className="settings-table permission-grid">
        <thead>
          <tr>
            <th scope="col">Module</th>
            {ACTIONS.map((action) => <th scope="col" key={action.code}>{action.label}</th>)}
            <th scope="col">Tout</th>
          </tr>
        </thead>
        <tbody>
          {catalog.modules.map((module) => {
            const permissions = module.actions.map((action) => `${module.code}_${action}`);
            return (
              <tr key={module.code}>
                <th scope="row">{module.libelle}</th>
                {ACTIONS.map((action) => {
                  const permission = `${module.code}_${action.code}`;
                  return (
                    <td key={action.code}>
                      {module.actions.includes(action.code) ? (
                        <input
                          type="checkbox"
                          aria-label={`${module.libelle} : ${action.label}`}
                          checked={effective.has(permission)}
                          disabled={lockedSet.has(permission)}
                          onChange={(event) => toggle(permission, event.target.checked)}
                        />
                      ) : <span aria-hidden="true">—</span>}
                    </td>
                  );
                })}
                <td>
                  <input
                    type="checkbox"
                    aria-label={`${module.libelle} : toutes les actions`}
                    checked={permissions.every((permission) => effective.has(permission))}
                    disabled={permissions.every((permission) => lockedSet.has(permission))}
                    onChange={(event) => toggleModule(permissions, event.target.checked)}
                  />
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
