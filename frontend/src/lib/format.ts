/**
 * Client-side formatting helpers. Pure functions, easy to unit-test.
 */

const NF = (locale: string, options?: Intl.NumberFormatOptions) =>
  new Intl.NumberFormat(locale, options);

/** Format a salary value with the appropriate currency symbol. */
export function formatSalary(amount: number | null | undefined, currency = 'INR', locale = 'en-IN'): string {
  if (amount == null || Number.isNaN(amount)) return '—';
  return NF(locale, { style: 'currency', currency, maximumFractionDigits: 0 }).format(amount);
}

/** Format a salary range: `₹30,000 – ₹45,000`. */
export function formatSalaryRange(
  min: number | null | undefined,
  max: number | null | undefined,
  currency = 'INR',
  locale = 'en-IN',
): string {
  if (min == null && max == null) return '—';
  if (min != null && max != null) return `${formatSalary(min, currency, locale)} – ${formatSalary(max, currency, locale)}`;
  return formatSalary(min ?? max, currency, locale);
}

/** Convert metres to a human-readable distance: `850 m` or `2.4 km`. */
export function formatDistance(meters: number | null | undefined): string {
  if (meters == null || Number.isNaN(meters)) return '—';
  if (meters < 1000) return `${Math.round(meters)} m`;
  return `${(meters / 1000).toFixed(meters < 10_000 ? 1 : 0)} km`;
}

/** Truncate text on word boundaries. */
export function truncate(text: string, max = 140): string {
  if (text.length <= max) return text;
  const slice = text.slice(0, max);
  const lastSpace = slice.lastIndexOf(' ');
  return `${slice.slice(0, lastSpace > 0 ? lastSpace : max)}…`;
}
