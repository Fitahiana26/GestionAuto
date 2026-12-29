import { useEffect, useState } from "react";
import type { ChangeEvent, FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import ExpenseImageViewer from "../../components/ExpenseImageViewer";
import { getAdminCars } from "../../services/adminCarService";
import { createExpense, getExpenseCategories, getExpenses } from "../../services/expenseService";
import type { Car } from "../../types/Car";
import type { CreateExpenseRequest, Expense, ExpenseCategoryOption } from "../../types/Expense";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import { readImageFile } from "../../utils/images";
import type { PickedImage } from "../../utils/images";
import "./AdminExpenseListPage.css";

interface ExpenseFilterValues {
  idCar: string;
  idExpenseCategory: string;
}

interface ExpenseFormValues {
  expenceDate: string;
  amount: string;
  description: string;
  idCar: string;
  idExpenseCategory: string;
}

const EMPTY_FORM: ExpenseFormValues = {
  expenceDate: "",
  amount: "",
  description: "",
  idCar: "",
  idExpenseCategory: "",
};

const EMPTY_FILTERS: ExpenseFilterValues = {
  idCar: "",
  idExpenseCategory: "",
};

function carLabel(car: Car): string {
  return [car.brand?.libelle,  car.model].filter(Boolean).join(" ") || car.id;
}

function formatDate(value: string | null): string {
  if (!value) return "—";
  const date = new Date(`${value}T00:00:00`);
  return Number.isNaN(date.getTime())
    ? "Date invalide"
    : new Intl.DateTimeFormat("fr-FR", { dateStyle: "medium" }).format(date);
}

function formatAmount(amount: number | null): string {
  return amount == null ? "—" : `${amount.toLocaleString("fr-FR")} Ar`;
}

export default function AdminExpenseListPage() {
  const { can } = useAuth();
  const canCreate = can("DEPENSES_CREER");
  const canListCars = canCreate || can("VEHICULES_CONSULTER") || can("RESERVATIONS_CREER");
  const [searchParams] = useSearchParams();
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [cars, setCars] = useState<Car[]>([]);
  const [categories, setCategories] = useState<ExpenseCategoryOption[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [optionsError, setOptionsError] = useState("");
  const [formError, setFormError] = useState("");
  const [success, setSuccess] = useState("");
  const [formOpen, setFormOpen] = useState(searchParams.get("ajouter") === "1");
  const [saving, setSaving] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const [filterValues, setFilterValues] = useState<ExpenseFilterValues>(EMPTY_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState<ExpenseFilterValues>(EMPTY_FILTERS);
  const [form, setForm] = useState<ExpenseFormValues>(EMPTY_FORM);
  const [image, setImage] = useState<PickedImage | null>(null);
  const [imageError, setImageError] = useState("");
  const [fileInputKey, setFileInputKey] = useState(0);
  const hasActiveFilters = Boolean(appliedFilters.idCar || appliedFilters.idExpenseCategory);
  const visibleExpenses = expenses.filter((expense) => (
    (!appliedFilters.idCar || expense.car?.id === appliedFilters.idCar)
    && (!appliedFilters.idExpenseCategory
      || expense.expenseCategory?.id === appliedFilters.idExpenseCategory)
  ));

  const totalAmount = visibleExpenses.reduce(
    (sum, expense) => sum + (expense.amount ?? 0),
    0,
  );
  const filteredCar = appliedFilters.idCar
    ? cars.find((car) => car.id === appliedFilters.idCar)
    : null;

  useEffect(() => {
    let active = true;

    async function loadData() {
      setLoading(true);
      setLoadError("");
      try {
        const loadedExpenses = await getExpenses();
        if (active) {
          setExpenses(loadedExpenses);
        }
      } catch (error: unknown) {
        if (active) setLoadError(getApiErrorMessage(error, "Impossible de charger les dépenses."));
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadData();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  useEffect(() => {
    let active = true;

    void getExpenseCategories()
      .then((loadedCategories) => {
        if (active) setCategories(loadedCategories);
      })
      .catch((error: unknown) => {
        if (active) setOptionsError(getApiErrorMessage(error, "Impossible de charger les catégories."));
      });

    if (canListCars) void getAdminCars()
      .then((loadedCars) => {
        if (active) setCars(loadedCars);
      })
      .catch((error: unknown) => {
        if (active) setOptionsError(getApiErrorMessage(error, "Impossible de charger les voitures."));
      });

    return () => {
      active = false;
    };
  }, [canListCars]);

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAppliedFilters({ ...filterValues });
  }

  function clearFilters() {
    setFilterValues(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
  }

  function updateFilter(field: keyof ExpenseFilterValues, value: string) {
    setFilterValues((current) => ({ ...current, [field]: value }));
  }

  function resetImage() {
    setImage(null);
    setImageError("");
    setFileInputKey((key) => key + 1); // vide le champ fichier
  }

  async function handleImageChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) {
      resetImage();
      return;
    }
    try {
      setImageError("");
      setImage(await readImageFile(file));
    } catch (error: unknown) {
      setImage(null);
      setImageError(error instanceof Error ? error.message : "Image invalide.");
      setFileInputKey((key) => key + 1);
    }
  }

  async function submitExpense(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFormError("");
    setSuccess("");

    const request: CreateExpenseRequest = {
      amount: Number(form.amount),
      expenceDate: form.expenceDate,
      description: form.description.trim(),
      idCar: form.idCar || null,
      idExpenseCategory: form.idExpenseCategory,
      imageBase64: image?.imageBase64 ?? null,
      imageType: image?.imageType ?? null,
    };

    setSaving(true);
    try {
      await createExpense(request);
      setForm(EMPTY_FORM);
      resetImage();
      setFormOpen(false);
      setSuccess("La dépense a été enregistrée.");
      setReloadKey((key) => key + 1);
    } catch (error: unknown) {
      setFormError(getApiErrorMessage(error, "Impossible d’enregistrer la dépense."));
    } finally {
      setSaving(false);
    }
  }

  function openForm() {
    setForm(EMPTY_FORM);
    resetImage();
    setFormError("");
    setSuccess("");
    setFormOpen(true);
  }

  return (
    <main className="admin-expenses-page">
      <header className="admin-expenses-header">
        <div>
          <p className="admin-expenses-eyebrow">Administration</p>
          <h1>Dépenses</h1>
          <p>Consultez et enregistrez les dépenses, liées ou non à une voiture.</p>
        </div>
        <div className="admin-expenses-actions">
          {canCreate && <button type="button" onClick={openForm}>Ajouter une dépense</button>}
          <button
            type="button"
            className="admin-expenses-secondary"
            onClick={() => setReloadKey((key) => key + 1)}
            disabled={loading}
          >
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <DashboardLink />
        </div>
      </header>

      {success && <p className="admin-expenses-success" role="status">{success}</p>}

      {optionsError && <p className="admin-expenses-error" role="alert">{optionsError}</p>}

      <form className="admin-expense-filters" onSubmit={applyFilters}>
        <label>
          Catégorie
          <select
            value={filterValues.idExpenseCategory}
            onChange={(event) => updateFilter("idExpenseCategory", event.target.value)}
          >
            <option value="">Toutes les catégories</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.nameCategory || "Catégorie sans nom"}
              </option>
            ))}
          </select>
        </label>
        <label>
          Voiture
          <select
            value={filterValues.idCar}
            onChange={(event) => updateFilter("idCar", event.target.value)}
          >
            <option value="">Toutes les voitures</option>
            {cars.map((car) => (
              <option key={car.id} value={car.id}>{carLabel(car)}</option>
            ))}
          </select>
        </label>
        <div className="admin-expense-filter-actions">
          <button type="submit">Filtrer</button>
          <button type="button" className="admin-expenses-secondary" onClick={clearFilters}>
            Réinitialiser
          </button>
        </div>
      </form>

      {formOpen && (
        <form className="admin-expense-form" onSubmit={submitExpense}>
          <h2>Nouvelle dépense</h2>
          <div className="admin-expense-form-grid">
            <label>
              Date
              <input
                type="date"
                required
                value={form.expenceDate}
                onChange={(event) => setForm((current) => ({ ...current, expenceDate: event.target.value }))}
              />
            </label>
            <label>
              Montant
              <input
                type="number"
                min="0.01"
                step="0.01"
                required
                value={form.amount}
                onChange={(event) => setForm((current) => ({ ...current, amount: event.target.value }))}
              />
            </label>
            <label>
              Catégorie
              <select
                required
                value={form.idExpenseCategory}
                onChange={(event) => setForm((current) => ({ ...current, idExpenseCategory: event.target.value }))}
              >
                <option value="" disabled>Choisir une catégorie</option>
                {categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.nameCategory || "Catégorie sans nom"}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Voiture <span>(facultatif)</span>
              <select
                value={form.idCar}
                onChange={(event) => setForm((current) => ({ ...current, idCar: event.target.value }))}
              >
                <option value="">Dépense générale — aucune voiture</option>
                {cars.map((car) => (
                  <option key={car.id} value={car.id}>{carLabel(car)}</option>
                ))}
              </select>
            </label>
            <label className="admin-expense-description">
              Description
              <textarea
                required
                maxLength={150}
                rows={3}
                value={form.description}
                onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
              />
            </label>
            <label className="admin-expense-description">
              Justificatif <span>(image, facultatif, 2 Mo max)</span>
              <input
                key={fileInputKey}
                type="file"
                accept="image/*"
                onChange={(event) => void handleImageChange(event)}
              />
            </label>
          </div>

          {imageError && <p className="admin-expenses-error" role="alert">{imageError}</p>}
          {image && (
            <div>
              <img
                src={`data:${image.imageType};base64,${image.imageBase64}`}
                alt="Aperçu du justificatif"
                style={{ maxWidth: 200, maxHeight: 200, display: "block", marginBottom: 8 }}
              />
              <button type="button" className="admin-expenses-secondary" onClick={resetImage}>
                Retirer l'image
              </button>
            </div>
          )}

          {categories.length === 0 && (
            <p className="admin-expenses-error" role="alert">
              Aucune catégorie n’est configurée. Ajoutez-en une avant d’enregistrer une dépense.
            </p>
          )}
          {formError && <p className="admin-expenses-error" role="alert">{formError}</p>}
          <div className="admin-expense-form-actions">
            <button type="submit" disabled={saving || categories.length === 0}>
              {saving ? "Enregistrement…" : "Enregistrer"}
            </button>
            <button
              type="button"
              className="admin-expenses-secondary"
              onClick={() => {
                setFormOpen(false);
                setFormError("");
                resetImage();
              }}
              disabled={saving}
            >
              Annuler
            </button>
          </div>
        </form>
      )}

      {loading && <p className="admin-expenses-status" role="status">Chargement des dépenses…</p>}
      {loadError && <p className="admin-expenses-error" role="alert">{loadError}</p>}
      {!loading && !loadError && visibleExpenses.length === 0 && (
        <p className="admin-expenses-empty">
          {hasActiveFilters ? "Aucune dépense ne correspond aux filtres." : "Aucune dépense enregistrée."}
        </p>
    
      )}
      {!loading && !loadError && visibleExpenses.length > 0 && (
        <div className="admin-expenses-table-wrap">
          <table className="admin-expenses-table">
            <thead>
              <tr>
                <th scope="col">Date</th>
                <th scope="col">Montant</th>
                <th scope="col">Description</th>
                <th scope="col">Voiture</th>
                <th scope="col">Catégorie</th>
                <th scope="col">Justificatif</th>
              </tr>
            </thead>
            <tbody>
              {visibleExpenses.map((expense) => (
                <tr key={expense.id}>
                  <td>{formatDate(expense.expenceDate)}</td>
                  <td>{formatAmount(expense.amount)}</td>
                  <td>{expense.description || "—"}</td>
                  <td>{expense.car ? carLabel(expense.car) : "Dépense générale"}</td>
                  <td>{expense.expenseCategory?.nameCategory || "—"}</td>
                  <td>
                    <ExpenseImageViewer expenseId={expense.id} hasImage={expense.hasImage} />
                  </td>
                </tr>
              ))}
            </tbody>
          {appliedFilters.idCar && (
            <tfoot>
              <tr className="admin-expenses-total">
                <th scope="row">Total</th>
                <td>{formatAmount(totalAmount)}</td>
                <td colSpan={4}>
                  {filteredCar ? carLabel(filteredCar) : "Voiture sélectionnée"}
                  {" · "}
                  {visibleExpenses.length} dépense{visibleExpenses.length > 1 ? "s" : ""}
                </td>
              </tr>
            </tfoot>
          )}
          </table>
        </div>
      )}
    </main>
  );
}