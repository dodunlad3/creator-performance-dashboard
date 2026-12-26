import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { livestreamApi } from '../api/endpoints';
import type { Livestream, LivestreamInput } from '../api/types';
import { PLATFORMS } from '../api/types';
import LivestreamForm from '../components/LivestreamForm';
import { useToast } from '../components/Toast';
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
import { useAuth } from '../auth/AuthContext';
import { formatMinutes } from '../lib/calc';
import { formatDate, formatNumber } from '../lib/format';

export default function LivestreamsPage() {
  const { user } = useAuth();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [q, setQ] = useState('');
  const [platform, setPlatform] = useState('');
  const [page, setPage] = useState(0);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<Livestream | null>(null);
  const [deleting, setDeleting] = useState<Livestream | null>(null);

  const listQuery = useQuery({
    queryKey: ['livestreams', { q, platform, page }],
    queryFn: () => livestreamApi.list({ q, platform: platform || undefined, page, size: 10 }),
  });

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['livestreams'] });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => livestreamApi.remove(id),
    onSuccess: () => {
      toast.success('Livestream deleted');
      setDeleting(null);
      invalidate();
    },
    onError: () => toast.error('Could not delete the livestream'),
  });

  const handleCreate = async (input: LivestreamInput) => {
    await livestreamApi.create(input);
    toast.success('Livestream added');
    setFormOpen(false);
    invalidate();
  };

  const handleUpdate = async (input: LivestreamInput) => {
    if (!editing) return;
    await livestreamApi.update(editing.id, input);
    toast.success('Livestream updated');
    setEditing(null);
    invalidate();
  };

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold text-slate-100">Livestreams</h1>
        <Button onClick={() => setFormOpen(true)}>+ Add livestream</Button>
      </div>

      <div className="flex flex-wrap gap-3">
        <div className="w-full sm:w-64">
          <label htmlFor="ls-search" className="sr-only">
            Search livestreams
          </label>
          <Input
            id="ls-search"
            placeholder="Search by title…"
            value={q}
            onChange={(event) => {
              setQ(event.target.value);
              setPage(0);
            }}
          />
        </div>
        <div className="w-40">
          <label htmlFor="ls-platform-filter" className="sr-only">
            Filter by platform
          </label>
          <Select
            id="ls-platform-filter"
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
      </div>

      {listQuery.isPending ? (
        <Spinner label="Loading livestreams" />
      ) : listQuery.isError ? (
        <ErrorState message="Livestreams could not be loaded." onRetry={() => listQuery.refetch()} />
      ) : listQuery.data.totalElements === 0 ? (
        <EmptyState
          title={q || platform ? 'No matching livestreams' : 'No livestreams yet'}
          description={
            q || platform
              ? 'Try a different search or filter.'
              : 'Track your first stream to start building your history.'
          }
          action={
            !q && !platform ? <Button onClick={() => setFormOpen(true)}>Add your first livestream</Button> : undefined
          }
        />
      ) : (
        <>
          <div className="overflow-x-auto rounded-xl border border-edge">
            <table className="w-full min-w-160 text-left text-sm">
              <thead className="bg-panel text-xs uppercase tracking-wide text-slate-400">
                <tr>
                  <th className="px-4 py-3">Stream</th>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Duration</th>
                  <th className="px-4 py-3">Avg / peak viewers</th>
                  <th className="px-4 py-3">New followers</th>
                  <th className="px-4 py-3" aria-label="Actions" />
                </tr>
              </thead>
              <tbody className="divide-y divide-edge">
                {listQuery.data.content.map((stream) => (
                  <tr key={stream.id} className="bg-panel/40 hover:bg-panel-2/60">
                    <td className="max-w-64 px-4 py-3">
                      <Link to={`/livestreams/${stream.id}`} className="font-medium text-slate-200 hover:text-indigo-300">
                        {stream.title}
                      </Link>
                      <div className="mt-1 flex flex-wrap gap-1.5">
                        {stream.category && <Badge tone="accent">{stream.category}</Badge>}
                        {stream.demo && <Badge tone="warn">demo</Badge>}
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate-400">{formatDate(stream.streamDate)}</td>
                    <td className="px-4 py-3 text-slate-400">
                      {stream.durationMinutes != null ? formatMinutes(stream.durationMinutes) : '—'}
                    </td>
                    <td className="px-4 py-3 text-slate-400">
                      {formatNumber(stream.averageViewers)} / {formatNumber(stream.peakViewers)}
                    </td>
                    <td className="px-4 py-3 text-slate-400">{formatNumber(stream.newFollowers)}</td>
                    <td className="px-4 py-3">
                      <div className="flex justify-end gap-2">
                        <Button variant="ghost" onClick={() => setEditing(stream)} aria-label={`Edit ${stream.title}`}>
                          Edit
                        </Button>
                        <Button
                          variant="ghost"
                          onClick={() => setDeleting(stream)}
                          aria-label={`Delete ${stream.title}`}
                        >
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

      <Modal title="Add livestream" open={formOpen} onClose={() => setFormOpen(false)} wide>
        <LivestreamForm
          defaultPlatform={user?.defaultPlatform ?? 'TIKTOK'} timeZone={user?.timeZone}
          onSubmit={handleCreate}
          onCancel={() => setFormOpen(false)}
        />
      </Modal>

      <Modal title="Edit livestream" open={editing != null} onClose={() => setEditing(null)} wide>
        {editing && (
          <LivestreamForm
            initial={editing}
            defaultPlatform={user?.defaultPlatform ?? 'TIKTOK'} timeZone={user?.timeZone}
            onSubmit={handleUpdate}
            onCancel={() => setEditing(null)}
          />
        )}
      </Modal>

      <ConfirmDialog
        open={deleting != null}
        title="Delete livestream?"
        message={`"${deleting?.title}" and its review will be permanently removed. This cannot be undone.`}
        onConfirm={() => deleting && deleteMutation.mutate(deleting.id)}
        onCancel={() => setDeleting(null)}
        busy={deleteMutation.isPending}
      />
    </div>
  );
}
