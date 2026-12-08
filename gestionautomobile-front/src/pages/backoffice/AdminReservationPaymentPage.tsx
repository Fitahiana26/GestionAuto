import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link, useSearchParams } from "react-router-dom";
import {
  getPaymentCategories,
  recordReservationDeposit,
} from "../../services/paymentService";
import { getSale } from "../../services/saleService";
import type { PaymentCategory, Sale } from "../../types/Sale";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationPaymentPage.css";

function formatAmount(amount: number): string {
  return `${amount.toLocaleString("fr-FR", { maximumFractionDigits: 2 })} Ar`;
}

function carName(sale: Sale): string {
  return [sale.car.brand?.libelle, sale.car.nameCar, sale.car.model].filter(Boolean).join(" ") || "Voiture";
}

export default function AdminReservationPaymentPage() {
  const [searchParams] = useSearchParams();
  const saleId = searchParams.get("saleId") ?? "";
  const reservationId = searchParams.get("reservationId") ?? "";
  const [sale, setSale] = useState<Sale | null>(null);
  const [categories, setCategories] = useState<PaymentCategory[]>([]);
  const [amount, setAmount] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [reference, setReference] = useState("");
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadPaymentData() {
      if (!saleId) {
        setError("Vente manquante. Reprenez le processus depuis la liste des réservations.");
        setLoading(false);
        return;
      }

      try {
        const [loadedSale, loadedCategories] = await Promise.all([
          getSale(saleId),
          getPaymentCategories(),
        ]);
        if (active) {
          setSale(loadedSale);
          setCategories(loadedCategories);
          setCategoryId(loadedCategories[0]?.id ?? "");
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les informations du paiement.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadPaymentData();
    return () => {
      active = false;
    };
  }, [saleId]);

  const isDeposit = Boolean(reservationId);
  const remaining = sale ? sale.remainingAmount ?? sale.sellingPrice : 0;

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!sale) return;
    const parsedAmount = Number(amount);
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0 || parsedAmount > remaining) {
      setError(`Entrez un montant supérieur à zéro et inférieur ou égal au solde (${formatAmount(remaining)}).`);
      return;
    }
    if (!categoryId) {
      setError("Choisissez un mode de paiement.");
      return;
    }

    setSubmitting(true);
    setError("");
    try {
      await recordReservationDeposit({
        saleId,
        reservationId: reservationId || undefined,
        montant: parsedAmount,
        referencePayment: reference.trim(),
        paymentCategoryId: categoryId,
      });
      setSuccess(true);
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, isDeposit ? "Impossible d’enregistrer l’acompte." : "Impossible d’enregistrer le paiement.")
          : "Une erreur inattendue est survenue pendant l’enregistrement.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="admin-reservation-payment-page">
      <header>
        <p className="admin-reservation-payment-eyebrow">Administration · Paiement</p>
        <h1>{isDeposit ? "Enregistrer l’acompte" : "Payer"}</h1>
        <p>
          {isDeposit
            ? "La réservation sera confirmée uniquement après l’enregistrement réussi de ce paiement."
            : "Enregistrez un paiement sur le solde de cette vente."}
        </p>
      </header>

      {loading && <p role="status">Chargement des informations de vente…</p>}
      {error && <p className="admin-reservation-payment-error" role="alert">{error}</p>}
      {success && (
        <section className="admin-reservation-payment-success" role="status">
          <h2>{isDeposit ? "Acompte enregistré" : "Paiement enregistré"}</h2>
          <p>{isDeposit ? "Le paiement a été enregistré et la réservation est maintenant confirmée." : "Le paiement a été enregistré."}</p>
          <Link to={isDeposit ? "/admin/reservations/non-confirmees" : "/admin/reservations/avec-acompte"}>Retour aux réservations</Link>
        </section>
      )}

      {sale && !loading && !success && (
        <form className="admin-reservation-payment-form" onSubmit={handleSubmit}>
          <dl>
            <div><dt>Voiture</dt><dd>{carName(sale)}</dd></div>
            <div><dt>Client</dt><dd>{[sale.user?.firstName, sale.user?.name].filter(Boolean).join(" ") || sale.user?.email}</dd></div>
            <div><dt>Prix de vente</dt><dd>{formatAmount(sale.sellingPrice)}</dd></div>
            <div><dt>Solde à payer</dt><dd>{formatAmount(remaining)}</dd></div>
          </dl>

          <label htmlFor="deposit-amount">{isDeposit ? "Montant de l’acompte (Ar)" : "Montant du paiement (Ar)"}</label>
          <input
            id="deposit-amount"
            type="number"
            min="0.01"
            max={remaining}
            step="0.01"
            value={amount}
            onChange={(event) => setAmount(event.target.value)}
            required
          />

          <label htmlFor="payment-category">Mode de paiement</label>
          <select
            id="payment-category"
            value={categoryId}
            onChange={(event) => setCategoryId(event.target.value)}
            required
          >
            <option value="" disabled>Choisir un mode de paiement</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>{category.paymentCategory}</option>
            ))}
          </select>
          {categories.length === 0 && (
            <p className="admin-reservation-payment-error" role="alert">
              Aucun mode de paiement n’est configuré. Le paiement ne peut pas être enregistré.
            </p>
          )}

          <label htmlFor="payment-reference">Référence du paiement (facultatif)</label>
          <input
            id="payment-reference"
            value={reference}
            onChange={(event) => setReference(event.target.value)}
            maxLength={50}
          />

          <button type="submit" disabled={submitting || categories.length === 0}>
            {submitting ? "Enregistrement…" : isDeposit ? "Enregistrer l’acompte et confirmer" : "Payer"}
          </button>
        </form>
      )}
    </main>
  );
}
