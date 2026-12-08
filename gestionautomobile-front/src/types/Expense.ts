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
  noticed: string | null;
  car: Car | null;
  expenseCategory: ExpenseCategoryOption | null;
}

export interface CreateExpenseRequest {
  amount: number;
  expenceDate: string;
  description: string;
  noticed: string | null;
  idCar: string | null;
  idExpenseCategory: string;
}
