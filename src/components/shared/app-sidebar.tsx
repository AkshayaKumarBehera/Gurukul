"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { Logo } from "./logo";
import {
  candidateNavItems,
  employerNavItems,
  recruiterNavItems,
  adminNavItems,
  type Portal,
} from "./app-nav-items";

const NAV_ITEMS_BY_PORTAL = {
  candidate: candidateNavItems,
  employer: employerNavItems,
  recruiter: recruiterNavItems,
  admin: adminNavItems,
} as const;

/**
 * Takes a plain, serializable `portal` string rather than an `items` array
 * of component references — a Server Component parent (the route layout)
 * can't pass function props (icon components) across the client boundary,
 * so the nav-item config is resolved here, inside the Client Component.
 */
export function AppSidebar({ portal }: { portal: Portal }) {
  const pathname = usePathname();
  const items = NAV_ITEMS_BY_PORTAL[portal];

  return (
    <aside className="hidden w-60 shrink-0 flex-col border-r border-border bg-sidebar md:flex">
      <div className="flex h-16 items-center px-6">
        <Logo />
      </div>
      <nav aria-label="Main" className="flex flex-1 flex-col gap-1 px-3">
        {items.map((item) => {
          const active = pathname === item.href;
          const Icon = item.icon;
          if (item.disabled) {
            return (
              <span
                key={item.label}
                aria-disabled="true"
                title="Not built in this pass yet"
                className="flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium text-muted-foreground/50"
              >
                <Icon size={20} />
                {item.label}
              </span>
            );
          }
          return (
            <Link
              key={item.label}
              href={item.href}
              aria-current={active ? "page" : undefined}
              className={cn(
                "flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors",
                active
                  ? "bg-sidebar-accent text-sidebar-accent-foreground"
                  : "text-sidebar-foreground/70 hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
              )}
            >
              <Icon size={20} weight={active ? "fill" : "regular"} />
              {item.label}
            </Link>
          );
        })}
      </nav>
    </aside>
  );
}
