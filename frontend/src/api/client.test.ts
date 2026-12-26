import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { http, setSessionExpiredHandler, tokenStore } from './client';
import type { AuthResponse } from './types';

const session = (n: number) => ({ accessToken: `a${n}`, refreshToken: `r${n}` }) as AuthResponse;
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

/** Server with single-use refresh tokens where only the newest access token is valid. */
function mockServer(refreshStatus = 200) {
  let current = 1;
  let refreshes = 0;
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    if (String(input).endsWith('/auth/refresh')) {
      refreshes++;
      const { refreshToken } = JSON.parse(String(init?.body));
      if (refreshStatus !== 200) return json({ message: 'nope' }, refreshStatus);
      if (refreshToken !== `r${current}`) return json({ message: 'reused' }, 401);
      current++;
      return json(session(current));
    }
    const token = new Headers(init?.headers).get('Authorization');
    return token === `Bearer a${current}` ? json({ ok: true }) : json({ message: 'expired' }, 401);
  });
  return { refreshes: () => refreshes };
}

describe('session refresh', () => {
  const expired = vi.fn();
  beforeEach(() => {
    expired.mockReset();
    setSessionExpiredHandler(expired);
    tokenStore.setSession({ ...session(1), accessToken: 'stale' });
  });
  afterEach(() => {
    vi.restoreAllMocks();
    setSessionExpiredHandler(null);
    tokenStore.clear();
  });

  it('refreshes once when many requests expire together', async () => {
    const server = mockServer();
    const results = await Promise.all(Array.from({ length: 8 }, (_, i) => http.get(`/api/${i}`)));
    expect(results).toHaveLength(8);
    expect(server.refreshes()).toBe(1);
    expect(tokenStore.refreshToken()).toBe('r2');
    expect(expired).not.toHaveBeenCalled();
  });

  it('ends the session when the refresh token is rejected', async () => {
    mockServer(401);
    await expect(http.get('/api/x')).rejects.toMatchObject({ status: 401 });
    expect(tokenStore.refreshToken()).toBeNull();
    expect(expired).toHaveBeenCalledOnce();
  });

  it('keeps the session when the server is temporarily down', async () => {
    mockServer(503);
    await expect(http.get('/api/x')).rejects.toMatchObject({ status: 503 });
    expect(tokenStore.refreshToken()).toBe('r1');
    expect(expired).not.toHaveBeenCalled();
  });
});
