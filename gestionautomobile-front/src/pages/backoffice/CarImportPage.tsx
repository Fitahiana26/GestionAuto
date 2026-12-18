import { useState, type ChangeEvent, type FormEvent } from "react";
import { Link } from "react-router-dom";
import axios from "axios";
import { api } from "../../services/apiClient";
import { getApiErrorMessage } from "../../utils/errors";

type ImportResult = {
  imported: number;
  errors: { row: number; message: string }[];
  photosImported?: number;
  photoWarnings?: string[];
};

const MAX_FILE_BYTES = 10 * 1024 * 1024; // même limite que le backend (10 Mo)
const MAX_ZIP_BYTES = 100 * 1024 * 1024; // même limite que le backend (100 Mo)
const ALLOWED_EXTENSIONS = [".csv", ".xlsx"];

const CSV_TEMPLATE =
  "nom;modele;description;date_ajout;prix_achat;annee;kilometrage;couleur;numero_chassis;immatriculation;consommation;prix_vente;marque;categorie;carburant;statut\r\n";

export default function CarImportPage() {
  const [file, setFile] = useState<File | null>(null);
  const [images, setImages] = useState<File | null>(null);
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

  const handleImagesChange = (event: ChangeEvent<HTMLInputElement>) => {
    const selected = event.target.files?.[0] ?? null;
    setResult(null);
    setError("");
    if (selected) {
      if (!selected.name.toLowerCase().endsWith(".zip")) {
        setImages(null);
        setError("Les images doivent être regroupées dans un fichier .zip.");
        return;
      }
      if (selected.size > MAX_ZIP_BYTES) {
        setImages(null);
        setError("L’archive d’images ne doit pas dépasser 100 Mo.");
        return;
      }
    }
    setImages(selected);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!file) {
      setError("Choisissez un fichier CSV ou Excel (.xlsx).");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    if (images) formData.append("images", images);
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
      <p>
        <strong>Images (facultatif)</strong> : ajoutez une archive <code>.zip</code> (100 Mo maximum)
        dont les images (JPG, PNG, GIF, WEBP ; 5 Mo maximum chacune) portent le <em>numéro de châssis</em>{" "}
        de la voiture, par exemple <code>ABC123.jpg</code>, <code>ABC123-2.png</code>,{" "}
        <code>ABC123-3.webp</code> (le chiffre donne l’ordre). Les voitures doivent donc avoir un
        numéro de châssis dans le fichier. Maximum 10 photos par voiture.
      </p>
      <form onSubmit={handleSubmit}>
        <div>
          <label htmlFor="car-import-file">Fichier (.csv ou .xlsx)</label>{" "}
          <input
            id="car-import-file"
            type="file"
            accept=".csv,.xlsx"
            onChange={handleFileChange}
            required
          />
        </div>
        <div style={{ marginTop: "0.75rem" }}>
          <label htmlFor="car-import-images">Images (.zip, facultatif)</label>{" "}
          <input
            id="car-import-images"
            type="file"
            accept=".zip"
            onChange={handleImagesChange}
          />
        </div>
        <button type="submit" disabled={isUploading || !file} style={{ marginTop: "1rem" }}>
          {isUploading ? "Import en cours…" : "Importer les voitures"}
        </button>
      </form>

      {error && <p role="alert">{error}</p>}
      {result && (
        <section aria-live="polite">
          <h2>Résultat de l’import</h2>
          <p>{result.imported} voiture(s) importée(s).</p>
          {images && <p>{result.photosImported ?? 0} photo(s) rattachée(s).</p>}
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
          {result.photoWarnings && result.photoWarnings.length > 0 && (
            <>
              <p>{result.photoWarnings.length} avertissement(s) sur les images :</p>
              <ul>
                {result.photoWarnings.map((warning, index) => (
                  <li key={`${warning}-${index}`}>{warning}</li>
                ))}
              </ul>
            </>
          )}
        </section>
      )}
    </main>
  );
}