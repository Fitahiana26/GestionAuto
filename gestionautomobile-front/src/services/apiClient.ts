
import axios from "axios";

const TOKEN_KEY = "accessToken";
const API_BASE_URL = "/api";


let accessToken: string | null = localStorage.getItem(TOKEN_KEY);


export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

export const setAccessToken = (token: string | null): void => {
  accessToken = token;

  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
};

export const getAccessToken = (): string | null => {
  return accessToken;
};



api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }

  return config;
});
