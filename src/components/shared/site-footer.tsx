import Link from "next/link";
import { Logo } from "./logo";

export function SiteFooter() {
  return (
    <footer className="border-t border-border">
      <div className="mx-auto flex max-w-[1200px] flex-col gap-6 px-6 py-12 sm:flex-row sm:items-center sm:justify-between">
        <Logo />
        <nav aria-label="Footer" className="flex flex-wrap gap-x-6 gap-y-2 text-sm text-muted-foreground">
          <Link href="/jobs" className="hover:text-foreground">
            Browse jobs
          </Link>
          <Link href="/login" className="hover:text-foreground">
            Institution login
          </Link>
          <Link href="/#" className="hover:text-foreground">
            Terms
          </Link>
          <Link href="/#" className="hover:text-foreground">
            Privacy
          </Link>
        </nav>
        <p className="text-xs text-muted-foreground">© 2026 Gurukul. All rights reserved.</p>
      </div>
    </footer>
  );
}
