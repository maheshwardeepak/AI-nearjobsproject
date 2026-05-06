import type { HTMLAttributes, ReactNode } from 'react';

export function Card({
  className = '',
  children,
  ...rest
}: HTMLAttributes<HTMLDivElement> & { children: ReactNode }) {
  return (
    <div
      className={`rounded-lg border border-slate-200 bg-white shadow-sm ${className}`}
      {...rest}
    >
      {children}
    </div>
  );
}

export function CardHeader({ className = '', children }: { className?: string; children: ReactNode }) {
  return <div className={`border-b border-slate-200 px-5 py-4 ${className}`}>{children}</div>;
}
export function CardBody({ className = '', children }: { className?: string; children: ReactNode }) {
  return <div className={`px-5 py-4 ${className}`}>{children}</div>;
}
export function CardFooter({ className = '', children }: { className?: string; children: ReactNode }) {
  return <div className={`border-t border-slate-200 px-5 py-3 ${className}`}>{children}</div>;
}
