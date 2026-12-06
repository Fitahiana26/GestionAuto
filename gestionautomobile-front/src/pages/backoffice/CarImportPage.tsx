import { useState, type ChangeEvent, type FormEvent } from "react";
import { Link } from "react-router-dom";
import axios from "axios";
<<<<<<< HEAD
import { api, hasSession } from "../../services/apiClient";
=======
import { api } from "../../services/apiClient";
import { getApiErrorMessage } from "../../utils/errors";
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa

type ImportResult = {
  imported: number;
  errors: { row: number; message: string }[];
};

const MAX_FILE_BYTES = 10 * 1024 * 1024; // même limite que le backend (10 Mo)
const ALLOWED_EXTENSIONS = [".csv", ".xlsx"];

const CSV_TEMPLATE =
  "nom;modele;description;date_ajout;prix_achat;annee;kilometrage;couleur;numero_chassis;immatriculation;consommation;prix_vente;marque;categorie;carburant;statut\r\n";

export default function CarImportPage() {
  const [file, setFile] = useState<File | null>(null);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [error, setError] = useState("");
  const [isUploading, setIsUploading] = useState(false);

  const handleFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const selected = event.target.files?.[0] ?? null;
    setResult(null);
    setError("");
    if (selected) {
      const lowerName = selected.name.toLowerCase();
      if (!ALLOWED_EXTENSIONS.some((extension) => lowerName.endsWith(extension))) {
        setFile(null);
        setError("Format non accepté : choisissez un fichier .csv ou .xlsx.");
        return;
      }
      if (selected.size > MAX_FILE_BYTES) {
        setFile(null);
        setError("Le fichier ne doit pas dépasser 10 Mo.");
        return;
      }
    }
    setFile(selected);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!file) {
      setError("Choisissez un fichier CSV ou Excel (.xlsx).");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    setIsUploading(true);
    setError("");
    setResult(null);
    try {
      const response = await api.post<ImportResult>("/cars/import", formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setResult(response.data);
    } catch (requestError: unknown) {
      if (axios.isAxiosError(requestError)) {
        setError(
          getApiErrorMessage(
            requestError,
            "L’import a échoué. Vérifiez le fichier et votre accès administrateur.",
          ),
        );
      } else {
        setError("L’import a échoué. Réessayez.");
      }
    } finally {
      setIsUploading(false);
    }
  };

  const downloadTemplate = () => {
    const blob = new Blob(["\uFEFF", CSV_TEMPLATE], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "modele-import-voitures.csv";
    link.click();
    URL.revokeObjectURL(url);
  };

<<<<<<< HEAD
  if (!hasSession()) {
    return (
      <main>
        <h1>Import de voitures</h1>
        <p>Connectez-vous avec un compte administrateur pour importer un fichier.</p>
        <Link to="/login?redirect=%2Fadmin%2Fimport-voitures">Se connecter</Link>
      </main>
    );
  }

=======
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
  return (
    <main style={{ maxWidth: 760, margin: "2rem auto", padding: "0 1rem" }}>
      <p><Link to="/admin/dashboard">Retour au tableau de bord</Link></p>
      <h1>Importer plusieurs voitures</h1>
      <p>
        Importez un fichier CSV ou Excel (.xlsx), avec une voiture physique par ligne.
        Pour Excel, seule la première feuille est lue. Chaque voiture importée crée
        automatiquement une entrée de stock de quantité 1. Taille maximale : 10 Mo.
      </p>
      <button type="button" onClick={downloadTemplate}>
        Télécharger le modèle CSV
      </button>
      <p>
        Colonnes obligatoires : <code>nom</code>, <code>modele</code>, <code>marque</code>,{" "}
        <code>categorie</code>, <code>carburant</code> et <code>statut</code>. Pour ces références,
        indiquez le libellé déjà enregistré ou son identifiant. Les autres colonnes sont facultatives.
        Les dates acceptent AAAA-MM-JJ ou JJ/MM/AAAA. Les doublons de châssis ou d’immatriculation
        sont ignorés et signalés.
      </p>
      <form onSubmit={handleSubmit}>
        <label htmlFor="car-import-file">Fichier (.csv ou .xlsx)</label>
        <input
          id="car-import-file"
          type="file"
          accept=".csv,.xlsx"
          onChange={handleFileChange}
          required
        />
        <button type="submit" disabled={isUploading || !file}>
          {isUploading ? "Import en cours…" : "Importer les voitures"}
        </button>
      </form>

      {error && <p role="alert">{error}</p>}
      {result && (
        <section aria-live="polite">
          <h2>Résultat de l’import</h2>
          <p>{result.imported} voiture(s) importée(s).</p>
          {result.errors.length > 0 && (
            <>
              <p>{result.errors.length} ligne(s) ignorée(s) :</p>
              <ul>
                {result.errors.map((rowError, index) => (
                  <li key={`${rowError.row}-${index}`}>
                    Ligne {rowError.row} : {rowError.message}
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      )}
    </main>
  );
}
