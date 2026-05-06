/**
 * Helper for extracting the human-readable detail from a Spring problem+json
 * error. RTK Query exposes the raw response in either {@code error.data} or
 * {@code error.message}.
 */
export interface ApiErrorShape {
  status?: number;
  data?: {
    detail?: string;
    title?: string;
    code?: string;
    errors?: Array<{ field: string; message: string }>;
  };
  message?: string;
}

export function apiErrorMessage(err: unknown, fallback = 'Something went wrong'): string {
  if (!err) return fallback;
  const e = err as ApiErrorShape;
  if (typeof e.data?.detail === 'string' && e.data.detail.trim() !== '') return e.data.detail;
  if (Array.isArray(e.data?.errors) && e.data.errors.length > 0) {
    return e.data.errors.map((x) => x.message).join('; ');
  }
  if (typeof e.data?.title === 'string') return e.data.title;
  if (typeof e.message === 'string') return e.message;
  return fallback;
}
