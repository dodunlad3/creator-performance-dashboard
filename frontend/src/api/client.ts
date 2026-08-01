import type { ApiErrorBody, AuthResponse } from './types';

const BASE = (import.meta.env.VITE_API_URL as string | undefined) ?? '';
const REFRESH_KEY = 'cdash.refreshToken';

let accessToken: string | null = null;

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors?: Record<string, string>) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors ?? {};
  }
}

export const tokenStore = {
  setSession(auth: AuthResponse) {
    accessToken = auth.accessToken;
    localStorage.setItem(REFRESH_KEY, auth.refreshToken);
  },
  clear() {
    accessToken = null;
    localStorage.removeItem(REFRESH_KEY);
  },
  refreshToken(): string | null {
    return localStorage.getItem(REFRESH_KEY);
  },
  hasAccessToken(): boolean {
    return accessToken != null;
  },
};

async function parseError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as ApiErrorBody;
    return new ApiError(response.status, body.message ?? response.statusText, body.fieldErrors);
  } catch {
    return new ApiError(response.status, response.statusText || 'Request failed');
  }
}

async function rawRequest(path: string, init: RequestInit): Promise<Response> {
  const headers = new Headers(init.headers);
  if (!headers.has('Content-Type') && init.body) headers.set('Content-Type', 'application/json');
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`);
  return fetch(`${BASE}${path}`, { ...init, headers });
}

/** Exchanges the stored refresh token for a new session. Throws when not possible. */
export async function refreshSession(): Promise<AuthResponse> {
  const refreshToken = tokenStore.refreshToken();
  if (!refreshToken) throw new ApiError(401, 'Not signed in');
  const response = await fetch(`${BASE}/api/v1/auth/refresh`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  });
  if (!response.ok) {
    tokenStore.clear();
    throw await parseError(response);
  }
  const auth = (await response.json()) as AuthResponse;
  tokenStore.setSession(auth);
  return auth;
}

/**
 * JSON request helper with a single transparent retry after refreshing an
 * expired access token.
 */
export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  let response = await rawRequest(path, init);
  if (response.status === 401 && tokenStore.refreshToken()) {
    await refreshSession();
    response = await rawRequest(path, init);
  }
  if (!response.ok) throw await parseError(response);
  if (response.status === 204) return undefined as T;
  const contentType = response.headers.get('Content-Type') ?? '';
  if (contentType.includes('text/csv')) return (await response.text()) as T;
  return (await response.json()) as T;
}

export const http = {
  get: <T>(path: string) => api<T>(path),
  post: <T>(path: string, body?: unknown) =>
    api<T>(path, { method: 'POST', body: body === undefined ? undefined : JSON.stringify(body) }),
  put: <T>(path: string, body: unknown) =>
    api<T>(path, { method: 'PUT', body: JSON.stringify(body) }),
  patch: <T>(path: string, body: unknown) =>
    api<T>(path, { method: 'PATCH', body: JSON.stringify(body) }),
  delete: <T>(path: string) => api<T>(path, { method: 'DELETE' }),
};
