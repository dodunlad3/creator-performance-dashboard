import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import LoginPage from './LoginPage';

const AUTH_RESPONSE = {
  accessToken: 'access-token',
  refreshToken: 'refresh-token',
  user: {
    id: '00000000-0000-0000-0000-000000000001',
    email: 'dan@example.com',
    displayName: 'Dan',
    defaultPlatform: 'TIKTOK',
    timeZone: 'UTC',
    createdAt: '2026-01-01T00:00:00Z',
  },
};

function renderLogin() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/" element={<p>Dashboard home</p>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('LoginPage', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('submits credentials and redirects to the dashboard', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify(AUTH_RESPONSE), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );

    renderLogin();
    const user = userEvent.setup();
    await user.type(screen.getByLabelText(/email/i), 'dan@example.com');
    await user.type(screen.getByLabelText(/password/i), 'secure-password-1');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(screen.getByText('Dashboard home')).toBeInTheDocument());

    const [url, init] = fetchMock.mock.calls[0]!;
    expect(String(url)).toContain('/api/v1/auth/login');
    expect(JSON.parse(String(init?.body))).toEqual({
      email: 'dan@example.com',
      password: 'secure-password-1',
    });
    expect(localStorage.getItem('cdash.refreshToken')).toBe('refresh-token');
  });

  it('shows the server error message when credentials are wrong', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({ status: 401, error: 'Unauthorized', message: 'Invalid email or password', path: '/api/v1/auth/login' }),
        { status: 401, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    renderLogin();
    const user = userEvent.setup();
    await user.type(screen.getByLabelText(/email/i), 'dan@example.com');
    await user.type(screen.getByLabelText(/password/i), 'wrong-password');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
    // Still on the login page
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument();
  });
});
