import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { nowInZone, rangeForPreset, todayInZone } from './dateRange';

describe('time zone aware dates', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    // 9:30pm on Dec 26 in New York, already Dec 27 in UTC.
    vi.setSystemTime(new Date('2026-12-27T02:30:00Z'));
  });
  afterEach(() => vi.useRealTimers());

  it('uses the wall clock of the given zone', () => {
    expect(nowInZone('America/New_York')).toBe('2026-12-26T21:30');
    expect(todayInZone('America/New_York')).toBe('2026-12-26');
    expect(todayInZone('Asia/Tokyo')).toBe('2026-12-27');
  });

  it('writes midnight as 00, not 24', () => {
    vi.setSystemTime(new Date('2026-12-27T00:05:00Z'));
    expect(nowInZone('UTC')).toBe('2026-12-27T00:05');
  });

  it('ends presets on today in that zone and counts both end days', () => {
    expect(rangeForPreset('7d', 'America/New_York')).toEqual({ from: '2026-12-20', to: '2026-12-26' });
  });
});
