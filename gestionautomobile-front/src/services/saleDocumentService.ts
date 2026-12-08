import type { SaleDocument } from "../types/Document";
import { api } from "./apiClient";

export async function generateInvoice(saleId: string): Promise<SaleDocument> {
  const { data } = await api.post<SaleDocument>(
    `/invoices/generate/${encodeURIComponent(saleId)}`,
  );
  return data;
}

export async function generateSaleContract(saleId: string): Promise<SaleDocument> {
  const { data } = await api.post<SaleDocument>(
    `/contracts/generate/${encodeURIComponent(saleId)}`,
  );
  return data;
}

export async function downloadInvoice(invoiceId: string): Promise<Blob> {
  const { data } = await api.get<Blob>(
    `/invoices/${encodeURIComponent(invoiceId)}/download`,
    { responseType: "blob" },
  );
  return data;
}

export async function downloadSaleDocument(documentId: string): Promise<Blob> {
  const { data } = await api.get<Blob>(
    `/documents/${encodeURIComponent(documentId)}/download`,
    { responseType: "blob" },
  );
  return data;
}
