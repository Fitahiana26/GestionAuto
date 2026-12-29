import { useEffect, useState } from "react";
import { getActivities, getAdminUsers, getPermissionCatalog } from "../../services/adminUserService";
import type { ActivityPage, AdminUser, PermissionCatalog } from "../../types/Permission";
import { getApiErrorMessage } from "../../utils/errors";
import "./SettingsPage.css";
import "./AdminUserPages.css";

const ACTIONS: Record<string, string> = {
  CONNEXION: "Connexion", CREER: "Création", MODIFIER: "Modification", SUPPRIMER: "Suppression",
};

function resultLabel(status: number): string {
  if (status < 400) return "Réussi";
  return status === 401 || status === 403 ? "Refusé" : "Échec";
}

export default function AdminActivityPage() {
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [catalog, setCatalog] = useState<PermissionCatalog | null>(null);
  const [userId, setUserId] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<ActivityPage | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([getAdminUsers(), getPermissionCatalog()])
      .then(([loadedUsers, loadedCatalog]) => {
        if (!active) return;
        setUsers(loadedUsers);
        setCatalog(loadedCatalog);
      })
      .catch(() => {
        // Le journal reste lisible sans le filtre ni les libellés.
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    getActivities(userId, page)
      .then((loaded) => {
        if (!active) return;
        setData(loaded);
        setError("");
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les activités."));
      });
    return () => {
      active = false;
    };
  }, [userId, page]);

  const moduleLabel = (code: string | null) =>
    catalog?.modules.find((module) => module.code === code)?.libelle ?? code ?? "—";

  return (
    <main className="settings-page">
      <header className="settings-header">
        <div>
          <h1>Activités</h1>
          <p>Connexions, créations, modifications et suppressions, y compris les tentatives refusées.</p>
        </div>
      </header>

      {error && <p className="settings-alert settings-alert--error" role="alert">{error}</p>}

      <section className="settings-list-card">
        <div className="user-filters">
          <select aria-label="Filtrer par utilisateur" value={userId}
            onChange={(event) => { setUserId(event.target.value); setPage(0); }}>
            <option value="">Tous les utilisateurs</option>
            {users.map((user) => (
              <option key={user.id} value={user.id}>{user.email ?? user.name ?? user.id} ({user.role})</option>
            ))}
          </select>
          {data && <span>{data.total} activité(s)</span>}
        </div>

        {!data ? (
          !error && <p className="settings-empty" role="status">Chargement des activités…</p>
        ) : data.items.length === 0 ? (
          <p className="settings-empty">Aucune activité enregistrée.</p>
        ) : (
          <div className="settings-table-wrapper">
            <table className="settings-table">
              <thead>
                <tr>
                  <th scope="col">Date</th>
                  <th scope="col">Utilisateur</th>
                  <th scope="col">Action</th>
                  <th scope="col">Module</th>
                  <th scope="col">Détail</th>
                  <th scope="col">Résultat</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((item) => (
                  <tr key={item.id}>
                    <td>{new Date(item.dateAction).toLocaleString("fr-FR")}</td>
                    <td>{item.userEmail ?? "—"}<br />{item.userRole}</td>
                    <td>{ACTIONS[item.action] ?? item.action}</td>
                    <td>{moduleLabel(item.module)}</td>
                    <td className="activity-detail">{item.detail}</td>
                    <td>
                      <span className={`user-status${item.statut < 400 ? "" : " user-status--off"}`}>
                        {resultLabel(item.statut)}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {data && data.totalPages > 1 && (
          <div className="user-pagination settings-actions">
            <button type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Précédent</button>
            <span>Page {page + 1} sur {data.totalPages}</span>
            <button type="button" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Suivant</button>
          </div>
        )}
      </section>
    </main>
  );
}
