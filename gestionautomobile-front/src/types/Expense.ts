import type { Car } from "./Car";

export interface ExpenseCategoryOption {
  id: string;
  nameCategory: string | null;
}

export interface Expense {
  id: string;
  amount: number | null;
  expenceDate: string | null;
  description: string | null;
  hasImage?: boolean;
  car: Car | null;
  expenseCategory: ExpenseCategoryOption | null;
}

export interface CreateExpenseRequest {
  amount: number;
  expenceDate: string;
  description: string;
  idCar: string | null;
  idExpenseCategory: string;
  imageBase64: string | null;
  imageType: string | null;
}

export interface ExpenseImageData {
  imageType: string;
  imageBase64: string;
}