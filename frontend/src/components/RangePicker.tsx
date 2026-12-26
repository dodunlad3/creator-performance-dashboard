import { PRESET_LABELS, rangeForPreset } from '../lib/dateRange';
import type { DateRange, RangePreset } from '../lib/dateRange';
import { Input } from './ui';

interface RangePickerProps {
  preset: RangePreset;
  range: DateRange;
  timeZone?: string;
  onChange: (preset: RangePreset, range: DateRange) => void;
}

export default function RangePicker({ preset, range, timeZone, onChange }: RangePickerProps) {
  return (
    <div className="flex flex-wrap items-center gap-2">
      <div role="group" aria-label="Date range" className="flex rounded-lg border border-edge bg-panel p-0.5">
        {(Object.keys(PRESET_LABELS) as RangePreset[]).map((key) => (
          <button
            key={key}
            aria-pressed={preset === key}
            onClick={() =>
              onChange(key, key === 'custom' ? range : rangeForPreset(key, timeZone))
            }
            className={`rounded-md px-3 py-1.5 text-xs font-medium transition ${
              preset === key
                ? 'bg-accent/20 text-indigo-300'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            {PRESET_LABELS[key]}
          </button>
        ))}
      </div>
      {preset === 'custom' && (
        <div className="flex items-center gap-2">
          <label className="sr-only" htmlFor="range-from">
            From
          </label>
          <Input
            id="range-from"
            type="date"
            value={range.from}
            max={range.to}
            onChange={(event) => onChange('custom', { ...range, from: event.target.value })}
            className="w-auto"
          />
          <span className="text-slate-500">→</span>
          <label className="sr-only" htmlFor="range-to">
            To
          </label>
          <Input
            id="range-to"
            type="date"
            value={range.to}
            min={range.from}
            onChange={(event) => onChange('custom', { ...range, to: event.target.value })}
            className="w-auto"
          />
        </div>
      )}
    </div>
  );
}
