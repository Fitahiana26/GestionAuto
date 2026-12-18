import { api } from "./apiClient";
import type {
  CreateExpenseRequest,
  Expense,
  ExpenseCategoryOption,
  ExpenseImageData,
} from "../types/Expense";

export async function getExpenses(): Promise<Expense[]> {
  const { data } = await api.get<Expense[]>("/expences");
  return data;
}

export async function getExpenseCategories(): Promise<ExpenseCategoryOption[]> {
  const { data } = await api.get<ExpenseCategoryOption[]>("/expense-categories");
  return data;
}

export async function createExpense(request: CreateExpenseRequest): Promise<void> {
  await api.post("/expences", request);
}

export async function getExpenseImage(id: string): Promise<ExpenseImageData> {
  const { data } = await api.get<ExpenseImageData>(`/expences/${id}/image`);
  return data;
}