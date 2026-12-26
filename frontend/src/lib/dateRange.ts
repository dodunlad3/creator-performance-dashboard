export type RangePreset = '7d' | '30d' | '90d' | 'custom';

export interface DateRange {
  from: string;
  to: string;
}

export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
}

/**
 * Current wall-clock time as YYYY-MM-DDTHH:mm in the given zone. The server
 * interprets dates in the profile's time zone, so "now" must use the same one.
 */
export function nowInZone(timeZone: string = browserTimeZone()): string {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(new Date());
  const get = (type: string) => parts.find((part) => part.type === type)?.value ?? '';
  return `${get('year')}-${get('month')}-${get('day')}T${get('hour')}:${get('minute')}`;
}

export function todayInZone(timeZone?: string): string {
  return nowInZone(timeZone).slice(0, 10);
}

export function rangeForPreset(
  preset: Exclude<RangePreset, 'custom'>,
  timeZone?: string,
): DateRange {
  const days = preset === '7d' ? 7 : preset === '30d' ? 30 : 90;
  const to = todayInZone(timeZone);
  // Plain calendar arithmetic: UTC has no DST, so this never skips a day.
  const from = new Date(`${to}T00:00:00Z`);
  from.setUTCDate(from.getUTCDate() - (days - 1));
  return { from: from.toISOString().slice(0, 10), to };
}

export const PRESET_LABELS: Record<RangePreset, string> = {
  '7d': 'Last 7 days',
  '30d': 'Last 30 days',
  '90d': 'Last 90 days',
  custom: 'Custom',
};
