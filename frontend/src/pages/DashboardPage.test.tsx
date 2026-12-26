import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { afterEach, describe, expect, it, vi } from 'vitest';
import DashboardPage from './DashboardPage';

vi.mock('../auth/AuthContext', () => ({ useAuth: () => ({ user: { timeZone: 'UTC' } }) }));

const SUMMARY = {
  totalFollowers: 2450,
  current: {
    totalVideoViews: 152000,
    totalVideosPosted: 12,
    totalLivestreams: 6,
    totalStreamingMinutes: 930,
    averageLiveViewers: 42.5,
    peakLiveViewers: 180,
    averageEngagementRate: 0.087,
    followerChange: 310,
  },
  previous: {
    totalVideoViews: 100000,
    totalVideosPosted: 10,
    totalLivestreams: 5,
    totalStreamingMinutes: 800,
    averageLiveViewers: 35,
    peakLiveViewers: 120,
    averageEngagementRate: 0.075,
    followerChange: 150,
  },
  bestVideo: {
    id: '00000000-0000-0000-0000-000000000010',
    title: 'This Brawlhalla combo broke my opponent',
    views: 24000,
    engagementRate: 0.11,
  },
  bestLivestream: {
    id: '00000000-0000-0000-0000-000000000020',
    title: 'Brawlhalla tournament practice',
    peakViewers: 180,
    streamDate: '2026-07-12',
  },
  recentActivity: [
    {
      type: 'VIDEO',
      id: '00000000-0000-0000-0000-000000000010',
      title: 'This Brawlhalla combo broke my opponent',
      date: '2026-07-28',
    },
    {
      type: 'LIVESTREAM',
      id: '00000000-0000-0000-0000-000000000020',
      title: 'Brawlhalla tournament practice',
      date: '2026-07-12',
    },
  ],
};

function mockFetchByUrl() {
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
    const url = String(input);
    const body = url.includes('/analytics/summary') ? SUMMARY : [];
    return new Response(JSON.stringify(body), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    });
  });
}

describe('DashboardPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders KPI cards, best content and recent activity from the API', async () => {
    mockFetchByUrl();
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <DashboardPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    // KPI values
    expect(await screen.findByText('2,450')).toBeInTheDocument();
    expect(screen.getByText('152.0K')).toBeInTheDocument();
    expect(screen.getByText('12')).toBeInTheDocument();
    expect(screen.getByText('15h 30m')).toBeInTheDocument();
    expect(screen.getByText('8.7%')).toBeInTheDocument();

    // Previous-period comparison is shown
    expect(screen.getByText(/52\.0% vs previous period/)).toBeInTheDocument();

    // Best content and activity
    expect(screen.getAllByText('This Brawlhalla combo broke my opponent').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Brawlhalla tournament practice').length).toBeGreaterThan(0);
  });

  it('shows an empty state when there is no data', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      const body = url.includes('/analytics/summary')
        ? {
            totalFollowers: null,
            current: { ...SUMMARY.current, totalVideoViews: 0, totalVideosPosted: 0, totalLivestreams: 0 },
            previous: SUMMARY.previous,
            bestVideo: null,
            bestLivestream: null,
            recentActivity: [],
          }
        : [];
      return new Response(JSON.stringify(body), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      });
    });

    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <DashboardPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('No data yet')).toBeInTheDocument();
  });
});
