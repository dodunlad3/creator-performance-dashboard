import { useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError } from '../api/client';
import type { Livestream, LivestreamInput, Platform } from '../api/types';
import { PLATFORMS } from '../api/types';
import { durationMinutes, formatMinutes } from '../lib/calc';
import { todayInZone } from '../lib/dateRange';
import { Button, Field, Input, Select, Textarea } from './ui';

interface LivestreamFormProps {
  initial?: Livestream;
  defaultPlatform: Platform;
  timeZone?: string;
  onSubmit: (input: LivestreamInput) => Promise<void>;
  onCancel: () => void;
}

export default function LivestreamForm({
  initial,
  defaultPlatform,
  timeZone,
  onSubmit,
  onCancel,
}: LivestreamFormProps) {
  const [title, setTitle] = useState(initial?.title ?? '');
  const [streamDate, setStreamDate] = useState(initial?.streamDate ?? todayInZone(timeZone));
  const [startTime, setStartTime] = useState(initial?.startTime?.slice(0, 5) ?? '');
  const [endTime, setEndTime] = useState(initial?.endTime?.slice(0, 5) ?? '');
  const [manualDuration, setManualDuration] = useState(
    initial?.durationMinutes != null && !initial.startTime ? String(initial.durationMinutes) : '',
  );
  const [platform, setPlatform] = useState<Platform>(initial?.platform ?? defaultPlatform);
  const [category, setCategory] = useState(initial?.category ?? '');
  const [averageViewers, setAverageViewers] = useState(numToStr(initial?.averageViewers));
  const [peakViewers, setPeakViewers] = useState(numToStr(initial?.peakViewers));
  const [newFollowers, setNewFollowers] = useState(numToStr(initial?.newFollowers));
  const [likes, setLikes] = useState(numToStr(initial?.likes));
  const [giftsRevenue, setGiftsRevenue] = useState(numToStr(initial?.giftsRevenue));
  const [tags, setTags] = useState(initial?.tags.join(', ') ?? '');
  const [notes, setNotes] = useState(initial?.notes ?? '');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const computedDuration = durationMinutes(startTime || null, endTime || null);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setFieldErrors({});
    setSubmitting(true);
    try {
      await onSubmit({
        title,
        streamDate,
        startTime: startTime || null,
        endTime: endTime || null,
        durationMinutes: manualDuration ? Number(manualDuration) : null,
        platform,
        category: category || null,
        averageViewers: strToNum(averageViewers),
        peakViewers: strToNum(peakViewers),
        newFollowers: strToNum(newFollowers),
        likes: strToNum(likes),
        giftsRevenue: strToNum(giftsRevenue),
        notes: notes || null,
        tags: tags
          .split(',')
          .map((tag) => tag.trim())
          .filter(Boolean),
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
      <Field label="Title" htmlFor="ls-title" required error={fieldErrors.title}>
        <Input id="ls-title" required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Date" htmlFor="ls-date" required error={fieldErrors.streamDate}>
          <Input id="ls-date" type="date" required value={streamDate} onChange={(e) => setStreamDate(e.target.value)} />
        </Field>
        <Field label="Start time" htmlFor="ls-start" error={fieldErrors.startTime}>
          <Input id="ls-start" type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
        </Field>
        <Field label="End time" htmlFor="ls-end" error={fieldErrors.endTime}>
          <Input id="ls-end" type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
        </Field>
      </div>
      {computedDuration != null ? (
        <p className="text-xs text-slate-400">
          Duration will be saved as <span className="text-slate-200">{formatMinutes(computedDuration)}</span>
          {computedDuration >= 12 * 60 && ' — check the times if that looks too long'}
        </p>
      ) : (
        <Field
          label="Duration (minutes)"
          htmlFor="ls-duration"
          hint="Only needed when start/end times are unknown."
          error={fieldErrors.durationMinutes}
        >
          <Input
            id="ls-duration"
            type="number"
            min={0}
            value={manualDuration}
            onChange={(e) => setManualDuration(e.target.value)}
          />
        </Field>
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Platform" htmlFor="ls-platform" required error={fieldErrors.platform}>
          <Select id="ls-platform" value={platform} onChange={(e) => setPlatform(e.target.value as Platform)}>
            {PLATFORMS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </Select>
        </Field>
        <Field
          label="Game / category"
          htmlFor="ls-category"
          hint="e.g. Brawlhalla, Just Chatting"
          error={fieldErrors.category}
        >
          <Input id="ls-category" maxLength={100} value={category} onChange={(e) => setCategory(e.target.value)} />
        </Field>
      </div>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <Field label="Avg viewers" htmlFor="ls-avg" error={fieldErrors.averageViewers}>
          <Input id="ls-avg" type="number" min={0} value={averageViewers} onChange={(e) => setAverageViewers(e.target.value)} />
        </Field>
        <Field label="Peak viewers" htmlFor="ls-peak" error={fieldErrors.peakViewers}>
          <Input id="ls-peak" type="number" min={0} value={peakViewers} onChange={(e) => setPeakViewers(e.target.value)} />
        </Field>
        <Field label="New followers" htmlFor="ls-followers" error={fieldErrors.newFollowers}>
          <Input id="ls-followers" type="number" min={0} value={newFollowers} onChange={(e) => setNewFollowers(e.target.value)} />
        </Field>
        <Field label="Likes" htmlFor="ls-likes" error={fieldErrors.likes}>
          <Input id="ls-likes" type="number" min={0} value={likes} onChange={(e) => setLikes(e.target.value)} />
        </Field>
        <Field label="Gifts / revenue" htmlFor="ls-revenue" hint="Optional, USD" error={fieldErrors.giftsRevenue}>
          <Input id="ls-revenue" type="number" min={0} step="0.01" value={giftsRevenue} onChange={(e) => setGiftsRevenue(e.target.value)} />
        </Field>
      </div>
      <Field label="Tags" htmlFor="ls-tags" hint="Comma-separated, e.g. brawlhalla, ranked" error={fieldErrors.tags}>
        <Input id="ls-tags" value={tags} onChange={(e) => setTags(e.target.value)} />
      </Field>
      <Field label="Notes" htmlFor="ls-notes" error={fieldErrors.notes}>
        <Textarea id="ls-notes" maxLength={5000} value={notes} onChange={(e) => setNotes(e.target.value)} />
      </Field>
      <div className="flex justify-end gap-3">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={submitting}>
          Cancel
        </Button>
        <Button type="submit" disabled={submitting}>
          {submitting ? 'Saving…' : initial ? 'Save changes' : 'Add livestream'}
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
