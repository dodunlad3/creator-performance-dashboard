import { describe, expect, it } from 'vitest';
import { durationMinutes, engagementCount, engagementRate, formatMinutes } from './calc';

describe('durationMinutes', () => {
  it('calculates duration for a same-day stream', () => {
    expect(durationMinutes('19:00', '21:30')).toBe(150);
  });

  it('handles streams that cross midnight', () => {
    expect(durationMinutes('23:00', '01:30')).toBe(150);
  });

  it('returns null when either time is missing', () => {
    expect(durationMinutes(null, '20:00')).toBeNull();
    expect(durationMinutes('19:00', null)).toBeNull();
    expect(durationMinutes(null, null)).toBeNull();
  });

  it('returns null for malformed input', () => {
    expect(durationMinutes('not-a-time', '20:00')).toBeNull();
  });
});

describe('engagement calculations', () => {
  it('sums likes, comments, shares and saves, treating missing values as zero', () => {
    expect(engagementCount(100, 20, 10, 5)).toBe(135);
    expect(engagementCount(100, null, undefined, 5)).toBe(105);
  });

  it('computes the engagement rate as a fraction of views', () => {
    expect(engagementRate(150, 1000)).toBe(0.15);
  });

  it('returns zero instead of dividing by zero', () => {
    expect(engagementRate(150, 0)).toBe(0);
    expect(engagementRate(150, null)).toBe(0);
  });
});

describe('formatMinutes', () => {
  it('formats sub-hour durations as minutes', () => {
    expect(formatMinutes(45)).toBe('45m');
  });

  it('formats exact hours without minutes', () => {
    expect(formatMinutes(120)).toBe('2h');
  });

  it('formats mixed durations', () => {
    expect(formatMinutes(150)).toBe('2h 30m');
  });
});
