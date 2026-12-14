import axios, { AxiosError } from 'axios';
import type { ApiError } from './types';

export const TOKEN_KEY = 'food-expiry.token';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '/api',
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

let onUnauthorized: (() => void) | null = null;
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler;
}

api.interceptors.response.use(
  (res) => res,
  (error: AxiosError) => {
    const isAuthCall = error.config?.url?.startsWith('/auth/');
    if (error.response?.status === 401 && !isAuthCall) onUnauthorized?.();
    return Promise.reject(error);
  },
);

/** Turns any axios error into a readable message (plus field errors when validation failed). */
export function toApiError(err: unknown): ApiError {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as Partial<ApiError> | undefined;
    if (data?.message) {
      return { status: err.response!.status, message: data.message, fieldErrors: data.fieldErrors };
    }
    if (!err.response) return { status: 0, message: 'Cannot reach the server. Is the backend running?' };
    return { status: err.response.status, message: `Request failed (${err.response.status})` };
  }
  return { status: 0, message: 'Something went wrong' };
}

export function errorText(err: unknown): string {
  const e = toApiError(err);
  if (e.fieldErrors && Object.keys(e.fieldErrors).length) {
    return Object.entries(e.fieldErrors).map(([f, m]) => `${f}: ${m}`).join('; ');
  }
  return e.message;
}
