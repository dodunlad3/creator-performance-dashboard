import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import { dataApi, followerApi, tiktokApi, userApi } from '../api/endpoints';
import type { Platform } from '../api/types';
import { PLATFORMS } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import { Button, Card, ConfirmDialog, Field, Input, Select, Spinner } from '../components/ui';
import { browserTimeZone, todayInZone } from '../lib/dateRange';
import { formatDate, formatNumber } from '../lib/format';

const COMMON_TIMEZONES = [
  'UTC',
  'America/New_York',
  'America/Chicago',
  'America/Denver',
  'America/Los_Angeles',
  'Europe/London',
  'Europe/Berlin',
  'Europe/Paris',
  'Africa/Lagos',
  'Asia/Tokyo',
  'Australia/Sydney',
];

export default function SettingsPage() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const queryClient = useQueryClient();

  const [displayName, setDisplayName] = useState(user?.displayName ?? '');
  const [defaultPlatform, setDefaultPlatform] = useState<Platform>(user?.defaultPlatform ?? 'TIKTOK');
  const [timeZone, setTimeZone] = useState(user?.timeZone ?? 'UTC');
  const [savingProfile, setSavingProfile] = useState(false);

  const [snapshotDate, setSnapshotDate] = useState(todayInZone(user?.timeZone));
  const [followerCount, setFollowerCount] = useState('');
  const [confirmClear, setConfirmClear] = useState(false);
  const [confirmSeed, setConfirmSeed] = useState(false);
  const [confirmDisconnect, setConfirmDisconnect] = useState(false);
  const [searchParams, setSearchParams] = useSearchParams();

  const snapshots = useQuery({ queryKey: ['followers'], queryFn: followerApi.list });
  const tiktokStatus = useQuery({ queryKey: ['tiktok', 'status'], queryFn: tiktokApi.status });

  // TikTok redirects back here with ?tiktok=connected (or denied / error) after the OAuth flow.
  useEffect(() => {
    const outcome = searchParams.get('tiktok');
    if (!outcome) return;
    if (outcome === 'connected') {
      toast.success('TikTok account connected');
      queryClient.invalidateQueries({ queryKey: ['tiktok'] });
    } else if (outcome === 'denied') {
      toast.error('TikTok was not connected because access was declined');
    } else {
      toast.error('TikTok could not be connected. Please try again.');
    }
    setSearchParams({}, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams]);

  const connectTikTok = async () => {
    try {
      const { authorizationUrl } = await tiktokApi.connectUrl();
      window.location.href = authorizationUrl;
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : 'Could not start the TikTok connection');
    }
  };

  const syncTikTok = useMutation({
    mutationFn: tiktokApi.sync,
    onSuccess: (result) => {
      toast.success(
        `Imported ${result.videosCreated} new and updated ${result.videosUpdated} videos` +
          (result.followerCount != null ? ` · ${result.followerCount.toLocaleString()} followers` : ''),
      );
      queryClient.invalidateQueries();
    },
    onError: (err) =>
      toast.error(err instanceof ApiError ? err.message : 'TikTok sync failed'),
  });

  const disconnectTikTok = useMutation({
    mutationFn: tiktokApi.disconnect,
    onSuccess: () => {
      toast.success('TikTok account disconnected');
      setConfirmDisconnect(false);
      queryClient.invalidateQueries({ queryKey: ['tiktok'] });
    },
    onError: () => toast.error('Could not disconnect the TikTok account'),
  });

  const invalidateAll = () => queryClient.invalidateQueries();

  const seedMutation = useMutation({
    mutationFn: dataApi.seedDemo,
    onSuccess: () => {
      toast.success('Demo data loaded');
      setConfirmSeed(false);
      invalidateAll();
    },
    onError: () => toast.error('Could not load demo data'),
  });

  const clearMutation = useMutation({
    mutationFn: dataApi.clearDemo,
    onSuccess: () => {
      toast.success('Demo data removed');
      setConfirmClear(false);
      invalidateAll();
    },
    onError: () => toast.error('Could not remove demo data'),
  });

  const recordSnapshot = useMutation({
    mutationFn: () => followerApi.record({ snapshotDate, followerCount: Number(followerCount) }),
    onSuccess: () => {
      toast.success('Follower count recorded');
      setFollowerCount('');
      queryClient.invalidateQueries({ queryKey: ['followers'] });
      queryClient.invalidateQueries({ queryKey: ['analytics'] });
    },
    onError: () => toast.error('Could not record the follower count'),
  });

  const saveProfile = async (event: FormEvent) => {
    event.preventDefault();
    setSavingProfile(true);
    try {
      const updated = await userApi.updateProfile({ displayName, defaultPlatform, timeZone });
      setUser(updated);
      toast.success('Profile saved');
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : 'Could not save the profile');
    } finally {
      setSavingProfile(false);
    }
  };

  const download = async (kind: 'videos' | 'livestreams') => {
    try {
      const csv = kind === 'videos' ? await dataApi.exportVideos() : await dataApi.exportLivestreams();
      const blob = new Blob([csv], { type: 'text/csv' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `${kind}.csv`;
      link.click();
      URL.revokeObjectURL(url);
      toast.success(`Exported ${kind}.csv`);
    } catch {
      toast.error('Export failed');
    }
  };

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-xl font-semibold text-slate-100">Settings</h1>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-slate-100">Profile</h2>
        <form onSubmit={saveProfile} className="flex max-w-md flex-col gap-4">
          <Field label="Display name" htmlFor="set-name" required>
            <Input id="set-name" required maxLength={100} value={displayName} onChange={(e) => setDisplayName(e.target.value)} />
          </Field>
          <Field label="Default platform" htmlFor="set-platform" hint="Pre-selected when adding new entries.">
            <Select id="set-platform" value={defaultPlatform} onChange={(e) => setDefaultPlatform(e.target.value as Platform)}>
              {PLATFORMS.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </Select>
          </Field>
          <Field
            label="Time zone"
            htmlFor="set-tz"
            hint="Used to bucket analytics by day and posting hour."
          >
            <Select id="set-tz" value={timeZone} onChange={(e) => setTimeZone(e.target.value)}>
              {[...new Set([timeZone, browserTimeZone(), ...COMMON_TIMEZONES])].map((tz) => (
                <option key={tz} value={tz}>
                  {tz}
                </option>
              ))}
            </Select>
          </Field>
          <div>
            <Button type="submit" disabled={savingProfile}>
              {savingProfile ? 'Saving…' : 'Save profile'}
            </Button>
          </div>
        </form>
      </Card>

      <Card>
        <h2 className="mb-1 text-base font-semibold text-slate-100">Connected accounts</h2>
        {tiktokStatus.isPending ? (
          <Spinner />
        ) : !tiktokStatus.data?.configured ? (
          <p className="text-sm text-slate-400">
            TikTok import is available when the server is configured with a TikTok developer app
            (set <code className="text-slate-300">TIKTOK_CLIENT_KEY</code> and{' '}
            <code className="text-slate-300">TIKTOK_CLIENT_SECRET</code>). Until then, entries are
            manual — see the README for setup steps.
          </p>
        ) : tiktokStatus.data.connected ? (
          <div className="flex flex-col gap-3">
            <p className="text-sm text-slate-400">
              Connected as{' '}
              <span className="text-slate-200">
                {tiktokStatus.data.tiktokDisplayName ?? 'TikTok account'}
              </span>
              {tiktokStatus.data.lastSyncAt && (
                <> · last synced {new Date(tiktokStatus.data.lastSyncAt).toLocaleString()}</>
              )}
            </p>
            <p className="text-xs text-slate-500">
              Sync imports your public videos (views, likes, comments, shares) and today's follower
              count. Saves, per-video follower gains and livestream stats stay manual — TikTok's
              API doesn't expose them.
            </p>
            <div className="flex flex-wrap gap-3">
              <Button onClick={() => syncTikTok.mutate()} disabled={syncTikTok.isPending}>
                {syncTikTok.isPending ? 'Syncing…' : 'Sync from TikTok'}
              </Button>
              <Button variant="ghost" onClick={() => setConfirmDisconnect(true)}>
                Disconnect
              </Button>
            </div>
          </div>
        ) : (
          <div className="flex flex-col gap-3">
            <p className="text-sm text-slate-400">
              Connect your TikTok account to auto-import video stats and follower counts via the
              official Display API. You'll be sent to TikTok to authorize read-only access.
            </p>
            <div>
              <Button onClick={connectTikTok}>Connect TikTok</Button>
            </div>
          </div>
        )}
      </Card>

      <Card>
        <h2 className="mb-1 text-base font-semibold text-slate-100">Follower snapshots</h2>
        <p className="mb-4 text-sm text-slate-400">
          Record your follower count regularly — growth charts are built from these snapshots.
        </p>
        <form
          onSubmit={(event) => {
            event.preventDefault();
            if (followerCount !== '') recordSnapshot.mutate();
          }}
          className="mb-4 flex flex-wrap items-end gap-3"
        >
          <Field label="Date" htmlFor="snap-date">
            <Input id="snap-date" type="date" value={snapshotDate} onChange={(e) => setSnapshotDate(e.target.value)} />
          </Field>
          <Field label="Follower count" htmlFor="snap-count">
            <Input
              id="snap-count"
              type="number"
              min={0}
              required
              value={followerCount}
              onChange={(e) => setFollowerCount(e.target.value)}
              placeholder="e.g. 2450"
            />
          </Field>
          <Button type="submit" disabled={recordSnapshot.isPending}>
            {recordSnapshot.isPending ? 'Saving…' : 'Record'}
          </Button>
        </form>
        {snapshots.isPending ? (
          <Spinner />
        ) : snapshots.data && snapshots.data.length > 0 ? (
          <p className="text-sm text-slate-400">
            {snapshots.data.length} snapshots recorded · latest:{' '}
            <span className="text-slate-200">
              {formatNumber(snapshots.data[snapshots.data.length - 1].followerCount)}
            </span>{' '}
            on {formatDate(snapshots.data[snapshots.data.length - 1].snapshotDate)}
          </p>
        ) : (
          <p className="text-sm text-slate-500">No snapshots yet.</p>
        )}
      </Card>

      <Card>
        <h2 className="mb-1 text-base font-semibold text-slate-100">Data export</h2>
        <p className="mb-4 text-sm text-slate-400">Download everything you have tracked as CSV.</p>
        <div className="flex flex-wrap gap-3">
          <Button variant="ghost" onClick={() => download('videos')}>
            Export videos.csv
          </Button>
          <Button variant="ghost" onClick={() => download('livestreams')}>
            Export livestreams.csv
          </Button>
        </div>
      </Card>

      <Card>
        <h2 className="mb-1 text-base font-semibold text-slate-100">Demo data</h2>
        <p className="mb-4 text-sm text-slate-400">
          Load a fictional gaming & tech creator's history to explore every feature. Demo entries are
          tagged and can be removed at any time without touching your real data.
        </p>
        <div className="flex flex-wrap gap-3">
          <Button onClick={() => setConfirmSeed(true)} disabled={seedMutation.isPending}>
            {seedMutation.isPending ? 'Loading…' : 'Load demo data'}
          </Button>
          <Button variant="danger" onClick={() => setConfirmClear(true)} disabled={clearMutation.isPending}>
            Clear demo data
          </Button>
        </div>
      </Card>

      <ConfirmDialog
        open={confirmSeed}
        title="Load demo data?"
        message="This adds ~30 fictional livestreams, videos, ideas and follower snapshots to your account. Any previously loaded demo data is replaced."
        confirmLabel="Load demo data"
        onConfirm={() => seedMutation.mutate()}
        onCancel={() => setConfirmSeed(false)}
        busy={seedMutation.isPending}
      />
      <ConfirmDialog
        open={confirmDisconnect}
        title="Disconnect TikTok?"
        message="The stored TikTok tokens are revoked and deleted. Videos already imported stay in your dashboard."
        confirmLabel="Disconnect"
        onConfirm={() => disconnectTikTok.mutate()}
        onCancel={() => setConfirmDisconnect(false)}
        busy={disconnectTikTok.isPending}
      />
      <ConfirmDialog
        open={confirmClear}
        title="Clear demo data?"
        message="All entries marked as demo will be permanently removed. Your own entries are not affected."
        onConfirm={() => clearMutation.mutate()}
        onCancel={() => setConfirmClear(false)}
        busy={clearMutation.isPending}
      />
    </div>
  );
}
