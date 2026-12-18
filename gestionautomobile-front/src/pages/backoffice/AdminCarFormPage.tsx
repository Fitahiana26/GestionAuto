import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { createCar, getCarReferences } from "../../services/adminCarService";
import { uploadCarPhotos } from "../../services/carPhotoService";
import PhotoPicker from "../../components/PhotoPicker";
import type { CarFormData, CarReference } from "../../types/Car";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminCarFormPage.css";

interface FormState {
  nameCar: string;
  model: string;
  description: string;
  years: string;
  puissance: string;
  mileage: string;
  color: string;
  consumption: string;
  price: string;
  purchasePrice: string;
  chassisNumber: string;
  registrationNumber: string;
  dateAdded: string;
  brandId: string;
  categoryId: string;
  fuelTypeId: string;
  statusId: string;
}

function today(): string {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

const emptyForm = (): FormState => ({
  nameCar: "", model: "", description: "", years: "", puissance: "", mileage: "", color: "", consumption: "",
  price: "", purchasePrice: "", chassisNumber: "", registrationNumber: "", dateAdded: today(),
  brandId: "", categoryId: "", fuelTypeId: "", statusId: "",
});

function optionalNumber(value: string): number | null {
  return value.trim() === "" ? null : Number(value);
}

export default function AdminCarFormPage() {
  const [form, setForm] = useState<FormState>(emptyForm);
  const [photos, setPhotos] = useState<File[]>([]);
  const [brands, setBrands] = useState<CarReference[]>([]);
  const [categories, setCategories] = useState<CarReference[]>([]);
  const [fuelTypes, setFuelTypes] = useState<CarReference[]>([]);
  const [statuses, setStatuses] = useState<CarReference[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const [b, c, f, s] = await Promise.all([
          getCarReferences("brands"),
          getCarReferences("categories"),
          getCarReferences("fuel-types"),
          getCarReferences("statuses"),
        ]);
        if (!active) return;
        setBrands(b);
        setCategories(c);
        setFuelTypes(f);
        setStatuses(s);
        const available = s.find((status) => status.libelle?.trim().toLowerCase() === "disponible");
        setForm((current) => ({ ...current, statusId: available?.id ?? "" }));
      } catch (requestError: unknown) {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les listes (marques, catégories…)."));
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, []);

  function update(field: keyof FormState, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setSuccess("");

    const price = Number(form.price);
    const purchasePrice = optionalNumber(form.purchasePrice);
    const years = optionalNumber(form.years);
    if (!Number.isFinite(price) || price <= 0) {
      setError("Le prix de vente doit être supérieur à zéro.");
      return;
    }
    if (purchasePrice != null && (!Number.isFinite(purchasePrice) || purchasePrice < 0)) {
      setError("Le prix d’achat est invalide.");
      return;
    }
    if (years != null && (!Number.isInteger(years) || years < 1900 || years > new Date().getFullYear() + 1)) {
      setError("L’année est invalide.");
      return;
    }

    const payload: CarFormData = {
      nameCar: form.nameCar.trim(),
      model: form.model.trim(),
      description: form.description.trim(),
      years,
      puissance: form.puissance.trim(),
      mileage: optionalNumber(form.mileage),
      color: form.color.trim(),
      consumption: form.consumption.trim(),
      price,
      purchasePrice,
      chassisNumber: form.chassisNumber.trim(),
      registrationNumber: form.registrationNumber.trim(),
      dateAdded: form.dateAdded,
      brandId: form.brandId,
      categoryId: form.categoryId,
      fuelTypeId: form.fuelTypeId,
      statusId: form.statusId,
    };

    setSubmitting(true);
    try {
      const car = await createCar(payload);
      const carLabel = [payload.nameCar, payload.model].filter(Boolean).join(" ");

      // La voiture existe maintenant : on envoie ses photos avec son identifiant.
      let photosMessage = "";
      if (photos.length > 0) {
        try {
          const uploaded = await uploadCarPhotos(car.id, photos);
          photosMessage = ` ${uploaded.length} photo(s) ajoutée(s).`;
        } catch (photoError: unknown) {
          setError(
            `La voiture est enregistrée, mais les photos n’ont pas pu être envoyées : ${getApiErrorMessage(
              photoError,
              "erreur d’envoi.",
            )} Ajoute-les depuis la liste des voitures (« Gérer les photos »).`,
          );
        }
      }

      setSuccess(`Voiture « ${carLabel} » enregistrée (${car.id}).${photosMessage}`);
      setForm((current) => ({ ...emptyForm(), statusId: current.statusId }));
      setPhotos([]);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible d’enregistrer la voiture."));
    } finally {
      setSubmitting(false);
    }
  }

  const select = (id: string, label: string, field: keyof FormState, options: CarReference[]) => (
    <div className="admin-car-form-field">
      <label htmlFor={id}>{label}</label>
      <select id={id} value={form[field]} onChange={(event) => update(field, event.target.value)} required>
        <option value="" disabled>Choisir…</option>
        {options.map((option) => (
          <option key={option.id} value={option.id}>{option.libelle}</option>
        ))}
      </select>
    </div>
  );

  const input = (
    id: string, label: string, field: keyof FormState,
    props: { type?: string; required?: boolean; maxLength?: number; min?: string; step?: string } = {},
  ) => (
    <div className="admin-car-form-field">
      <label htmlFor={id}>{label}</label>
      <input id={id} value={form[field]} onChange={(event) => update(field, event.target.value)} {...props} />
    </div>
  );

  return (
    <main className="admin-car-form-page">
      <header>
        <p className="admin-car-form-eyebrow">Administration · Voitures</p>
        <h1>Ajouter une voiture</h1>
        <Link to="/admin/voitures">Retour à la liste des voitures</Link>
      </header>

      {loading && <p role="status">Chargement du formulaire…</p>}
      {error && <p className="admin-car-form-error" role="alert">{error}</p>}
      {success && <p className="admin-car-form-success" role="status">{success}</p>}

      {!loading && (
        <form className="admin-car-form" onSubmit={handleSubmit}>
          {input("car-name", "Nom", "nameCar", { required: true, maxLength: 50 })}
          {input("car-model", "Modèle", "model", { required: true, maxLength: 50 })}
          {select("car-brand", "Marque", "brandId", brands)}
          {select("car-category", "Catégorie", "categoryId", categories)}
          {select("car-fuel", "Carburant", "fuelTypeId", fuelTypes)}
          {select("car-status", "Statut", "statusId", statuses)}
          {input("car-years", "Année", "years", { type: "number", min: "1900", step: "1" })}
          {input("car-puissance", "Puissance", "puissance", { maxLength: 50 })}
          {input("car-mileage", "Kilométrage (km)", "mileage", { type: "number", min: "0", step: "0.01" })}
          {input("car-color", "Couleur", "color", { maxLength: 50 })}
          {input("car-consumption", "Consommation", "consumption", { maxLength: 50 })}
          {input("car-price", "Prix de vente (Ar)", "price", { type: "number", min: "0.01", step: "0.01", required: true })}
          {input("car-purchase", "Prix d’achat (Ar)", "purchasePrice", { type: "number", min: "0", step: "0.01" })}
          {input("car-chassis", "Numéro de châssis", "chassisNumber", { maxLength: 50 })}
          {input("car-registration", "Immatriculation", "registrationNumber", { maxLength: 50 })}
          {input("car-date", "Date d’ajout", "dateAdded", { type: "date", required: true })}
          <div className="admin-car-form-field admin-car-form-wide">
            <label htmlFor="car-description">Description (50 caractères max)</label>
            <input id="car-description" value={form.description} maxLength={50}
              onChange={(event) => update("description", event.target.value)} />
          </div>
          <div className="admin-car-form-field admin-car-form-wide" role="group" aria-labelledby="car-photos-label">
            <span id="car-photos-label">Photos (facultatif)</span>
            <PhotoPicker files={photos} onChange={setPhotos} disabled={submitting} />
          </div>
          <button type="submit" disabled={submitting}>
            {submitting ? "Enregistrement…" : "Enregistrer la voiture"}
          </button>
        </form>
      )}
    </main>
  );
}