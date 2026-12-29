import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { getEntreprise, saveEntreprise } from "../../services/entrepriseService";
import type { Entreprise } from "../../types/Entreprise";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminSellerProfilePage.css";

interface EntrepriseFormValues {
  name: string;
  address: string;
  nif: string;
  stat: string;
  logo: string | null;
}

const emptyProfile: EntrepriseFormValues = {
  name: "",
  address: "",
  nif: "",
  stat: "",
  logo: null,
};

export default function AdminSellerProfilePage() {
  const { can } = useAuth();
  const [profile, setProfile] = useState<EntrepriseFormValues>(emptyProfile);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;

    async function loadProfile() {
      try {
        const savedProfile = await getEntreprise();
        if (active && savedProfile) {
          setProfile(fromEntreprise(savedProfile));
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les informations de l’entreprise.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadProfile();
    return () => {
      active = false;
    };
  }, []);

  function fromEntreprise(entreprise: Entreprise): EntrepriseFormValues {
    return {
      name: entreprise.name,
      address: entreprise.address ?? "",
      nif: entreprise.nif ?? "",
      stat: entreprise.stat ?? "",
      logo: entreprise.logo,
    };
  }

  function update(field: keyof EntrepriseFormValues, value: string) {
    setProfile((current) => ({ ...current, [field]: value }));
    setError("");
    setSuccess("");
  }

  function updateLogo(file: File | undefined) {
    if (!file) return;
    setError("");
    setSuccess("");
    if (!["image/png", "image/jpeg", "image/webp", "image/gif"].includes(file.type)) {
      setError("Choisissez une image PNG, JPEG, WebP ou GIF.");
      return;
    }
    if (file.size > 2 * 1024 * 1024) {
      setError("Le logo ne doit pas dépasser 2 Mo.");
      return;
    }

    const reader = new FileReader();
    reader.onload = () => {
      const logo = reader.result;
      if (typeof logo === "string") {
        setProfile((current) => ({ ...current, logo }));
      } else {
        setError("Impossible de lire le fichier du logo.");
      }
    };
    reader.onerror = () => setError("Impossible de lire le fichier du logo.");
    reader.readAsDataURL(file);
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      const savedProfile = await saveEntreprise({
        name: profile.name.trim(),
        address: profile.address.trim() || null,
        nif: profile.nif.trim() || null,
        stat: profile.stat.trim() || null,
        logo: profile.logo,
      });
      setProfile(fromEntreprise(savedProfile));
      setSuccess("Les informations de l’entreprise ont été enregistrées.");
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible d’enregistrer les informations de l’entreprise.")
          : "Une erreur inattendue est survenue pendant l’enregistrement.",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="admin-seller-profile-page">
      <header className="admin-seller-profile-header">
        <div>
          <p className="admin-seller-profile-eyebrow">Administration</p>
          <h1>Informations de l’entreprise</h1>
          <p>Le nom, le NIF, la STAT et l’adresse apparaîtront sur les contrats de vente.</p>
        </div>
        <div className="admin-seller-profile-actions">
          {can("VENTES_CONSULTER") && <Link to="/admin/ventes-paiements">Retour aux ventes</Link>}
          <DashboardLink label="Tableau de bord" />
        </div>
      </header>

      {loading && <p role="status">Chargement des informations…</p>}
      {error && <p className="admin-seller-profile-error" role="alert">{error}</p>}
      {success && <p className="admin-seller-profile-success" role="status">{success}</p>}

      {!loading && (
        <form className="admin-seller-profile-form" onSubmit={handleSubmit}>
          <label htmlFor="seller-company-name">Nom de l’entreprise</label>
          <input
            id="seller-company-name"
            value={profile.name}
            onChange={(event) => update("name", event.target.value)}
            maxLength={150}
            required
          />

          <label htmlFor="seller-nif">NIF</label>
          <input
            id="seller-nif"
            value={profile.nif}
            onChange={(event) => update("nif", event.target.value)}
            maxLength={50}
          />

          <label htmlFor="seller-stat">STAT</label>
          <input
            id="seller-stat"
            value={profile.stat}
            onChange={(event) => update("stat", event.target.value)}
            maxLength={50}
          />

          <label htmlFor="seller-address">Adresse</label>
          <textarea
            id="seller-address"
            value={profile.address}
            onChange={(event) => update("address", event.target.value)}
            maxLength={255}
            rows={3}
          />

          <label htmlFor="seller-logo">Logo (image, 2 Mo maximum)</label>
          <input
            id="seller-logo"
            type="file"
            accept="image/png,image/jpeg,image/webp,image/gif"
            onChange={(event) => updateLogo(event.target.files?.[0])}
          />
          {profile.logo && (
            <div className="admin-seller-logo-preview">
              <img src={profile.logo} alt={`Logo de ${profile.name || "l’entreprise"}`} />
              <button type="button" onClick={() => setProfile((current) => ({ ...current, logo: null }))}>
                Supprimer le logo
              </button>
            </div>
          )}

          {can("PARAMETRES_MODIFIER") && <button type="submit" disabled={saving}>
            {saving ? "Enregistrement…" : "Enregistrer"}
          </button>}
        </form>
      )}
    </main>
  );
}
