/**
 * Pure calculation helpers mirrored from the backend so the UI can preview
 * derived values while the user types. All rates are division-by-zero safe.
 */

/** Minutes between two HH:mm times; an earlier end time means the stream crossed midnight. */
export function durationMinutes(start: string | null, end: string | null): number | null {
  if (!start || !end) return null;
  const [sh, sm] = start.split(':').map(Number);
  const [eh, em] = end.split(':').map(Number);
  if ([sh, sm, eh, em].some((n) => Number.isNaN(n))) return null;
  let minutes = eh * 60 + em - (sh * 60 + sm);
  if (minutes < 0) minutes += 24 * 60;
  return minutes;
}

export function engagementCount(
  likes?: number | null,
  comments?: number | null,
  shares?: number | null,
  saves?: number | null,
): number {
  return (likes ?? 0) + (comments ?? 0) + (shares ?? 0) + (saves ?? 0);
}

/** Engagements per view as a fraction; 0 when views are missing or zero. */
export function engagementRate(engagements: number, views?: number | null): number {
  if (!views || views <= 0) return 0;
  return engagements / views;
}

export function formatMinutes(totalMinutes: number): string {
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (hours === 0) return `${minutes}m`;
  return minutes === 0 ? `${hours}h` : `${hours}h ${minutes}m`;
}
