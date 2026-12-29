import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getAdminUsers, getPermissionCatalog, setAdminUserActive } from "../../services/adminUserService";
import type { AdminUser, PermissionCatalog } from "../../types/Permission";
import { getApiErrorMessage } from "../../utils/errors";
import "./SettingsPage.css";
import "./AdminUserPages.css";

const ROLES = ["SUPER_ADMIN", "ADMIN", "COMMERCIAL", "COMPTABLE", "CLIENT"];
const ACTION_LETTERS: [string, string][] = [
  ["CONSULTER", "C"], ["CREER", "A"], ["MODIFIER", "M"], ["SUPPRIMER", "S"],
];

function fullName(user: AdminUser): string {
  return [user.firstName, user.name].filter(Boolean).join(" ") || "Sans nom";
}

function PermissionSummary({ user, catalog }: { user: AdminUser; catalog: PermissionCatalog }) {
  if (user.role === "SUPER_ADMIN") return <span>Accès total</span>;
  if (user.role === "CLIENT") return <span>Site public</span>;
  const modules = catalog.modules
    .map((module) => ({
      ...module,
      letters: ACTION_LETTERS
        .filter(([action]) => user.permissions.includes(`${module.code}_${action}`))
        .map(([, letter]) => letter).join(" "),
    }))
    .filter((module) => module.letters);
  if (modules.length === 0) return <span>Aucun accès</span>;
  return (
    <ul className="user-permissions">
      {modules.map((module) => (
        <li key={module.code}>{module.libelle} <strong>{module.letters}</strong></li>
      ))}
    </ul>
  );
}

export default function AdminUserListPage() {
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [catalog, setCatalog] = useState<PermissionCatalog | null>(null);
  const [search, setSearch] = useState("");
  const [role, setRole] = useState("");
  const [error, setError] = useState("");
  const [savingId, setSavingId] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([getAdminUsers(), getPermissionCatalog()])
      .then(([loadedUsers, loadedCatalog]) => {
        if (!active) return;
        setUsers(loadedUsers);
        setCatalog(loadedCatalog);
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les utilisateurs."));
      });
    return () => {
      active = false;
    };
  }, []);

  async function toggleActive(user: AdminUser) {
    if (user.actif && !window.confirm(`Désactiver le compte de ${fullName(user)} ? Sa session sera coupée.`)) return;
    setError("");
    setSavingId(user.id);
    try {
      const updated = await setAdminUserActive(user.id, !user.actif);
      setUsers((current) => current.map((item) => (item.id === updated.id ? updated : item)));
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible de modifier ce compte."));
    } finally {
      setSavingId(null);
    }
  }

  const query = search.trim().toLowerCase();
  const visible = users.filter((user) =>
    (!role || user.role === role)
    && `${fullName(user)} ${user.email ?? ""} ${user.contact ?? ""}`.toLowerCase().includes(query));

  return (
    <main className="settings-page">
      <header className="settings-header">
        <div>
          <h1>Utilisateurs</h1>
          <p>Comptes, rôles et permissions de chaque utilisateur.</p>
        </div>
        <Link className="user-primary-link" to="/admin/utilisateurs/nouveau">Créer un utilisateur</Link>
      </header>

      {error && <p className="settings-alert settings-alert--error" role="alert">{error}</p>}

      <section className="settings-list-card">
        <div className="user-filters">
          <input className="settings-search" type="search" aria-label="Rechercher un utilisateur"
            placeholder="Nom, email ou téléphone" value={search} onChange={(event) => setSearch(event.target.value)} />
          <select aria-label="Filtrer par rôle" value={role} onChange={(event) => setRole(event.target.value)}>
            <option value="">Tous les rôles</option>
            {ROLES.map((name) => <option key={name} value={name}>{name}</option>)}
          </select>
          <span>{visible.length} compte(s)</span>
        </div>

        {!catalog ? (
          !error && <p className="settings-empty" role="status">Chargement des utilisateurs…</p>
        ) : visible.length === 0 ? (
          <p className="settings-empty">Aucun utilisateur trouvé.</p>
        ) : (
          <>
            <div className="settings-table-wrapper">
              <table className="settings-table">
                <thead>
                  <tr>
                    <th scope="col">Utilisateur</th>
                    <th scope="col">Rôle</th>
                    <th scope="col">Statut</th>
                    <th scope="col">Permissions</th>
                    <th scope="col">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {visible.map((user) => (
                    <tr key={user.id}>
                      <td><strong>{fullName(user)}</strong><br />{user.email ?? "Sans email"}</td>
                      <td>{user.role}</td>
                      <td>
                        <span className={`user-status${user.actif ? "" : " user-status--off"}`}>
                          {user.actif ? "Actif" : "Désactivé"}
                        </span>
                      </td>
                      <td><PermissionSummary user={user} catalog={catalog} /></td>
                      <td>
                        <div className="settings-actions">
                          <Link to={`/admin/utilisateurs/${encodeURIComponent(user.id)}`}>Modifier</Link>
                          {user.role !== "SUPER_ADMIN" && (
                            <button type="button" className={user.actif ? "settings-delete-btn" : undefined}
                              disabled={savingId !== null} onClick={() => void toggleActive(user)}>
                              {user.actif ? "Désactiver" : "Activer"}
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="user-legend">C : consulter · A : créer · M : modifier · S : supprimer</p>
          </>
        )}
      </section>
    </main>
  );
}
