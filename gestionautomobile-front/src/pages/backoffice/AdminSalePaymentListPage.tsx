import { useEffect, useRef, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { getSalePayments } from "../../services/paymentService";
import { getSales } from "../../services/saleService";
import {
  downloadInvoice,
  downloadSaleDocument,
  generateInvoice,
  generateSaleContract,
} from "../../services/saleDocumentService";
import type { Sale, SalePayment } from "../../types/Sale";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminSalePaymentListPage.css";
import { getJustificatifUrl } from "../../utils/paymentRules";
import { SALE_STATUS_LABELS, saleRemaining, saleStatus } from "../../utils/saleStatus";

function carName(sale: Sale): string {
  return [sale.car.brand?.libelle, sale.car.model].filter(Boolean).join(" ") || "Voiture";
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

function isOverdue(sale: Sale, totalPaid: number): boolean {
  if (!sale.dueDate || sale.cancelledAt) return false;
  if (saleRemaining(sale, totalPaid) <= 0) return false;
  const today = new Date();
  const todayKey = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  return sale.dueDate.slice(0, 10) < todayKey;
}

function saleDocumentErrorMessage(error: unknown, kind: "invoice" | "contract"): string {
  if (!axios.isAxiosError(error)) {
    return "Une erreur inattendue est survenue pendant la génération du document.";
  }

  const status = error.response?.status;
  if (status === 409) {
    return "Enregistrez d’abord les informations de l’entreprise via « Configurer l’entreprise », puis réessayez.";
  }
  if (status === 404) {
    return "La vente ou le document est introuvable.";
  }
  if (status === 401 || status === 403) {
    return "Votre session administrateur a expiré ou n’a pas les droits requis.";
  }
  if (status != null && status >= 500) {
    const label = kind === "invoice" ? "la facture" : "le contrat";
    return `Le serveur n’a pas généré ${label}. Vérifiez que les migrations de la base ont été appliquées et consultez les journaux du backend.`;
  }

  return getApiErrorMessage(error, "Impossible de générer ou d’afficher le document.");
}

export default function AdminSalePaymentListPage() {
  const { can } = useAuth();
  const canSeePayments = can("PAIEMENTS_CONSULTER");
  const [sales, setSales] = useState<Sale[]>([]);
  const [payments, setPayments] = useState<SalePayment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [documentAction, setDocumentAction] = useState<{ saleId: string; kind: "invoice" | "contract" } | null>(null);
  const [documentError, setDocumentError] = useState("");
  const [preview, setPreview] = useState<{ url: string; name: string } | null>(null);
  const previewDialog = useRef<HTMLDialogElement>(null);

  // Ouvre la fenêtre d'aperçu et libère le PDF quand elle se ferme (ou en quittant la page).
  useEffect(() => {
    if (!preview) return;
    previewDialog.current?.showModal();
    return () => URL.revokeObjectURL(preview.url);
  }, [preview]);

  async function previewSalePdf(saleId: string, kind: "invoice" | "contract") {
    setDocumentAction({ saleId, kind });
    setDocumentError("");
    try {
      const saleDocument = kind === "invoice"
        ? await generateInvoice(saleId)
        : await generateSaleContract(saleId);
      const pdf = kind === "invoice"
        ? await downloadInvoice(saleDocument.id)
        : await downloadSaleDocument(saleDocument.id);
      const pdfUrl = URL.createObjectURL(new Blob([pdf], { type: "application/pdf" }));
      setPreview({ url: pdfUrl, name: saleDocument.name });
    } catch (requestError: unknown) {
      setDocumentError(saleDocumentErrorMessage(requestError, kind));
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
        const [loadedSales, loadedPayments] = await Promise.all([
          getSales(),
          canSeePayments ? getSalePayments() : Promise.resolve([]),
        ]);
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
  }, [reloadKey, canSeePayments]);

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
          {can("PARAMETRES_CONSULTER") && <Link to="/admin/entreprise">Configurer l’entreprise</Link>}
          <DashboardLink />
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
                <th scope="col">Solde et statut</th>
                <th scope="col">Paiements</th>
                <th scope="col">Documents</th>
              </tr>
            </thead>
            <tbody>
              {orderedSales.map((sale) => {
                const salePayments = paymentsBySale.get(sale.id) ?? [];
                const totalPaid = canSeePayments
                  ? salePayments.reduce((total, payment) => total + (payment.montant ?? 0), 0)
                  : sale.sellingPrice - (sale.remainingAmount ?? sale.sellingPrice);
                const remaining = saleRemaining(sale, totalPaid);
                const status = saleStatus(sale, totalPaid);
                const overdue = isOverdue(sale, totalPaid);

                return (
                  <tr key={sale.id} className={overdue ? "admin-sale-overdue" : undefined}>
                    <td>{sale.id}</td>
                    <td>{formatDate(sale.dateOfSale)}</td>
                    <td className="admin-sale-due">
                      {formatDate(sale.dueDate)}
                      {overdue && <span> · En retard</span>}
                    </td>
                    <td>{carName(sale)}</td>
                    <td>
                      {clientName(sale)}
                      <br />
                      <span>{sale.user?.email}</span>
                    </td>
                    <td>{formatAmount(sale.sellingPrice)}</td>
                    <td>{formatAmount(totalPaid)}</td>
                    <td>
                      {sale.cancelledAt ? "—" : formatAmount(remaining)}
                      <br />
                      <strong className={`admin-sale-status admin-sale-status--${status}`}>{SALE_STATUS_LABELS[status]}</strong>
                      {remaining > 0 && !sale.cancelledAt && can("PAIEMENTS_CREER") && (
                        <Link
                          className="admin-sale-pay-link"
                          to={`/admin/paiement?saleId=${encodeURIComponent(sale.id)}`}
                        >
                          Payer
                        </Link>
                      )}
                    </td>
                    <td>
                      {!canSeePayments ? "—" : <details className="admin-sale-payment-details">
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
                                {payment.justificatifUrl && (
                                  <a href={getJustificatifUrl(payment.paymentId)} target="_blank" rel="noreferrer">
                                    Voir le justificatif
                                  </a>
                                )}
                              </article>
                            ))}
                          </div>
                        )}
                      </details>}
                    </td>
                    <td>
                      {!can("DOCUMENTS_CREER") || sale.cancelledAt ? "—" : <div className="admin-sale-document-actions">
                        <button
                          type="button"
                          disabled={documentAction !== null}
                          onClick={() => void previewSalePdf(sale.id, "invoice")}
                        >
                          {documentAction?.saleId === sale.id && documentAction.kind === "invoice"
                            ? "Génération…"
                            : "Facturer"}
                        </button>
                        <button
                          type="button"
                          disabled={documentAction !== null}
                          onClick={() => void previewSalePdf(sale.id, "contract")}
                        >
                          {documentAction?.saleId === sale.id && documentAction.kind === "contract"
                            ? "Génération…"
                            : "Contrat"}
                        </button>
                      </div>}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {preview && (
        <dialog
          ref={previewDialog}
          className="admin-sale-preview"
          aria-labelledby="admin-sale-preview-title"
          onClose={() => setPreview(null)}
        >
          <h2 id="admin-sale-preview-title">Vérifiez le document : {preview.name}</h2>
          <iframe src={preview.url} title={`Aperçu de ${preview.name}`} />
          <div className="admin-sale-preview-actions">
            <button type="button" onClick={() => previewDialog.current?.close()}>Fermer</button>
            <a href={preview.url} download={preview.name}>Télécharger</a>
          </div>
        </dialog>
      )}
    </main>
  );
}
