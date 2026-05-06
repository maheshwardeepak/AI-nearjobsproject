import { useAppSelector } from '@/app/hooks';

export function DashboardPage() {
  const user = useAppSelector((s) => s.auth.user);
  return (
    <section className="mx-auto max-w-5xl px-4 py-12">
      <h1 className="text-2xl font-semibold text-slate-900">Welcome{user?.fullName ? `, ${user.fullName}` : ''}.</h1>
      <p className="mt-2 text-slate-600">Role: {user?.role}</p>
    </section>
  );
}
