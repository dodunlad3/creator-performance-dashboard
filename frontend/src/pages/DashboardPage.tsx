import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { analyticsApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import RangePicker from '../components/RangePicker';
import { Badge, Card, EmptyState, ErrorState, KpiCard, Spinner } from '../components/ui';
import { formatMinutes } from '../lib/calc';
import { rangeForPreset } from '../lib/dateRange';
import type { DateRange, RangePreset } from '../lib/dateRange';
import { formatDate, formatNumber, formatPercent, percentChange } from '../lib/format';

export default function DashboardPage() {
  const timeZone = useAuth().user?.timeZone;
  const [preset, setPreset] = useState<RangePreset>('30d');
  const [range, setRange] = useState<DateRange>(() => rangeForPreset('30d', timeZone));

  const summaryQuery = useQuery({
    queryKey: ['analytics', 'summary', range],
    queryFn: () => analyticsApi.summary(range.from, range.to),
  });
  const followersQuery = useQuery({
    queryKey: ['analytics', 'followers', range],
    queryFn: () => analyticsApi.followers(range.from, range.to),
  });
  const viewsQuery = useQuery({
    queryKey: ['analytics', 'views', range],
    queryFn: () => analyticsApi.views(range.from, range.to),
  });

  if (summaryQuery.isPending) return <Spinner label="Loading dashboard" />;
  if (summaryQuery.isError) {
    return (
      <ErrorState
        message="The dashboard could not be loaded."
        onRetry={() => summaryQuery.refetch()}
      />
    );
  }

  const summary = summaryQuery.data;
  const { current, previous } = summary;
  const hasAnyData =
    current.totalVideosPosted > 0 || current.totalLivestreams > 0 || summary.totalFollowers != null;

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-100">Dashboard</h1>
          <p className="text-sm text-slate-400">
            {formatDate(range.from)} – {formatDate(range.to)}
          </p>
        </div>
        <RangePicker timeZone={timeZone}
          preset={preset}
          range={range}
          onChange={(nextPreset, nextRange) => {
            setPreset(nextPreset);
            setRange(nextRange);
          }}
        />
      </div>

      {!hasAnyData ? (
        <EmptyState
          title="No data yet"
          description="Add your first livestream or video, or load demo data from Settings to explore the dashboard."
          action={
            <Link to="/settings" className="text-sm text-indigo-300 hover:underline">
              Go to Settings →
            </Link>
          }
        />
      ) : (
        <>
          <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
            <KpiCard
              label="Total followers"
              value={formatNumber(summary.totalFollowers)}
              hint={`${current.followerChange >= 0 ? '+' : ''}${formatNumber(current.followerChange)} this period`}
            />
            <KpiCard
              label="Video views"
              value={formatNumber(current.totalVideoViews)}
              change={percentChange(current.totalVideoViews, previous.totalVideoViews)}
            />
            <KpiCard
              label="Videos posted"
              value={String(current.totalVideosPosted)}
              change={percentChange(current.totalVideosPosted, previous.totalVideosPosted)}
            />
            <KpiCard
              label="Livestreams"
              value={String(current.totalLivestreams)}
              change={percentChange(current.totalLivestreams, previous.totalLivestreams)}
            />
            <KpiCard
              label="Streaming time"
              value={formatMinutes(current.totalStreamingMinutes)}
              change={percentChange(current.totalStreamingMinutes, previous.totalStreamingMinutes)}
            />
            <KpiCard
              label="Avg live viewers"
              value={formatNumber(Math.round(current.averageLiveViewers))}
              change={percentChange(current.averageLiveViewers, previous.averageLiveViewers)}
            />
            <KpiCard label="Peak live viewers" value={formatNumber(current.peakLiveViewers)} />
            <KpiCard
              label="Avg engagement"
              value={formatPercent(current.averageEngagementRate)}
              change={percentChange(current.averageEngagementRate, previous.averageEngagementRate)}
            />
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            <Card>
              <h2 className="mb-4 text-sm font-semibold text-slate-200">Follower growth</h2>
              {followersQuery.data && followersQuery.data.length > 0 ? (
                <ResponsiveContainer width="100%" height={220}>
                  <AreaChart data={followersQuery.data}>
                    <defs>
                      <linearGradient id="followers" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#6d7cff" stopOpacity={0.5} />
                        <stop offset="100%" stopColor="#6d7cff" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                    <XAxis dataKey="date" stroke="#64748b" fontSize={11} tickFormatter={(d: string) => d.slice(5)} />
                    <YAxis stroke="#64748b" fontSize={11} width={44} />
                    <Tooltip
                      contentStyle={{ background: '#131a2e', border: '1px solid #26304f', borderRadius: 8 }}
                      labelStyle={{ color: '#cbd5e1' }}
                    />
                    <Area type="monotone" dataKey="value" name="Followers" stroke="#6d7cff" fill="url(#followers)" />
                  </AreaChart>
                </ResponsiveContainer>
              ) : (
                <p className="py-10 text-center text-sm text-slate-500">
                  Record follower counts in Settings to see growth here.
                </p>
              )}
            </Card>
            <Card>
              <h2 className="mb-4 text-sm font-semibold text-slate-200">Views by publish date</h2>
              {viewsQuery.data && viewsQuery.data.length > 0 ? (
                <ResponsiveContainer width="100%" height={220}>
                  <AreaChart data={viewsQuery.data}>
                    <defs>
                      <linearGradient id="views" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#22d3ee" stopOpacity={0.5} />
                        <stop offset="100%" stopColor="#22d3ee" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                    <XAxis dataKey="date" stroke="#64748b" fontSize={11} tickFormatter={(d: string) => d.slice(5)} />
                    <YAxis stroke="#64748b" fontSize={11} width={44} />
                    <Tooltip
                      contentStyle={{ background: '#131a2e', border: '1px solid #26304f', borderRadius: 8 }}
                      labelStyle={{ color: '#cbd5e1' }}
                    />
                    <Area type="monotone" dataKey="value" name="Views" stroke="#22d3ee" fill="url(#views)" />
                  </AreaChart>
                </ResponsiveContainer>
              ) : (
                <p className="py-10 text-center text-sm text-slate-500">
                  No videos published in this period.
                </p>
              )}
            </Card>
          </div>

          <div className="grid gap-4 lg:grid-cols-3">
            <Card>
              <h2 className="mb-3 text-sm font-semibold text-slate-200">Best video</h2>
              {summary.bestVideo ? (
                <Link to={`/videos/${summary.bestVideo.id}`} className="block rounded-lg p-2 hover:bg-panel-2">
                  <p className="font-medium text-slate-100">{summary.bestVideo.title}</p>
                  <p className="mt-1 text-sm text-slate-400">
                    {formatNumber(summary.bestVideo.views)} views ·{' '}
                    {formatPercent(summary.bestVideo.engagementRate)} engagement
                  </p>
                </Link>
              ) : (
                <p className="text-sm text-slate-500">No videos with views in this period.</p>
              )}
            </Card>
            <Card>
              <h2 className="mb-3 text-sm font-semibold text-slate-200">Best livestream</h2>
              {summary.bestLivestream ? (
                <Link
                  to={`/livestreams/${summary.bestLivestream.id}`}
                  className="block rounded-lg p-2 hover:bg-panel-2"
                >
                  <p className="font-medium text-slate-100">{summary.bestLivestream.title}</p>
                  <p className="mt-1 text-sm text-slate-400">
                    {formatNumber(summary.bestLivestream.peakViewers)} peak viewers ·{' '}
                    {formatDate(summary.bestLivestream.streamDate)}
                  </p>
                </Link>
              ) : (
                <p className="text-sm text-slate-500">No livestreams in this period.</p>
              )}
            </Card>
            <Card>
              <h2 className="mb-3 text-sm font-semibold text-slate-200">Recent activity</h2>
              {summary.recentActivity.length === 0 ? (
                <p className="text-sm text-slate-500">Nothing recorded in this period.</p>
              ) : (
                <ul className="flex flex-col gap-2">
                  {summary.recentActivity.slice(0, 6).map((item) => (
                    <li key={`${item.type}-${item.id}`} className="flex items-center gap-2 text-sm">
                      <Badge tone={item.type === 'VIDEO' ? 'accent' : 'default'}>
                        {item.type === 'VIDEO' ? 'Video' : 'Live'}
                      </Badge>
                      <Link
                        to={item.type === 'VIDEO' ? `/videos/${item.id}` : `/livestreams/${item.id}`}
                        className="truncate text-slate-300 hover:text-indigo-300"
                      >
                        {item.title}
                      </Link>
                      <span className="ml-auto shrink-0 text-xs text-slate-500">
                        {formatDate(item.date)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
