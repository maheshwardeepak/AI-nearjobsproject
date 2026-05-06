import { describe, expect, it } from 'vitest';
import { formatDistance, formatSalary, formatSalaryRange, truncate } from '@/lib/format';

describe('format helpers', () => {
  it('formats null salary as em-dash', () => {
    expect(formatSalary(null)).toBe('—');
    expect(formatSalary(undefined)).toBe('—');
  });

  it('formats numeric salary with currency', () => {
    const out = formatSalary(35000, 'INR', 'en-IN');
    // Expect either ₹ or INR depending on ICU build, but no decimals.
    expect(out.replace(/\s/g, '')).toMatch(/(₹|INR)35,000/);
  });

  it('formats salary range with separator', () => {
    const out = formatSalaryRange(30000, 45000, 'INR', 'en-IN');
    expect(out).toContain('–');
  });

  it('formats distances with appropriate unit', () => {
    expect(formatDistance(0)).toBe('0 m');
    expect(formatDistance(850)).toBe('850 m');
    expect(formatDistance(1500)).toBe('1.5 km');
    expect(formatDistance(15_000)).toBe('15 km');
    expect(formatDistance(null)).toBe('—');
  });

  it('truncates long strings on word boundary', () => {
    const long = 'The quick brown fox jumps over the lazy dog every morning';
    const out = truncate(long, 20);
    expect(out.length).toBeLessThanOrEqual(21);
    expect(out.endsWith('…')).toBe(true);
  });

  it('does not truncate short strings', () => {
    expect(truncate('hello', 20)).toBe('hello');
  });
});
