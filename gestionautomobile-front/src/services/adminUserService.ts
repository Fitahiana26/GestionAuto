import type { ActivityPage, AdminUser, AdminUserPayload, PermissionCatalog } from "../types/Permission";
import { api } from "./apiClient";

const userUrl = (id: string) => `/admin/users/${encodeURIComponent(id)}`;

export async function getPermissionCatalog(): Promise<PermissionCatalog> {
  const { data } = await api.get<PermissionCatalog>("/admin/permissions");
  return data;
}

export async function getAdminUsers(): Promise<AdminUser[]> {
  const { data } = await api.get<AdminUser[]>("/admin/users");
  return data;
}

export async function getAdminUser(id: string): Promise<AdminUser> {
  const { data } = await api.get<AdminUser>(userUrl(id));
  return data;
}

export async function createAdminUser(payload: AdminUserPayload): Promise<AdminUser> {
  const { data } = await api.post<AdminUser>("/admin/users", payload);
  return data;
}

export async function updateAdminUser(id: string, payload: AdminUserPayload): Promise<AdminUser> {
  const { data } = await api.put<AdminUser>(userUrl(id), payload);
  return data;
}

export async function setAdminUserActive(id: string, actif: boolean): Promise<AdminUser> {
  const { data } = await api.put<AdminUser>(`${userUrl(id)}/statut`, { actif });
  return data;
}

export async function resetAdminUserPassword(id: string, password: string): Promise<void> {
  await api.put(`${userUrl(id)}/mot-de-passe`, { password });
}

export async function getActivities(userId: string, page: number): Promise<ActivityPage> {
  const { data } = await api.get<ActivityPage>("/admin/activities", {
    params: { userId: userId || undefined, page },
  });
  return data;
}
