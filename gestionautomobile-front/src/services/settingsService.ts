
import { api } from "./apiClient";
import type {
    SettingsEndpoint,
} from "../types/Settings";

/**
 * Récupérer la liste des éléments
 */
export async function getSettings<T>(
    endpoint: SettingsEndpoint
): Promise<T[]> {
    const { data } = await api.get<T[]>(`/${endpoint}`);
    return data;
}

/**
 * Récupérer un élément par son identifiant
 */
export async function getSettingById<T>(
    endpoint: SettingsEndpoint,
    id: string
): Promise<T> {
    const { data } = await api.get<T>(`/${endpoint}/${id}`);
    return data;
}

/**
 * Ajouter un élément
 */
export async function createSetting<T>(
    endpoint: SettingsEndpoint,
    payload: object
): Promise<T> {
    const { data } = await api.post<T>(`/${endpoint}`, payload);
    return data;
}

/**
 * Modifier un élément
 */
export async function updateSetting<T>(
    endpoint: SettingsEndpoint,
    id: string,
    payload: object
): Promise<T> {
    const { data } = await api.put<T>(`/${endpoint}/${id}`, payload);
    return data;
}

/**
 * Supprimer un élément
 */
export async function deleteSetting(
    endpoint: SettingsEndpoint,
    id: string
): Promise<void> {
    await api.delete(`/${endpoint}/${id}`);
}
