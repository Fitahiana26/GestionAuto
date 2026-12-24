import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link, useSearchParams } from "react-router-dom";
import {
  getPaymentCategories,
  recordDepositWithSale,
  recordReservationDeposit,
} from "../../services/paymentService";
import { getReservation, getSale } from "../../services/saleService";
import type { Reservation } from "../../types/Reservation";
import type { PaymentCategory, Sale } from "../../types/Sale";
import { getApiErrorMessage } from "../../utils/errors";
import { getPaymentRule } from "../../utils/paymentRules";
import PaymentProofFields from "../../components/PaymentProofFields";
import "./AdminReservationPaymentPage.css";

function formatAmount(amount: number): string {
  return `${amount.toLocaleString("fr-FR", { maximumFractionDigits: 2 })} Ar`;
}

function carName(car: Sale["car"] | Reservation["car"]): string {
  return [car.brand?.libelle, car.model].filter(Boolean).join(" ") || "Voiture";
}

function clientName(user: Sale["user"] | Reservation["user"]): string {
  return [user?.firstName, user?.name].filter(Boolean).join(" ") || user?.email || "";
}

export default function AdminReservationPaymentPage() {
  const [searchParams] = useSearchParams();
  const saleId = searchParams.get("saleId") ?? "";
  const reservationId = searchParams.get("reservationId") ?? "";
  const dueDate = searchParams.get("dueDate") ?? "";
  const plannedPrice = Number(searchParams.get("sellingPrice") ?? "");
  // Acompte sans vente existante : la vente sera créée en même temps que le paiement.
  const isNewSale = !saleId && Boolean(reservationId);
  const [sale, setSale] = useState<Sale | null>(null);
  const [reservation, setReservation] = useState<Reservation | null>(null);
  const [categories, setCategories] = useState<PaymentCategory[]>([]);
  // null : rien n'a été saisi, le champ affiche le solde à payer.
  const [amount, setAmount] = useState<string | null>(null);
  const [categoryId, setCategoryId] = useState("");
  const [reference, setReference] = useState("");
  const [justificatif, setJustificatif] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadPaymentData() {
      if (!saleId && !isNewSale) {
        setError("Vente manquante. Reprenez le processus depuis la liste des réservations.");
        setLoading(false);
        return;
      }
      if (isNewSale && (!dueDate || !Number.isFinite(plannedPrice) || plannedPrice <= 0)) {
        setError("Prix ou date limite manquant. Reprenez le processus depuis la réservation.");
        setLoading(false);
        return;
      }

      try {
        const [loadedSale, loadedReservation, loadedCategories] = await Promise.all([
          saleId ? getSale(saleId) : Promise.resolve(null),
          isNewSale ? getReservation(reservationId) : Promise.resolve(null),
          getPaymentCategories(),
        ]);
        if (active) {
          setSale(loadedSale);
          setReservation(loadedReservation);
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
  }, [saleId, isNewSale, reservationId, dueDate, plannedPrice]);

  const isDeposit = Boolean(reservationId);
  const remaining = sale ? sale.remainingAmount ?? sale.sellingPrice : isNewSale ? plannedPrice : 0;
  const amountValue = amount ?? String(remaining);
  const summary = sale
    ? { car: carName(sale.car), client: clientName(sale.user), price: sale.sellingPrice }
    : reservation
      ? { car: carName(reservation.car), client: clientName(reservation.user), price: plannedPrice }
      : null;

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!summary) return;
    const parsedAmount = Number(amountValue);
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0 || parsedAmount > remaining) {
      setError(`Entrez un montant supérieur à zéro et inférieur ou égal au solde (${formatAmount(remaining)}).`);
      return;
    }
    if (!categoryId) {
      setError("Choisissez un mode de paiement.");
      return;
    }

    // Mêmes règles que le back (PaymentRules) : l'utilisateur voit l'erreur avant l'envoi.
    const rule = getPaymentRule(categoryId);
    if (rule.referenceRequired && !reference.trim()) {
      setError("La référence est obligatoire pour ce mode de paiement.");
      return;
    }
    if (rule.imageRequired && !justificatif) {
      setError(`Joignez le justificatif (${rule.imageLabel.toLowerCase()}) pour ce mode de paiement.`);
      return;
    }

    setSubmitting(true);
    setError("");
    try {
      if (isNewSale) {
        // Vente et acompte enregistrés ensemble : si le paiement est refusé, aucune vente n'est créée.
        await recordDepositWithSale(
          {
            reservationId,
            sellingPrice: plannedPrice,
            dueDate,
            montant: parsedAmount,
            referencePayment: reference.trim(),
            paymentCategoryId: categoryId,
          },
          justificatif,
        );
      } else {
        await recordReservationDeposit(
          {
            saleId,
            reservationId: reservationId || undefined,
            montant: parsedAmount,
            referencePayment: reference.trim(),
            paymentCategoryId: categoryId,
          },
          justificatif,
        );
      }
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
            ? "La vente est créée et la réservation confirmée uniquement après l’enregistrement réussi de ce paiement."
            : "Enregistrez un paiement sur le solde de cette vente."}
        </p>
      </header>

      {loading && <p role="status">Chargement des informations de vente…</p>}
      {error && <p className="admin-reservation-payment-error" role="alert">{error}</p>}
      {success && (
        <section className="admin-reservation-payment-success" role="status">
          <h2>{isDeposit ? "Acompte enregistré" : "Paiement enregistré"}</h2>
          <p>{isDeposit ? "La vente et le paiement ont été enregistrés, la réservation est maintenant confirmée." : "Le paiement a été enregistré."}</p>
          <Link to={isDeposit ? "/admin/reservations/non-confirmees" : "/admin/reservations/avec-acompte"}>Retour aux réservations</Link>
        </section>
      )}

      {summary && !loading && !success && (
        <form className="admin-reservation-payment-form" onSubmit={handleSubmit}>
          <dl>
            <div><dt>Voiture</dt><dd>{summary.car}</dd></div>
            <div><dt>Client</dt><dd>{summary.client}</dd></div>
            <div><dt>Prix de vente</dt><dd>{formatAmount(summary.price)}</dd></div>
            {isNewSale && <div><dt>Date limite du paiement</dt><dd>{dueDate}</dd></div>}
            <div><dt>Solde à payer</dt><dd>{formatAmount(remaining)}</dd></div>
          </dl>

          <label htmlFor="deposit-amount">{isDeposit ? "Montant de l’acompte (Ar)" : "Montant du paiement (Ar)"}</label>
          <input
            id="deposit-amount"
            type="number"
            min="0.01"
            max={remaining}
            step="0.01"
            value={amountValue}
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

          <PaymentProofFields
            categoryId={categoryId}
            reference={reference}
            onReferenceChange={setReference}
            file={justificatif}
            onFileChange={setJustificatif}
          />

          <button type="submit" disabled={submitting || categories.length === 0}>
            {submitting ? "Enregistrement…" : isDeposit ? "Enregistrer l’acompte et confirmer" : "Payer"}
          </button>
        </form>
      )}
    </main>
  );
}