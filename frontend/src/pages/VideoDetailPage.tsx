import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { videoApi } from '../api/endpoints';
import { Badge, Card, ErrorState, Spinner } from '../components/ui';
import { formatDateTime, formatNumber, formatPercent } from '../lib/format';

export default function VideoDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const videoQuery = useQuery({
    queryKey: ['videos', id],
    queryFn: () => videoApi.get(id!),
    enabled: !!id,
  });

  if (videoQuery.isPending) return <Spinner label="Loading video" />;
  if (videoQuery.isError) {
    return (
      <ErrorState
        message="This video could not be loaded. It may have been deleted."
        onRetry={() => navigate('/videos')}
      />
    );
  }

  const video = videoQuery.data;
  const seconds = video.durationSeconds;

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Link to="/videos" className="text-sm text-slate-400 hover:text-indigo-300">
          ← Back to videos
        </Link>
        <div className="mt-2 flex flex-wrap items-center gap-3">
          <h1 className="text-xl font-semibold text-slate-100">{video.title}</h1>
          {video.contentCategory && <Badge tone="accent">{video.contentCategory}</Badge>}
          {video.game && <Badge>{video.game}</Badge>}
          <Badge>{video.platform}</Badge>
          {video.demo && <Badge tone="warn">demo</Badge>}
        </div>
        <p className="mt-1 text-sm text-slate-400">
          Published {formatDateTime(video.publishedAt)}
          {seconds != null && ` · ${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')} long`}
        </p>
        {video.videoUrl && (
          <a
            href={video.videoUrl}
            target="_blank"
            rel="noreferrer"
            className="mt-1 inline-block text-sm text-indigo-300 hover:underline"
          >
            Open on {video.platform.toLowerCase()} ↗
          </a>
        )}
      </div>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <Stat label="Views" value={formatNumber(video.views)} />
        <Stat label="Likes" value={formatNumber(video.likes)} />
        <Stat label="Comments" value={formatNumber(video.comments)} />
        <Stat label="Shares" value={formatNumber(video.shares)} />
        <Stat label="Saves" value={formatNumber(video.saves)} />
        <Stat label="Engagement rate" value={formatPercent(video.engagementRate)} />
        <Stat label="New followers" value={formatNumber(video.newFollowers)} />
        <Stat label="View → follower" value={formatPercent(video.viewToFollowerRate, 2)} />
      </div>

      {(video.caption || video.hashtags.length > 0 || video.notes) && (
        <Card>
          {video.caption && <p className="mb-3 whitespace-pre-wrap text-sm text-slate-300">{video.caption}</p>}
          {video.hashtags.length > 0 && (
            <div className="mb-3 flex flex-wrap gap-1.5">
              {video.hashtags.map((tag) => (
                <Badge key={tag}>#{tag}</Badge>
              ))}
            </div>
          )}
          {video.notes && (
            <div className="border-t border-edge pt-3">
              <p className="mb-1 text-xs uppercase tracking-wide text-slate-500">Notes</p>
              <p className="whitespace-pre-wrap text-sm text-slate-300">{video.notes}</p>
            </div>
          )}
        </Card>
      )}
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <Card className="p-4">
      <p className="text-xs uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-1 text-lg font-semibold text-slate-100">{value}</p>
    </Card>
  );
}
