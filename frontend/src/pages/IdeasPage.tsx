import { useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import { ideaApi } from '../api/endpoints';
import type { ContentIdea, ContentIdeaInput, IdeaPriority, IdeaStatus, Platform } from '../api/types';
import { IDEA_STATUSES, PLATFORMS } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import {
  Badge,
  Button,
  ConfirmDialog,
  EmptyState,
  ErrorState,
  Field,
  Input,
  Modal,
  Select,
  Spinner,
  Textarea,
} from '../components/ui';
import { formatDate } from '../lib/format';

const STATUS_LABELS: Record<IdeaStatus, string> = {
  IDEA: 'Idea',
  PLANNED: 'Planned',
  RECORDING: 'Recording',
  EDITING: 'Editing',
  READY: 'Ready',
  PUBLISHED: 'Published',
  ARCHIVED: 'Archived',
};

const PRIORITY_TONES: Record<IdeaPriority, 'default' | 'accent' | 'warn'> = {
  LOW: 'default',
  MEDIUM: 'accent',
  HIGH: 'warn',
};

export default function IdeasPage() {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<ContentIdea | null>(null);
  const [deleting, setDeleting] = useState<ContentIdea | null>(null);

  const ideasQuery = useQuery({ queryKey: ['ideas'], queryFn: ideaApi.list });

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['ideas'] });

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: string; status: IdeaStatus }) => ideaApi.updateStatus(id, status),
    onSuccess: invalidate,
    onError: () => toast.error('Could not move the idea'),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => ideaApi.remove(id),
    onSuccess: () => {
      toast.success('Idea deleted');
      setDeleting(null);
      invalidate();
    },
    onError: () => toast.error('Could not delete the idea'),
  });

  if (ideasQuery.isPending) return <Spinner label="Loading ideas" />;
  if (ideasQuery.isError) {
    return <ErrorState message="The idea board could not be loaded." onRetry={() => ideasQuery.refetch()} />;
  }

  const ideas = ideasQuery.data;

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-100">Content idea board</h1>
          <p className="text-sm text-slate-400">Move ideas through your pipeline from spark to published.</p>
        </div>
        <Button onClick={() => setFormOpen(true)}>+ Add idea</Button>
      </div>

      {ideas.length === 0 ? (
        <EmptyState
          title="No ideas yet"
          description="Every video starts somewhere. Capture your next content idea before it slips away."
          action={<Button onClick={() => setFormOpen(true)}>Add your first idea</Button>}
        />
      ) : (
        <div className="flex gap-4 overflow-x-auto pb-2">
          {IDEA_STATUSES.map((status) => {
            const column = ideas.filter((idea) => idea.status === status);
            return (
              <section
                key={status}
                aria-label={`${STATUS_LABELS[status]} column`}
                className="w-64 shrink-0 rounded-xl border border-edge bg-panel/50 p-3"
              >
                <div className="mb-3 flex items-center justify-between px-1">
                  <h2 className="text-sm font-semibold text-slate-200">{STATUS_LABELS[status]}</h2>
                  <span className="text-xs text-slate-500">{column.length}</span>
                </div>
                <div className="flex flex-col gap-2">
                  {column.map((idea) => (
                    <article key={idea.id} className="rounded-lg border border-edge bg-panel p-3">
                      <p className="text-sm font-medium text-slate-100">{idea.title}</p>
                      <div className="mt-2 flex flex-wrap items-center gap-1.5">
                        <Badge tone={PRIORITY_TONES[idea.priority]}>{idea.priority.toLowerCase()}</Badge>
                        {idea.category && <Badge>{idea.category}</Badge>}
                        {idea.demo && <Badge tone="warn">demo</Badge>}
                      </div>
                      {idea.plannedPublishDate && (
                        <p className="mt-2 text-xs text-slate-500">Planned: {formatDate(idea.plannedPublishDate)}</p>
                      )}
                      {idea.notes && <p className="mt-2 line-clamp-2 text-xs text-slate-400">{idea.notes}</p>}
                      <div className="mt-3 flex items-center gap-1">
                        <label className="sr-only" htmlFor={`move-${idea.id}`}>
                          Move {idea.title}
                        </label>
                        <Select
                          id={`move-${idea.id}`}
                          value={idea.status}
                          onChange={(event) =>
                            statusMutation.mutate({ id: idea.id, status: event.target.value as IdeaStatus })
                          }
                          className="!py-1 text-xs"
                        >
                          {IDEA_STATUSES.map((s) => (
                            <option key={s} value={s}>
                              {STATUS_LABELS[s]}
                            </option>
                          ))}
                        </Select>
                        <button
                          onClick={() => setEditing(idea)}
                          aria-label={`Edit ${idea.title}`}
                          className="rounded-md p-1.5 text-xs text-slate-400 hover:bg-panel-2 hover:text-slate-200"
                        >
                          ✎
                        </button>
                        <button
                          onClick={() => setDeleting(idea)}
                          aria-label={`Delete ${idea.title}`}
                          className="rounded-md p-1.5 text-xs text-slate-400 hover:bg-panel-2 hover:text-rose-300"
                        >
                          ✕
                        </button>
                      </div>
                    </article>
                  ))}
                  {column.length === 0 && (
                    <p className="rounded-lg border border-dashed border-edge px-3 py-6 text-center text-xs text-slate-600">
                      Nothing here
                    </p>
                  )}
                </div>
              </section>
            );
          })}
        </div>
      )}

      <Modal title="Add idea" open={formOpen} onClose={() => setFormOpen(false)}>
        <IdeaForm
          onDone={() => {
            setFormOpen(false);
            invalidate();
          }}
          onCancel={() => setFormOpen(false)}
        />
      </Modal>
      <Modal title="Edit idea" open={editing != null} onClose={() => setEditing(null)}>
        {editing && (
          <IdeaForm
            initial={editing}
            onDone={() => {
              setEditing(null);
              invalidate();
            }}
            onCancel={() => setEditing(null)}
          />
        )}
      </Modal>
      <ConfirmDialog
        open={deleting != null}
        title="Delete idea?"
        message={`"${deleting?.title}" will be permanently removed.`}
        onConfirm={() => deleting && deleteMutation.mutate(deleting.id)}
        onCancel={() => setDeleting(null)}
        busy={deleteMutation.isPending}
      />
    </div>
  );
}

function IdeaForm({
  initial,
  onDone,
  onCancel,
}: {
  initial?: ContentIdea;
  onDone: () => void;
  onCancel: () => void;
}) {
  const { user } = useAuth();
  const toast = useToast();
  const [title, setTitle] = useState(initial?.title ?? '');
  const [status, setStatus] = useState<IdeaStatus>(initial?.status ?? 'IDEA');
  const [category, setCategory] = useState(initial?.category ?? '');
  const [targetPlatform, setTargetPlatform] = useState<Platform | ''>(
    initial?.targetPlatform ?? user?.defaultPlatform ?? 'TIKTOK',
  );
  const [priority, setPriority] = useState<IdeaPriority>(initial?.priority ?? 'MEDIUM');
  const [plannedPublishDate, setPlannedPublishDate] = useState(initial?.plannedPublishDate ?? '');
  const [notes, setNotes] = useState(initial?.notes ?? '');
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setFieldErrors({});
    setSubmitting(true);
    const input: ContentIdeaInput = {
      title,
      status,
      category: category || null,
      targetPlatform: targetPlatform || null,
      priority,
      plannedPublishDate: plannedPublishDate || null,
      notes: notes || null,
    };
    try {
      if (initial) {
        await ideaApi.update(initial.id, input);
        toast.success('Idea updated');
      } else {
        await ideaApi.create(input);
        toast.success('Idea added');
      }
      onDone();
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        setFieldErrors(err.fieldErrors);
      } else {
        setError('Something went wrong. Please try again.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      {error && (
        <p role="alert" className="rounded-lg border border-rose-800 bg-rose-950/60 px-3 py-2 text-sm text-rose-300">
          {error}
        </p>
      )}
      <Field label="Title" htmlFor="idea-title" required error={fieldErrors.title}>
        <Input id="idea-title" required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Status" htmlFor="idea-status" error={fieldErrors.status}>
          <Select id="idea-status" value={status} onChange={(e) => setStatus(e.target.value as IdeaStatus)}>
            {IDEA_STATUSES.map((s) => (
              <option key={s} value={s}>
                {STATUS_LABELS[s]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Priority" htmlFor="idea-priority" error={fieldErrors.priority}>
          <Select id="idea-priority" value={priority} onChange={(e) => setPriority(e.target.value as IdeaPriority)}>
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </Select>
        </Field>
        <Field label="Category" htmlFor="idea-category" hint="e.g. Gaming, Tech, Anime" error={fieldErrors.category}>
          <Input id="idea-category" maxLength={60} value={category} onChange={(e) => setCategory(e.target.value)} />
        </Field>
        <Field label="Target platform" htmlFor="idea-platform" error={fieldErrors.targetPlatform}>
          <Select
            id="idea-platform"
            value={targetPlatform}
            onChange={(e) => setTargetPlatform(e.target.value as Platform | '')}
          >
            <option value="">Not decided</option>
            {PLATFORMS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      <Field label="Planned publish date" htmlFor="idea-date" error={fieldErrors.plannedPublishDate}>
        <Input
          id="idea-date"
          type="date"
          value={plannedPublishDate}
          onChange={(e) => setPlannedPublishDate(e.target.value)}
        />
      </Field>
      <Field label="Notes" htmlFor="idea-notes" error={fieldErrors.notes}>
        <Textarea id="idea-notes" maxLength={5000} value={notes} onChange={(e) => setNotes(e.target.value)} />
      </Field>
      <div className="flex justify-end gap-3">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={submitting}>
          Cancel
        </Button>
        <Button type="submit" disabled={submitting}>
          {submitting ? 'Saving…' : initial ? 'Save changes' : 'Add idea'}
        </Button>
      </div>
    </form>
  );
}
