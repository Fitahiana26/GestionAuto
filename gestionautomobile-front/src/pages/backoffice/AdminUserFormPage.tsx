import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import PermissionGrid from "../../components/PermissionGrid";
import { useAuth } from "../../hooks/useAuth";
import {
  createAdminUser,
  getAdminUser,
  getPermissionCatalog,
  resetAdminUserPassword,
  updateAdminUser,
} from "../../services/adminUserService";
import type { AdminUser, PermissionCatalog, StaffRole } from "../../types/Permission";
import { getApiErrorMessage } from "../../utils/errors";
import "./SettingsPage.css";
import "./AdminUserPages.css";

const STAFF_ROLES: StaffRole[] = ["ADMIN", "COMMERCIAL", "COMPTABLE"];
const EMPTY = { firstName: "", name: "", email: "", contact: "", cin: "", address: "" };

const FIELDS: { name: keyof typeof EMPTY; label: string; type?: string; max: number; required?: boolean }[] = [
  { name: "name", label: "Nom", max: 50, required: true },
  { name: "firstName", label: "Prénom", max: 50 },
  { name: "email", label: "Email", type: "email", max: 50, required: true },
  { name: "contact", label: "Téléphone", type: "tel", max: 50 },
  { name: "cin", label: "CIN", max: 50 },
  { name: "address", label: "Adresse", max: 255 },
];

export default function AdminUserFormPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { user: currentUser, refresh } = useAuth();
  const [catalog, setCatalog] = useState<PermissionCatalog | null>(null);
  const [account, setAccount] = useState<AdminUser | null>(null);
  const [form, setForm] = useState(EMPTY);
  const [role, setRole] = useState("COMMERCIAL");
  const [permissions, setPermissions] = useState<Set<string>>(new Set());
  const [password, setPassword] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([getPermissionCatalog(), id ? getAdminUser(id) : Promise.resolve(null)])
      .then(([loadedCatalog, loadedUser]) => {
        if (!active) return;
        setCatalog(loadedCatalog);
        if (loadedUser) {
          setAccount(loadedUser);
          setForm({
            firstName: loadedUser.firstName ?? "",
            name: loadedUser.name ?? "",
            email: loadedUser.email ?? "",
            contact: loadedUser.contact ?? "",
            cin: loadedUser.cin ?? "",
            address: loadedUser.address ?? "",
          });
          setRole(loadedUser.role);
          setPermissions(new Set(loadedUser.permissions));
        }
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger ce compte."));
      });
    return () => {
      active = false;
    };
  }, [id]);

  // Le Super Administrateur a tous les droits et un client aucun : pas de grille pour eux.
  const isStaff = STAFF_ROLES.includes(role as StaffRole);
  const locked = role === "COMMERCIAL" ? catalog?.commercialRequired ?? [] : [];

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSuccess("");
    const payload = {
      ...form,
      email: form.email.trim() || undefined,
      ...(isStaff ? { role, permissions: [...permissions] } : {}),
    };
    try {
      if (!id) {
        await createAdminUser({ ...payload, password });
        navigate("/admin/utilisateurs");
        return;
      }
      const updated = await updateAdminUser(id, payload);
      setAccount(updated);
      setPermissions(new Set(updated.permissions));
      setSuccess("Le compte a été enregistré.");
      if (updated.id === currentUser?.id) await refresh();
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible d’enregistrer ce compte."));
    } finally {
      setSaving(false);
    }
  }

  async function handlePasswordReset(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!id) return;
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      await resetAdminUserPassword(id, password);
      setPassword("");
      setSuccess("Le mot de passe a été réinitialisé. Transmettez-le à l’utilisateur.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible de réinitialiser le mot de passe."));
    } finally {
      setSaving(false);
    }
  }

  const passwordField = (
    <div className="settings-field">
      <label htmlFor="user-password">{id ? "Nouveau mot de passe" : "Mot de passe"}</label>
      <input id="user-password" type="password" autoComplete="new-password" required minLength={8} maxLength={72}
        placeholder="8 caractères minimum" value={password} onChange={(event) => setPassword(event.target.value)} />
    </div>
  );

  return (
    <main className="settings-page">
      <header className="settings-header">
        <div>
          <h1>{id ? "Modifier un utilisateur" : "Créer un utilisateur"}</h1>
          <p>{account ? `${account.email ?? "Sans email"} · ${account.role}` : "Informations du compte et permissions."}</p>
        </div>
        <Link to="/admin/utilisateurs">Retour aux utilisateurs</Link>
      </header>

      {error && <p className="settings-alert settings-alert--error" role="alert">{error}</p>}
      {success && <p className="settings-alert settings-alert--success" role="status">{success}</p>}
      {!catalog && !error && <p role="status">Chargement…</p>}

      {catalog && (!id || account) && (
        <form className="settings-form-card" onSubmit={handleSubmit}>
          <div className="user-form-grid">
            {FIELDS.map((field) => (
              <div className="settings-field" key={field.name}>
                <label htmlFor={`user-${field.name}`}>{field.label}</label>
                <input id={`user-${field.name}`} type={field.type ?? "text"} maxLength={field.max}
                  // Un client enregistré à l'agence peut ne pas avoir d'email.
                  required={field.required && !(field.name === "email" && account && !account.email)}
                  value={form[field.name]}
                  onChange={(event) => setForm((current) => ({ ...current, [field.name]: event.target.value }))} />
              </div>
            ))}
            {!id && passwordField}
            {isStaff && (
              <div className="settings-field">
                <label htmlFor="user-role">Rôle</label>
                <select id="user-role" value={role} onChange={(event) => setRole(event.target.value)}>
                  {STAFF_ROLES.map((name) => <option key={name} value={name}>{name}</option>)}
                </select>
              </div>
            )}
          </div>

          {isStaff && (
            <section aria-labelledby="user-permissions-title">
              <h2 id="user-permissions-title" className="user-section-title">Permissions</h2>
              <p className="user-legend">
                Une action coche aussi celles dont elle a besoin.
                {role === "COMMERCIAL" && " L’accès aux clients est obligatoire pour un commercial."}
              </p>
              <PermissionGrid catalog={catalog} value={permissions} locked={locked} onChange={setPermissions} />
            </section>
          )}
          {role === "SUPER_ADMIN" && <p className="user-legend">Ce compte a accès à tous les modules.</p>}

          <div className="settings-form-actions">
            <button type="submit" disabled={saving}>{saving ? "Enregistrement…" : "Enregistrer"}</button>
          </div>
        </form>
      )}

      {account && (
        <form className="settings-form-card" onSubmit={handlePasswordReset}>
          <h2 className="user-section-title">Réinitialiser le mot de passe</h2>
          <div className="user-form-grid">{passwordField}</div>
          <div className="settings-form-actions">
            <button type="submit" disabled={saving}>Réinitialiser</button>
          </div>
        </form>
      )}
    </main>
  );
}
