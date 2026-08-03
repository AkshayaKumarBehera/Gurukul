"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { candidateNavItems } from "./app-nav-items";

/**
 * Candidate-only — the employer portal is desktop-first and has no bottom
 * tab bar (see EmployerLayout). Nav items are imported here directly rather
 * than passed in as a prop, for the same Server→Client serialization reason
 * documented in AppSidebar.
 */
export function MobileTabBar() {
  const pathname = usePathname();
  const items = candidateNavItems;

  return (
    <nav
      aria-label="Main"
      className="fixed inset-x-0 bottom-0 z-40 flex border-t border-border bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden"
    >
      {items.map((item) => {
        const active = pathname === item.href;
        const Icon = item.icon;
        return (
          <Link
            key={item.label}
            href={item.href}
            aria-current={active ? "page" : undefined}
            className={cn(
              "flex flex-1 flex-col items-center gap-0.5 py-2 text-[11px] font-medium",
              active ? "text-brand" : "text-muted-foreground"
            )}
          >
            <Icon size={22} weight={active ? "fill" : "regular"} />
            {item.label}
          </Link>
        );
      })}
    </nav>
  );
}
