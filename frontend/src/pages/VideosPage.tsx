import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { videoApi } from '../api/endpoints';
import type { Video, VideoInput } from '../api/types';
import { PLATFORMS } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import VideoForm from '../components/VideoForm';
import {
  Badge,
  Button,
  ConfirmDialog,
  EmptyState,
  ErrorState,
  Input,
  Modal,
  PaginationControls,
  Select,
  Spinner,
} from '../components/ui';
import { formatDateTime, formatNumber, formatPercent } from '../lib/format';

const SORT_OPTIONS = [
  { value: 'publishedAt', label: 'Newest first' },
  { value: 'views', label: 'Most views' },
  { value: 'likes', label: 'Most likes' },
  { value: 'title', label: 'Title' },
];

export default function VideosPage() {
  const { user } = useAuth();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [q, setQ] = useState('');
  const [platform, setPlatform] = useState('');
  const [sort, setSort] = useState('publishedAt');
  const [page, setPage] = useState(0);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<Video | null>(null);
  const [deleting, setDeleting] = useState<Video | null>(null);

  const listQuery = useQuery({
    queryKey: ['videos', { q, platform, sort, page }],
    queryFn: () =>
      videoApi.list({
        q,
        platform: platform || undefined,
        sort,
        direction: sort === 'title' ? 'asc' : 'desc',
        page,
        size: 10,
      }),
  });

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['videos'] });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => videoApi.remove(id),
    onSuccess: () => {
      toast.success('Video deleted');
      setDeleting(null);
      invalidate();
    },
    onError: () => toast.error('Could not delete the video'),
  });

  const handleCreate = async (input: VideoInput) => {
    await videoApi.create(input);
    toast.success('Video added');
    setFormOpen(false);
    invalidate();
  };

  const handleUpdate = async (input: VideoInput) => {
    if (!editing) return;
    await videoApi.update(editing.id, input);
    toast.success('Video updated');
    setEditing(null);
    invalidate();
  };

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold text-slate-100">Videos & clips</h1>
        <Button onClick={() => setFormOpen(true)}>+ Add video</Button>
      </div>

      <div className="flex flex-wrap gap-3">
        <div className="w-full sm:w-64">
          <label htmlFor="v-search" className="sr-only">
            Search videos
          </label>
          <Input
            id="v-search"
            placeholder="Search title or caption…"
            value={q}
            onChange={(event) => {
              setQ(event.target.value);
              setPage(0);
            }}
          />
        </div>
        <div className="w-40">
          <label htmlFor="v-platform-filter" className="sr-only">
            Filter by platform
          </label>
          <Select
            id="v-platform-filter"
            value={platform}
            onChange={(event) => {
              setPlatform(event.target.value);
              setPage(0);
            }}
          >
            <option value="">All platforms</option>
            {PLATFORMS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </Select>
        </div>
        <div className="w-44">
          <label htmlFor="v-sort" className="sr-only">
            Sort videos
          </label>
          <Select id="v-sort" value={sort} onChange={(event) => setSort(event.target.value)}>
            {SORT_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </Select>
        </div>
      </div>

      {listQuery.isPending ? (
        <Spinner label="Loading videos" />
      ) : listQuery.isError ? (
        <ErrorState message="Videos could not be loaded." onRetry={() => listQuery.refetch()} />
      ) : listQuery.data.totalElements === 0 ? (
        <EmptyState
          title={q || platform ? 'No matching videos' : 'No videos yet'}
          description={
            q || platform
              ? 'Try a different search or filter.'
              : 'Add your first video or clip to start tracking performance.'
          }
          action={!q && !platform ? <Button onClick={() => setFormOpen(true)}>Add your first video</Button> : undefined}
        />
      ) : (
        <>
          <div className="overflow-x-auto rounded-xl border border-edge">
            <table className="w-full min-w-160 text-left text-sm">
              <thead className="bg-panel text-xs uppercase tracking-wide text-slate-400">
                <tr>
                  <th className="px-4 py-3">Video</th>
                  <th className="px-4 py-3">Published</th>
                  <th className="px-4 py-3">Views</th>
                  <th className="px-4 py-3">Engagement</th>
                  <th className="px-4 py-3">New followers</th>
                  <th className="px-4 py-3" aria-label="Actions" />
                </tr>
              </thead>
              <tbody className="divide-y divide-edge">
                {listQuery.data.content.map((video) => (
                  <tr key={video.id} className="bg-panel/40 hover:bg-panel-2/60">
                    <td className="max-w-64 px-4 py-3">
                      <Link to={`/videos/${video.id}`} className="font-medium text-slate-200 hover:text-indigo-300">
                        {video.title}
                      </Link>
                      <div className="mt-1 flex flex-wrap gap-1.5">
                        {video.contentCategory && <Badge tone="accent">{video.contentCategory}</Badge>}
                        {video.game && <Badge>{video.game}</Badge>}
                        {video.demo && <Badge tone="warn">demo</Badge>}
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate-400">{formatDateTime(video.publishedAt)}</td>
                    <td className="px-4 py-3 text-slate-400">{formatNumber(video.views)}</td>
                    <td className="px-4 py-3 text-slate-400">{formatPercent(video.engagementRate)}</td>
                    <td className="px-4 py-3 text-slate-400">{formatNumber(video.newFollowers)}</td>
                    <td className="px-4 py-3">
                      <div className="flex justify-end gap-2">
                        <Button variant="ghost" onClick={() => setEditing(video)} aria-label={`Edit ${video.title}`}>
                          Edit
                        </Button>
                        <Button variant="ghost" onClick={() => setDeleting(video)} aria-label={`Delete ${video.title}`}>
                          Delete
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationControls page={page} totalPages={listQuery.data.totalPages} onPage={setPage} />
        </>
      )}

      <Modal title="Add video" open={formOpen} onClose={() => setFormOpen(false)} wide>
        <VideoForm
          defaultPlatform={user?.defaultPlatform ?? 'TIKTOK'} timeZone={user?.timeZone}
          onSubmit={handleCreate}
          onCancel={() => setFormOpen(false)}
        />
      </Modal>

      <Modal title="Edit video" open={editing != null} onClose={() => setEditing(null)} wide>
        {editing && (
          <VideoForm
            initial={editing}
            defaultPlatform={user?.defaultPlatform ?? 'TIKTOK'} timeZone={user?.timeZone}
            onSubmit={handleUpdate}
            onCancel={() => setEditing(null)}
          />
        )}
      </Modal>

      <ConfirmDialog
        open={deleting != null}
        title="Delete video?"
        message={`"${deleting?.title}" will be permanently removed. This cannot be undone.`}
        onConfirm={() => deleting && deleteMutation.mutate(deleting.id)}
        onCancel={() => setDeleting(null)}
        busy={deleteMutation.isPending}
      />
    </div>
  );
}
