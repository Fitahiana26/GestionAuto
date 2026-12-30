import { api } from "./apiClient";

export interface MediaItem {
  id: string;
  /** Lien de la vidéo, généralement encodé en Base64 par le backend. */
  url: string | null;
  date: string | null;
  description: string | null;
}

export async function getMedias(): Promise<MediaItem[]> {
  const { data } = await api.get<MediaItem[]>("/medias");
  return data;
}

export async function deleteMedia(id: string): Promise<void> {
  await api.delete(`/medias/${encodeURIComponent(id)}`);
}
