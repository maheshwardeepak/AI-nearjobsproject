import type { ReactNode } from 'react';

type Tone = 'gray' | 'green' | 'red' | 'amber' | 'blue' | 'purple';

const tones: Record<Tone, string> = {
  gray:   'bg-slate-100 text-slate-700',
  green:  'bg-emerald-100 text-emerald-700',
  red:    'bg-red-100 text-red-700',
  amber:  'bg-amber-100 text-amber-800',
  blue:   'bg-brand-100 text-brand-700',
  purple: 'bg-purple-100 text-purple-700',
};

export function Badge({
  children,
  tone = 'gray',
  className = '',
}: {
  children: ReactNode;
  tone?: Tone;
  className?: string;
}) {
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium ${tones[tone]} ${className}`}
    >
      {children}
    </span>
  );
}

export function statusTone(status: string): Tone {
  switch (status) {
    case 'ACTIVE':
    case 'HIRED':
    case 'RESOLVED':
      return 'green';
    case 'DRAFT':
    case 'SUBMITTED':
    case 'OPEN':
      return 'blue';
    case 'PENDING_REVIEW':
    case 'REVIEWING':
    case 'VIEWED':
    case 'SHORTLISTED':
    case 'INTERVIEW_SCHEDULED':
      return 'amber';
    case 'PAUSED':
    case 'WITHDRAWN':
    case 'DISMISSED':
      return 'gray';
    case 'REJECTED':
    case 'CLOSED':
    case 'SUSPENDED':
    case 'DELETED':
      return 'red';
    default:
      return 'gray';
  }
}
