import { api } from "./apiClient";
import type { Faq } from "../types/Faq";

export async function getFaqs(): Promise<Faq[]> {
  const { data } = await api.get<Faq[]>("/faqs");
  return data;
}

export async function createFaq(question: string, reponse: string): Promise<Faq> {
  const { data } = await api.post<Faq>("/faqs", { question, reponse });
  return data;
}

export async function updateFaq(
  id: string,
  question: string,
  reponse: string
): Promise<Faq> {
  const { data } = await api.put<Faq>(`/faqs/${id}`, {
    question,
    reponse,
  });
  return data;
}

export async function deleteFaq(id: string): Promise<void> {
  await api.delete(`/faqs/${id}`);
}
