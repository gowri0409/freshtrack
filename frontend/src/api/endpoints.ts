import { api } from './client';
import type {
  AuthConfig, AuthResponse, Category, DashboardSummary, FoodItem, FoodItemRequest,
  NotificationEntry, NotificationRunResult, Report, User, ExpiryStatus,
} from './types';

export const authApi = {
  login: (email: string, password: string) =>
    api.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),
  register: (data: { name: string; email: string; password: string; phone?: string }) =>
    api.post<AuthResponse>('/auth/register', data).then((r) => r.data),
  google: (credential: string) => api.post<AuthResponse>('/auth/google', { credential }).then((r) => r.data),
  config: () => api.get<AuthConfig>('/auth/config').then((r) => r.data),
};

export const userApi = {
  me: () => api.get<User>('/users/me').then((r) => r.data),
  update: (data: Omit<User, 'id' | 'email' | 'hasPassword'>) => api.put<User>('/users/me', data).then((r) => r.data),
  changePassword: (currentPassword: string | null, newPassword: string) =>
    api.put('/users/me/password', { currentPassword, newPassword }),
  deleteAccount: () => api.delete('/users/me'),
};

export const categoryApi = {
  list: () => api.get<Category[]>('/categories').then((r) => r.data),
  create: (name: string) => api.post<Category>('/categories', { name }).then((r) => r.data),
  rename: (id: number, name: string) => api.put<Category>(`/categories/${id}`, { name }).then((r) => r.data),
  remove: (id: number) => api.delete(`/categories/${id}`),
};

export interface FoodQuery {
  disposition?: 'ACTIVE' | 'CONSUMED' | 'WASTED' | 'ALL';
  status?: ExpiryStatus;
  categoryId?: number;
  q?: string;
}

export const foodApi = {
  list: (params: FoodQuery = {}) => api.get<FoodItem[]>('/foods', { params }).then((r) => r.data),
  create: (data: FoodItemRequest) => api.post<FoodItem>('/foods', data).then((r) => r.data),
  update: (id: number, data: FoodItemRequest) => api.put<FoodItem>(`/foods/${id}`, data).then((r) => r.data),
  remove: (id: number) => api.delete(`/foods/${id}`),
  consume: (id: number) => api.patch<FoodItem>(`/foods/${id}/consume`).then((r) => r.data),
  waste: (id: number) => api.patch<FoodItem>(`/foods/${id}/waste`).then((r) => r.data),
  restore: (id: number) => api.patch<FoodItem>(`/foods/${id}/restore`).then((r) => r.data),
};

export const dashboardApi = {
  summary: () => api.get<DashboardSummary>('/dashboard/summary').then((r) => r.data),
};

export const reportApi = {
  get: (months = 6) => api.get<Report>('/reports', { params: { months } }).then((r) => r.data),
};

export const notificationApi = {
  history: () => api.get<NotificationEntry[]>('/notifications').then((r) => r.data),
  channels: () =>
    api.get<{ emailConfigured: boolean }>('/notifications/channels').then((r) => r.data),
  checkNow: () => api.post<NotificationRunResult>('/notifications/check').then((r) => r.data),
};
