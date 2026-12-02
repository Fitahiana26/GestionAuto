import { api } from "./apiClient";
import type { Faq } from "../types/Faq";

export async function getFaqs(): Promise<Faq[]> {
  const { data } = await api.get<Faq[]>("/faqs");
  return data;
}
