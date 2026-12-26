import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { analyticsApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import RangePicker from '../components/RangePicker';
import { Badge, Card, ErrorState, Spinner } from '../components/ui';
import { formatMinutes } from '../lib/calc';
import { rangeForPreset } from '../lib/dateRange';
import type { DateRange, RangePreset } from '../lib/dateRange';
import { formatNumber, formatPercent } from '../lib/format';

const tooltipStyle = {
  contentStyle: { background: '#131a2e', border: '1px solid #26304f', borderRadius: 8 },
  labelStyle: { color: '#cbd5e1' },
};

function LowSampleNote() {
  return (
    <p className="mt-3 text-xs text-slate-500">
      Rows marked <Badge tone="warn">few entries</Badge> have too little data for a meaningful
      conclusion — patterns there may be coincidence, not causation.
    </p>
  );
}

export default function AnalyticsPage() {
  const timeZone = useAuth().user?.timeZone;
  const [preset, setPreset] = useState<RangePreset>('90d');
  const [range, setRange] = useState<DateRange>(() => rangeForPreset('90d', timeZone));
  const { from, to } = range;

  const engagement = useQuery({
    queryKey: ['analytics', 'engagement', range],
    queryFn: () => analyticsApi.engagement(from, to),
  });
  const streamViewers = useQuery({
    queryKey: ['analytics', 'stream-viewers', range],
    queryFn: () => analyticsApi.streamViewers(from, to),
  });
  const categories = useQuery({
    queryKey: ['analytics', 'categories', range],
    queryFn: () => analyticsApi.categories(from, to),
  });
  const dayOfWeek = useQuery({
    queryKey: ['analytics', 'day-of-week', range],
    queryFn: () => analyticsApi.dayOfWeek(from, to),
  });
  const postingTimes = useQuery({
    queryKey: ['analytics', 'posting-times', range],
    queryFn: () => analyticsApi.postingTimes(from, to),
  });
  const hashtags = useQuery({
    queryKey: ['analytics', 'hashtags', range],
    queryFn: () => analyticsApi.hashtags(from, to),
  });
  const formats = useQuery({
    queryKey: ['analytics', 'formats', range],
    queryFn: () => analyticsApi.formats(from, to),
  });
  const versus = useQuery({
    queryKey: ['analytics', 'videos-vs-streams', range],
    queryFn: () => analyticsApi.videosVsStreams(from, to),
  });

  const anyError = [engagement, streamViewers, categories, dayOfWeek, postingTimes, hashtags, formats, versus].some(
    (query) => query.isError,
  );

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-100">Analytics</h1>
          <p className="text-sm text-slate-400">
            Where your content performs — and where the data is too thin to say.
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

      {anyError && <ErrorState message="Some analytics could not be loaded. Try refreshing." />}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <h2 className="mb-4 text-sm font-semibold text-slate-200">Engagement rate by date</h2>
          {engagement.isPending ? (
            <Spinner />
          ) : engagement.data && engagement.data.length > 0 ? (
            <ResponsiveContainer width="100%" height={220}>
              <LineChart data={engagement.data}>
                <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                <XAxis dataKey="date" stroke="#64748b" fontSize={11} tickFormatter={(d: string) => d.slice(5)} />
                <YAxis stroke="#64748b" fontSize={11} width={48} tickFormatter={(v: number) => formatPercent(v, 0)} />
                <Tooltip {...tooltipStyle} formatter={(value) => formatPercent(Number(value))} />
                <Line type="monotone" dataKey="value" name="Engagement" stroke="#6d7cff" dot={false} strokeWidth={2} />
              </LineChart>
            </ResponsiveContainer>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No videos in this period.</p>
          )}
        </Card>

        <Card>
          <h2 className="mb-4 text-sm font-semibold text-slate-200">Livestream viewers</h2>
          {streamViewers.isPending ? (
            <Spinner />
          ) : streamViewers.data && streamViewers.data.length > 0 ? (
            <ResponsiveContainer width="100%" height={220}>
              <LineChart data={streamViewers.data}>
                <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                <XAxis dataKey="date" stroke="#64748b" fontSize={11} tickFormatter={(d: string) => d.slice(5)} />
                <YAxis stroke="#64748b" fontSize={11} width={44} />
                <Tooltip {...tooltipStyle} />
                <Legend wrapperStyle={{ fontSize: 12 }} />
                <Line type="monotone" dataKey="averageViewers" name="Average" stroke="#22d3ee" dot={false} strokeWidth={2} />
                <Line type="monotone" dataKey="peakViewers" name="Peak" stroke="#f59e0b" dot={false} strokeWidth={2} />
              </LineChart>
            </ResponsiveContainer>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No livestreams in this period.</p>
          )}
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <h2 className="mb-4 text-sm font-semibold text-slate-200">Videos by day of week</h2>
          {dayOfWeek.isPending ? (
            <Spinner />
          ) : dayOfWeek.data && dayOfWeek.data.length > 0 ? (
            <>
              <ResponsiveContainer width="100%" height={220}>
                <BarChart data={dayOfWeek.data}>
                  <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                  <XAxis dataKey="name" stroke="#64748b" fontSize={11} tickFormatter={(d: string) => d.slice(0, 3)} />
                  <YAxis stroke="#64748b" fontSize={11} width={44} />
                  <Tooltip {...tooltipStyle} />
                  <Bar dataKey="averageViews" name="Avg views" fill="#6d7cff" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
              {dayOfWeek.data.some((g) => g.lowSample) && <LowSampleNote />}
            </>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No videos in this period.</p>
          )}
        </Card>

        <Card>
          <h2 className="mb-4 text-sm font-semibold text-slate-200">Videos by posting hour</h2>
          {postingTimes.isPending ? (
            <Spinner />
          ) : postingTimes.data && postingTimes.data.length > 0 ? (
            <>
              <ResponsiveContainer width="100%" height={220}>
                <BarChart data={[...postingTimes.data].sort((a, b) => a.name.localeCompare(b.name))}>
                  <CartesianGrid stroke="#26304f" strokeDasharray="3 3" />
                  <XAxis dataKey="name" stroke="#64748b" fontSize={11} />
                  <YAxis stroke="#64748b" fontSize={11} width={44} />
                  <Tooltip {...tooltipStyle} />
                  <Bar dataKey="averageViews" name="Avg views" fill="#22d3ee" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
              {postingTimes.data.some((g) => g.lowSample) && <LowSampleNote />}
            </>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No videos in this period.</p>
          )}
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <h2 className="mb-3 text-sm font-semibold text-slate-200">Performance by category & game</h2>
          {categories.isPending ? (
            <Spinner />
          ) : categories.data ? (
            <div className="flex flex-col gap-4">
              <GroupTable title="Video categories" rows={categories.data.videosByCategory} />
              <GroupTable title="Games" rows={categories.data.videosByGame} />
              {categories.data.streamsByCategory.length > 0 && (
                <div>
                  <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Stream categories</p>
                  <table className="w-full text-left text-sm">
                    <thead className="text-xs text-slate-500">
                      <tr>
                        <th className="py-1.5 pr-2 font-medium">Category</th>
                        <th className="py-1.5 pr-2 font-medium">Streams</th>
                        <th className="py-1.5 pr-2 font-medium">Avg viewers</th>
                        <th className="py-1.5 font-medium">Time</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-edge">
                      {categories.data.streamsByCategory.map((row) => (
                        <tr key={row.name}>
                          <td className="py-1.5 pr-2 text-slate-300">
                            {row.name} {row.lowSample && <Badge tone="warn">few entries</Badge>}
                          </td>
                          <td className="py-1.5 pr-2 text-slate-400">{row.count}</td>
                          <td className="py-1.5 pr-2 text-slate-400">{formatNumber(row.averageViewers)}</td>
                          <td className="py-1.5 text-slate-400">{formatMinutes(row.totalMinutes)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
              <LowSampleNote />
            </div>
          ) : null}
        </Card>

        <Card>
          <h2 className="mb-3 text-sm font-semibold text-slate-200">Best-performing hashtags</h2>
          {hashtags.isPending ? (
            <Spinner />
          ) : hashtags.data && hashtags.data.length > 0 ? (
            <>
              <table className="w-full text-left text-sm">
                <thead className="text-xs text-slate-500">
                  <tr>
                    <th className="py-1.5 pr-2 font-medium">Hashtag</th>
                    <th className="py-1.5 pr-2 font-medium">Used</th>
                    <th className="py-1.5 pr-2 font-medium">Avg views</th>
                    <th className="py-1.5 font-medium">Avg engagement</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-edge">
                  {hashtags.data.slice(0, 10).map((row) => (
                    <tr key={row.name}>
                      <td className="py-1.5 pr-2 text-slate-300">
                        {row.name} {row.lowSample && <Badge tone="warn">few entries</Badge>}
                      </td>
                      <td className="py-1.5 pr-2 text-slate-400">{row.count}×</td>
                      <td className="py-1.5 pr-2 text-slate-400">{formatNumber(Math.round(row.averageViews))}</td>
                      <td className="py-1.5 text-slate-400">{formatPercent(row.averageEngagementRate)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <LowSampleNote />
            </>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No hashtags recorded in this period.</p>
          )}
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <h2 className="mb-3 text-sm font-semibold text-slate-200">Content formats</h2>
          {formats.isPending ? (
            <Spinner />
          ) : formats.data && formats.data.length > 0 ? (
            <>
              <table className="w-full text-left text-sm">
                <thead className="text-xs text-slate-500">
                  <tr>
                    <th className="py-1.5 pr-2 font-medium">Format</th>
                    <th className="py-1.5 pr-2 font-medium">Videos</th>
                    <th className="py-1.5 pr-2 font-medium">Avg views</th>
                    <th className="py-1.5 font-medium">Avg engagement</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-edge">
                  {formats.data.map((row) => (
                    <tr key={row.format}>
                      <td className="py-1.5 pr-2 text-slate-300">
                        {row.format} {row.lowSample && <Badge tone="warn">few entries</Badge>}
                      </td>
                      <td className="py-1.5 pr-2 text-slate-400">{row.count}</td>
                      <td className="py-1.5 pr-2 text-slate-400">{formatNumber(Math.round(row.averageViews))}</td>
                      <td className="py-1.5 text-slate-400">{formatPercent(row.averageEngagementRate)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <LowSampleNote />
            </>
          ) : (
            <p className="py-10 text-center text-sm text-slate-500">No videos in this period.</p>
          )}
        </Card>

        <Card>
          <h2 className="mb-3 text-sm font-semibold text-slate-200">Videos vs livestreams</h2>
          {versus.isPending ? (
            <Spinner />
          ) : versus.data ? (
            <div className="grid grid-cols-2 gap-4 text-sm">
              <div className="rounded-lg border border-edge bg-panel-2/50 p-4">
                <p className="mb-2 font-semibold text-indigo-300">Videos</p>
                <dl className="flex flex-col gap-1.5 text-slate-400">
                  <Row k="Published" v={String(versus.data.videoCount)} />
                  <Row k="Total views" v={formatNumber(versus.data.videoViews)} />
                  <Row k="Avg engagement" v={formatPercent(versus.data.videoAverageEngagementRate)} />
                  <Row k="New followers" v={formatNumber(versus.data.videoNewFollowers)} />
                </dl>
              </div>
              <div className="rounded-lg border border-edge bg-panel-2/50 p-4">
                <p className="mb-2 font-semibold text-cyan-300">Livestreams</p>
                <dl className="flex flex-col gap-1.5 text-slate-400">
                  <Row k="Streams" v={String(versus.data.streamCount)} />
                  <Row k="Time live" v={formatMinutes(versus.data.streamMinutes)} />
                  <Row k="Avg viewers" v={formatNumber(versus.data.streamAverageViewers)} />
                  <Row k="New followers" v={formatNumber(versus.data.streamNewFollowers)} />
                </dl>
              </div>
              {versus.data.lowSample && (
                <p className="col-span-2 text-xs text-slate-500">
                  One side has fewer than 3 entries in this period, so this comparison is indicative only.
                </p>
              )}
            </div>
          ) : null}
        </Card>
      </div>
    </div>
  );
}

function Row({ k, v }: { k: string; v: string }) {
  return (
    <div className="flex justify-between">
      <dt>{k}</dt>
      <dd className="text-slate-200">{v}</dd>
    </div>
  );
}

function GroupTable({ title, rows }: { title: string; rows: import('../api/types').GroupPerformance[] }) {
  if (rows.length === 0) return null;
  return (
    <div>
      <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">{title}</p>
      <table className="w-full text-left text-sm">
        <thead className="text-xs text-slate-500">
          <tr>
            <th className="py-1.5 pr-2 font-medium">Name</th>
            <th className="py-1.5 pr-2 font-medium">Videos</th>
            <th className="py-1.5 pr-2 font-medium">Avg views</th>
            <th className="py-1.5 font-medium">Avg engagement</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-edge">
          {rows.map((row) => (
            <tr key={row.name}>
              <td className="py-1.5 pr-2 text-slate-300">
                {row.name} {row.lowSample && <Badge tone="warn">few entries</Badge>}
              </td>
              <td className="py-1.5 pr-2 text-slate-400">{row.count}</td>
              <td className="py-1.5 pr-2 text-slate-400">{formatNumber(Math.round(row.averageViews))}</td>
              <td className="py-1.5 text-slate-400">{formatPercent(row.averageEngagementRate)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
