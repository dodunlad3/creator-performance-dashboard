import { useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError } from '../api/client';
import type { Platform, Video, VideoInput } from '../api/types';
import { PLATFORMS } from '../api/types';
import { engagementCount, engagementRate } from '../lib/calc';
import { formatPercent } from '../lib/format';
import { nowInZone } from '../lib/dateRange';
import { Button, Field, Input, Select, Textarea } from './ui';

interface VideoFormProps {
  initial?: Video;
  defaultPlatform: Platform;
  timeZone?: string;
  onSubmit: (input: VideoInput) => Promise<void>;
  onCancel: () => void;
}

export default function VideoForm({ initial, defaultPlatform, timeZone, onSubmit, onCancel }: VideoFormProps) {
  const [title, setTitle] = useState(initial?.title ?? '');
  const [platform, setPlatform] = useState<Platform>(initial?.platform ?? defaultPlatform);
  const [publishedAt, setPublishedAt] = useState(
    initial?.publishedAt?.slice(0, 16) ?? nowInZone(timeZone),
  );
  const [contentCategory, setContentCategory] = useState(initial?.contentCategory ?? '');
  const [game, setGame] = useState(initial?.game ?? '');
  const [views, setViews] = useState(numToStr(initial?.views));
  const [likes, setLikes] = useState(numToStr(initial?.likes));
  const [comments, setComments] = useState(numToStr(initial?.comments));
  const [shares, setShares] = useState(numToStr(initial?.shares));
  const [saves, setSaves] = useState(numToStr(initial?.saves));
  const [newFollowers, setNewFollowers] = useState(numToStr(initial?.newFollowers));
  const [durationSeconds, setDurationSeconds] = useState(numToStr(initial?.durationSeconds));
  const [videoUrl, setVideoUrl] = useState(initial?.videoUrl ?? '');
  const [caption, setCaption] = useState(initial?.caption ?? '');
  const [hashtags, setHashtags] = useState(initial?.hashtags.map((h) => `#${h}`).join(' ') ?? '');
  const [notes, setNotes] = useState(initial?.notes ?? '');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const previewEngagements = engagementCount(
    strToNum(likes),
    strToNum(comments),
    strToNum(shares),
    strToNum(saves),
  );
  const previewRate = engagementRate(previewEngagements, strToNum(views));

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setFieldErrors({});
    setSubmitting(true);
    try {
      await onSubmit({
        title,
        platform,
        publishedAt: publishedAt.length === 16 ? `${publishedAt}:00` : publishedAt,
        contentCategory: contentCategory || null,
        game: game || null,
        views: strToNum(views),
        likes: strToNum(likes),
        comments: strToNum(comments),
        shares: strToNum(shares),
        saves: strToNum(saves),
        newFollowers: strToNum(newFollowers),
        durationSeconds: strToNum(durationSeconds),
        videoUrl: videoUrl || null,
        caption: caption || null,
        hashtags: hashtags
          .split(/[\s,]+/)
          .map((tag) => tag.trim())
          .filter(Boolean),
        notes: notes || null,
      });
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
      <Field label="Title" htmlFor="v-title" required error={fieldErrors.title}>
        <Input id="v-title" required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Platform" htmlFor="v-platform" required error={fieldErrors.platform}>
          <Select id="v-platform" value={platform} onChange={(e) => setPlatform(e.target.value as Platform)}>
            {PLATFORMS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </Select>
        </Field>
        <Field
          label="Published"
          htmlFor="v-published"
          required
          hint={`In your profile's time zone${timeZone ? ` (${timeZone})` : ''}.`}
          error={fieldErrors.publishedAt}
        >
          <Input
            id="v-published"
            type="datetime-local"
            required
            value={publishedAt}
            onChange={(e) => setPublishedAt(e.target.value)}
          />
        </Field>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Content category" htmlFor="v-category" hint="e.g. Gaming, Tech, Anime" error={fieldErrors.contentCategory}>
          <Input id="v-category" maxLength={60} value={contentCategory} onChange={(e) => setContentCategory(e.target.value)} />
        </Field>
        <Field label="Game" htmlFor="v-game" hint="If this is gameplay content." error={fieldErrors.game}>
          <Input id="v-game" maxLength={100} value={game} onChange={(e) => setGame(e.target.value)} />
        </Field>
      </div>
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <Field label="Views" htmlFor="v-views" error={fieldErrors.views}>
          <Input id="v-views" type="number" min={0} value={views} onChange={(e) => setViews(e.target.value)} />
        </Field>
        <Field label="Likes" htmlFor="v-likes" error={fieldErrors.likes}>
          <Input id="v-likes" type="number" min={0} value={likes} onChange={(e) => setLikes(e.target.value)} />
        </Field>
        <Field label="Comments" htmlFor="v-comments" error={fieldErrors.comments}>
          <Input id="v-comments" type="number" min={0} value={comments} onChange={(e) => setComments(e.target.value)} />
        </Field>
        <Field label="Shares" htmlFor="v-shares" error={fieldErrors.shares}>
          <Input id="v-shares" type="number" min={0} value={shares} onChange={(e) => setShares(e.target.value)} />
        </Field>
        <Field label="Saves" htmlFor="v-saves" error={fieldErrors.saves}>
          <Input id="v-saves" type="number" min={0} value={saves} onChange={(e) => setSaves(e.target.value)} />
        </Field>
        <Field label="New followers" htmlFor="v-followers" error={fieldErrors.newFollowers}>
          <Input id="v-followers" type="number" min={0} value={newFollowers} onChange={(e) => setNewFollowers(e.target.value)} />
        </Field>
        <Field label="Duration (sec)" htmlFor="v-duration" error={fieldErrors.durationSeconds}>
          <Input id="v-duration" type="number" min={0} value={durationSeconds} onChange={(e) => setDurationSeconds(e.target.value)} />
        </Field>
        <div className="flex flex-col justify-end pb-1">
          <p className="text-xs text-slate-400">
            Engagement preview:{' '}
            <span className="text-slate-200">{formatPercent(previewRate)}</span>
          </p>
        </div>
      </div>
      <Field label="Video URL" htmlFor="v-url" error={fieldErrors.videoUrl}>
        <Input id="v-url" type="url" maxLength={500} value={videoUrl} onChange={(e) => setVideoUrl(e.target.value)} placeholder="https://…" />
      </Field>
      <Field label="Caption" htmlFor="v-caption" error={fieldErrors.caption}>
        <Textarea id="v-caption" maxLength={5000} value={caption} onChange={(e) => setCaption(e.target.value)} />
      </Field>
      <Field label="Hashtags" htmlFor="v-hashtags" hint="Space or comma separated, with or without #." error={fieldErrors.hashtags}>
        <Input id="v-hashtags" value={hashtags} onChange={(e) => setHashtags(e.target.value)} placeholder="#brawlhalla #gaming" />
      </Field>
      <Field label="Notes" htmlFor="v-notes" error={fieldErrors.notes}>
        <Textarea id="v-notes" maxLength={5000} value={notes} onChange={(e) => setNotes(e.target.value)} />
      </Field>
      <div className="flex justify-end gap-3">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={submitting}>
          Cancel
        </Button>
        <Button type="submit" disabled={submitting}>
          {submitting ? 'Saving…' : initial ? 'Save changes' : 'Add video'}
        </Button>
      </div>
    </form>
  );
}

function numToStr(value: number | null | undefined): string {
  return value == null ? '' : String(value);
}

function strToNum(value: string): number | null {
  return value === '' ? null : Number(value);
}
