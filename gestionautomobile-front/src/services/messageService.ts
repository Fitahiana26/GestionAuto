import type { Message } from "../types/Message";
import { api } from "./apiClient";

const API_URL = "/messages";

// Récupérer tous les messages
export const getMessages = async (): Promise<Message[]> => {
  const { data } = await api.get<Message[]>(API_URL);
  return data;
};

// Envoyer un message
export const sendMessage = async (message: string): Promise<Message> => {
  const { data } = await api.post<Message>(API_URL, {
    message,
  });
  return data;
};