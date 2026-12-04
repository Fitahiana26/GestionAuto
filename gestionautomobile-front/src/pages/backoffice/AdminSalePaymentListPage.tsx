import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { getSalePayments } from "../../services/paymentService";
import { getSales } from "../../services/saleService";
import {
  downloadInvoice,
  downloadSaleDocument,
  generateInvoice,
  generateSaleContract,
} from "../../services/saleDocumentService";
import type { Sale, SalePayment } from "../../types/Sale";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminSalePaymentListPage.css";

function carName(sale: Sale): string {
  return [sale.car.brand?.libelle, sale.car.nameCar, sale.car.model].filter(Boolean).join(" ") || "Voiture";
}

function clientName(sale: Sale): string {
  return [sale.user?.firstName, sale.user?.name].filter(Boolean).join(" ") || sale.user?.email || "Client inconnu";
}

function formatAmount(amount: number | null | undefined): string {
  return amount == null ? "—" : `${amount.toLocaleString("fr-FR", { maximumFractionDigits: 2 })} Ar`;
}

function formatDate(value: string | null | undefined, includeTime = false): string {
  if (!value) return "—";
  const date = new Date(includeTime ? value : `${value}T00:00:00`);
  if (Number.isNaN(date.getTime())) return "Date indisponible";
  return new Intl.DateTimeFormat(
    "fr-FR",
    includeTime ? { dateStyle: "medium", timeStyle: "short" } : { dateStyle: "medium" },
  ).format(date);
}

function isOverdue(sale: Sale): boolean {
  if (!sale.dueDate) return false;
  const balance = sale.remainingAmount ?? sale.sellingPrice;
  if (balance <= 0) return false;
  const today = new Date();
  const todayKey = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  return sale.dueDate.slice(0, 10) < todayKey;
}

export default function AdminSalePaymentListPage() {
  const [sales, setSales] = useState<Sale[]>([]);
  const [payments, setPayments] = useState<SalePayment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [documentAction, setDocumentAction] = useState<{ saleId: string; kind: "invoice" | "contract" } | null>(null);
  const [documentError, setDocumentError] = useState("");

  async function openSalePdf(saleId: string, kind: "invoice" | "contract") {
    const pdfWindow = window.open("about:blank", "_blank");
    if (!pdfWindow) {
      setDocumentError("Autorisez les fenêtres contextuelles pour ouvrir le document.");
      return;
    }

    setDocumentAction({ saleId, kind });
    setDocumentError("");
    try {
      const document = kind === "invoice"
        ? await generateInvoice(saleId)
        : await generateSaleContract(saleId);
      const pdf = kind === "invoice"
        ? await downloadInvoice(document.id)
        : await downloadSaleDocument(document.id);
      const pdfUrl = URL.createObjectURL(new Blob([pdf], { type: "application/pdf" }));
      pdfWindow.location.assign(pdfUrl);
      window.setTimeout(() => URL.revokeObjectURL(pdfUrl), 120_000);
    } catch (requestError: unknown) {
      pdfWindow.close();
      setDocumentError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible de générer ou d’ouvrir le document.")
          : "Une erreur inattendue est survenue pendant la génération du document.",
      );
    } finally {
      setDocumentAction(null);
    }
  }

  useEffect(() => {
    let active = true;

    async function loadSalesAndPayments() {
      setLoading(true);
      setError("");
      try {
        const [loadedSales, loadedPayments] = await Promise.all([getSales(), getSalePayments()]);
        if (active) {
          setSales(loadedSales);
          setPayments(loadedPayments);
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les ventes et leurs paiements.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadSalesAndPayments();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  const paymentsBySale = new Map<string, SalePayment[]>();
  for (const payment of payments) {
    const salePayments = paymentsBySale.get(payment.saleId) ?? [];
    salePayments.push(payment);
    paymentsBySale.set(payment.saleId, salePayments);
  }

  const orderedSales = [...sales].sort((first, second) =>
    (second.dateOfSale ?? "").localeCompare(first.dateOfSale ?? ""),
  );

  return (
    <main className="admin-sale-payments-page">
      <header className="admin-sale-payments-header">
        <div>
          <p className="admin-sale-payments-eyebrow">Administration</p>
          <h1>Ventes et paiements</h1>
          <p>Consultez le montant vendu, les paiements reçus et le solde de chaque vente.</p>
        </div>
        <div className="admin-sale-payments-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <Link to="/admin/entreprise">Configurer l’entreprise</Link>
          <Link to="/admin/dashboard">Retour au tableau de bord</Link>
        </div>
      </header>

      {loading && <p className="admin-sale-payments-status" role="status">Chargement des ventes et paiements…</p>}
      {error && <p className="admin-sale-payments-error" role="alert">{error}</p>}
      {documentError && <p className="admin-sale-payments-error" role="alert">{documentError}</p>}
      {!loading && !error && orderedSales.length === 0 && (
        <p className="admin-sale-payments-empty">Aucune vente enregistrée.</p>
      )}

      {!loading && !error && orderedSales.length > 0 && (
        <div className="admin-sale-payments-table-wrap">
          <table className="admin-sale-payments-table">
            <thead>
              <tr>
                <th scope="col">Vente</th>
                <th scope="col">Date</th>
                <th scope="col">Échéance</th>
                <th scope="col">Voiture</th>
                <th scope="col">Client</th>
                <th scope="col">Prix de vente</th>
                <th scope="col">Total payé</th>
                <th scope="col">Solde restant</th>
                <th scope="col">Paiements</th>
                <th scope="col">Documents</th>
              </tr>
            </thead>
            <tbody>
              {orderedSales.map((sale) => {
                const salePayments = paymentsBySale.get(sale.id) ?? [];
                const totalPaid = salePayments.reduce((total, payment) => total + (payment.montant ?? 0), 0);

                return (
                  <tr key={sale.id} className={isOverdue(sale) ? "admin-sale-overdue" : undefined}>
                    <td>{sale.id}</td>
                    <td>{formatDate(sale.dateOfSale)}</td>
                    <td className="admin-sale-due">
                      {formatDate(sale.dueDate)}
                      {isOverdue(sale) && <span> · En retard</span>}
                    </td>
                    <td>{carName(sale)}</td>
                    <td>
                      {clientName(sale)}
                      <br />
                      <span>{sale.user?.email}</span>
                    </td>
                    <td>{formatAmount(sale.sellingPrice)}</td>
                    <td>{formatAmount(totalPaid)}</td>
                    <td>{formatAmount(sale.remainingAmount ?? sale.sellingPrice)}</td>
                    <td>
                      <details className="admin-sale-payment-details">
                        <summary>
                          {salePayments.length} {salePayments.length === 1 ? "paiement" : "paiements"}
                        </summary>
                        {salePayments.length === 0 ? (
                          <p>Aucun paiement enregistré.</p>
                        ) : (
                          <div className="admin-sale-payment-lines">
                            {salePayments.map((payment) => (
                              <article key={payment.paymentId}>
                                <strong>{formatAmount(payment.montant)}</strong>
                                <span>{formatDate(payment.datePayment, true)}</span>
                                <span>{payment.paymentCategory || "Mode non renseigné"}</span>
                                <span>{payment.paymentStatus || "Statut non renseigné"}</span>
                                {payment.referencePayment && <span>Référence : {payment.referencePayment}</span>}
                              </article>
                            ))}
                          </div>
                        )}
                      </details>
                    </td>
                    <td>
                      <div className="admin-sale-document-actions">
                        <button
                          type="button"
                          disabled={documentAction !== null}
                          onClick={() => void openSalePdf(sale.id, "invoice")}
                        >
                          {documentAction?.saleId === sale.id && documentAction.kind === "invoice"
                            ? "Génération…"
                            : "Facturer"}
                        </button>
                        <button
                          type="button"
                          disabled={documentAction !== null}
                          onClick={() => void openSalePdf(sale.id, "contract")}
                        >
                          {documentAction?.saleId === sale.id && documentAction.kind === "contract"
                            ? "Génération…"
                            : "Contrat"}
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </main>
  );
}
