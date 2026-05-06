export function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-white text-sm text-slate-500">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-6 flex flex-col sm:flex-row items-center justify-between gap-2">
        <p>© {new Date().getFullYear()} NearJobs. All rights reserved.</p>
        <nav aria-label="Footer" className="flex gap-4">
          <a href="/privacy" className="hover:text-brand-600 focus-ring">Privacy</a>
          <a href="/terms" className="hover:text-brand-600 focus-ring">Terms</a>
          <a href="/contact" className="hover:text-brand-600 focus-ring">Contact</a>
        </nav>
      </div>
    </footer>
  );
}
