import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router-dom';
import type { FormEvent } from 'react';
import { ApiError } from '../api/client';
import { livestreamApi, reviewApi } from '../api/endpoints';
import type { StreamReviewInput } from '../api/types';
import { useToast } from '../components/Toast';
import { Badge, Button, Card, ErrorState, Field, Select, Spinner, Textarea } from '../components/ui';
import { formatMinutes } from '../lib/calc';
import { formatCurrency, formatDate, formatNumber } from '../lib/format';

const EMPTY_REVIEW: StreamReviewInput = {
  wentWell: '',
  wentPoorly: '',
  memorableMoments: '',
  clipTimestamps: '',
  technicalIssues: '',
  nextStreamIdeas: '',
  rating: null,
};

export default function LivestreamDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();

  const streamQuery = useQuery({
    queryKey: ['livestreams', id],
    queryFn: () => livestreamApi.get(id!),
    enabled: !!id,
  });

  const reviewQuery = useQuery({
    queryKey: ['reviews', id],
    queryFn: () => reviewApi.get(id!),
    enabled: !!id,
    retry: (failureCount, error) =>
      !(error instanceof ApiError && error.status === 404) && failureCount < 2,
  });

  const [review, setReview] = useState<StreamReviewInput>(EMPTY_REVIEW);

  useEffect(() => {
    if (reviewQuery.data) {
      const { wentWell, wentPoorly, memorableMoments, clipTimestamps, technicalIssues, nextStreamIdeas, rating } =
        reviewQuery.data;
      setReview({
        wentWell: wentWell ?? '',
        wentPoorly: wentPoorly ?? '',
        memorableMoments: memorableMoments ?? '',
        clipTimestamps: clipTimestamps ?? '',
        technicalIssues: technicalIssues ?? '',
        nextStreamIdeas: nextStreamIdeas ?? '',
        rating,
      });
    }
  }, [reviewQuery.data]);

  const saveReview = useMutation({
    mutationFn: (input: StreamReviewInput) => reviewApi.upsert(id!, input),
    onSuccess: () => {
      toast.success('Review saved');
      queryClient.invalidateQueries({ queryKey: ['reviews', id] });
    },
    onError: () => toast.error('Could not save the review'),
  });

  if (streamQuery.isPending) return <Spinner label="Loading livestream" />;
  if (streamQuery.isError) {
    return (
      <ErrorState
        message="This livestream could not be loaded. It may have been deleted."
        onRetry={() => navigate('/livestreams')}
      />
    );
  }

  const stream = streamQuery.data;
  const reviewMissing = reviewQuery.isError;

  const submitReview = (event: FormEvent) => {
    event.preventDefault();
    saveReview.mutate({
      wentWell: review.wentWell || null,
      wentPoorly: review.wentPoorly || null,
      memorableMoments: review.memorableMoments || null,
      clipTimestamps: review.clipTimestamps || null,
      technicalIssues: review.technicalIssues || null,
      nextStreamIdeas: review.nextStreamIdeas || null,
      rating: review.rating,
    });
  };

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Link to="/livestreams" className="text-sm text-slate-400 hover:text-indigo-300">
          ← Back to livestreams
        </Link>
        <div className="mt-2 flex flex-wrap items-center gap-3">
          <h1 className="text-xl font-semibold text-slate-100">{stream.title}</h1>
          {stream.category && <Badge tone="accent">{stream.category}</Badge>}
          <Badge>{stream.platform}</Badge>
          {stream.demo && <Badge tone="warn">demo</Badge>}
        </div>
        <p className="mt-1 text-sm text-slate-400">
          {formatDate(stream.streamDate)}
          {stream.startTime && ` · ${stream.startTime.slice(0, 5)}–${stream.endTime?.slice(0, 5) ?? '?'}`}
          {stream.durationMinutes != null && ` · ${formatMinutes(stream.durationMinutes)}`}
        </p>
      </div>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-5">
        <Stat label="Avg viewers" value={formatNumber(stream.averageViewers)} />
        <Stat label="Peak viewers" value={formatNumber(stream.peakViewers)} />
        <Stat label="New followers" value={formatNumber(stream.newFollowers)} />
        <Stat label="Likes" value={formatNumber(stream.likes)} />
        <Stat label="Gifts / revenue" value={formatCurrency(stream.giftsRevenue)} />
      </div>

      {(stream.notes || stream.tags.length > 0) && (
        <Card>
          {stream.tags.length > 0 && (
            <div className="mb-3 flex flex-wrap gap-1.5">
              {stream.tags.map((tag) => (
                <Badge key={tag}>#{tag}</Badge>
              ))}
            </div>
          )}
          {stream.notes && <p className="whitespace-pre-wrap text-sm text-slate-300">{stream.notes}</p>}
        </Card>
      )}

      <Card>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-100">Post-stream review</h2>
          {reviewQuery.data && (
            <p className="text-xs text-slate-500">Last saved {formatDate(reviewQuery.data.updatedAt)}</p>
          )}
        </div>
        {reviewQuery.isPending ? (
          <Spinner label="Loading review" />
        ) : (
          <form onSubmit={submitReview} className="flex flex-col gap-4">
            {reviewMissing && (
              <p className="rounded-lg border border-edge bg-panel-2 px-3 py-2 text-sm text-slate-400">
                No review yet — capture your thoughts while the stream is fresh.
              </p>
            )}
            <div className="grid gap-4 md:grid-cols-2">
              <ReviewField
                id="rev-well"
                label="What went well"
                value={review.wentWell ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, wentWell: value }))}
              />
              <ReviewField
                id="rev-poorly"
                label="What went poorly"
                value={review.wentPoorly ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, wentPoorly: value }))}
              />
              <ReviewField
                id="rev-moments"
                label="Memorable moments"
                value={review.memorableMoments ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, memorableMoments: value }))}
              />
              <ReviewField
                id="rev-clips"
                label="Potential clip timestamps"
                hint="e.g. 00:42:10 insane 4-stock comeback"
                value={review.clipTimestamps ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, clipTimestamps: value }))}
              />
              <ReviewField
                id="rev-tech"
                label="Technical issues"
                value={review.technicalIssues ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, technicalIssues: value }))}
              />
              <ReviewField
                id="rev-next"
                label="Ideas for the next stream"
                value={review.nextStreamIdeas ?? ''}
                onChange={(value) => setReview((r) => ({ ...r, nextStreamIdeas: value }))}
              />
            </div>
            <div className="flex flex-wrap items-end justify-between gap-4">
              <Field label="Overall rating" htmlFor="rev-rating" hint="1 = rough night, 10 = perfect stream">
                <Select
                  id="rev-rating"
                  value={review.rating == null ? '' : String(review.rating)}
                  onChange={(event) =>
                    setReview((r) => ({
                      ...r,
                      rating: event.target.value === '' ? null : Number(event.target.value),
                    }))
                  }
                  className="w-40"
                >
                  <option value="">Not rated</option>
                  {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>
                      {n} / 10
                    </option>
                  ))}
                </Select>
              </Field>
              <Button type="submit" disabled={saveReview.isPending}>
                {saveReview.isPending ? 'Saving…' : 'Save review'}
              </Button>
            </div>
          </form>
        )}
      </Card>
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

function ReviewField({
  id,
  label,
  hint,
  value,
  onChange,
}: {
  id: string;
  label: string;
  hint?: string;
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <Field label={label} htmlFor={id} hint={hint}>
      <Textarea id={id} maxLength={5000} value={value} onChange={(event) => onChange(event.target.value)} />
    </Field>
  );
}
