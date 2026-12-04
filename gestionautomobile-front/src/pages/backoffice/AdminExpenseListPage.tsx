import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { getAdminCars } from "../../services/adminCarService";
import { createExpense, getExpenseCategories, getExpenses } from "../../services/expenseService";
import type { Car } from "../../types/Car";
import type { CreateExpenseRequest, Expense, ExpenseCategoryOption } from "../../types/Expense";
import { getApiErrorMessage } from "../../utils/errors";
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
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || car.id;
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
  const hasActiveFilters = Boolean(appliedFilters.idCar || appliedFilters.idExpenseCategory);
  const visibleExpenses = expenses.filter((expense) => (
    (!appliedFilters.idCar || expense.car?.id === appliedFilters.idCar)
    && (!appliedFilters.idExpenseCategory
      || expense.expenseCategory?.id === appliedFilters.idExpenseCategory)
  ));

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

    void getAdminCars()
      .then((loadedCars) => {
        if (active) setCars(loadedCars);
      })
      .catch((error: unknown) => {
        if (active) setOptionsError(getApiErrorMessage(error, "Impossible de charger les voitures."));
      });

    return () => {
      active = false;
    };
  }, []);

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

  async function submitExpense(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFormError("");
    setSuccess("");

    const request: CreateExpenseRequest = {
      amount: Number(form.amount),
      expenceDate: form.expenceDate,
      description: form.description.trim(),
      noticed: null,
      idCar: form.idCar || null,
      idExpenseCategory: form.idExpenseCategory,
    };

    setSaving(true);
    try {
      await createExpense(request);
      setForm(EMPTY_FORM);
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
          <button type="button" onClick={openForm}>Ajouter une dépense</button>
          <button
            type="button"
            className="admin-expenses-secondary"
            onClick={() => setReloadKey((key) => key + 1)}
            disabled={loading}
          >
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <Link to="/admin/dashboard">Retour au tableau de bord</Link>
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
                maxLength={100}
                rows={3}
                value={form.description}
                onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
              />
            </label>
          </div>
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
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </main>
  );
}
