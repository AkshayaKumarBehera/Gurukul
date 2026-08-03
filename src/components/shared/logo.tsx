import Link from "next/link";
import { cn } from "@/lib/utils";

export function Logo({ className }: { className?: string }) {
  return (
    <Link
      href="/"
      className={cn(
        "inline-flex items-center gap-2 font-serif text-lg font-bold tracking-tight text-foreground",
        className
      )}
    >
      <span aria-hidden="true" className="text-primary">
        ✎
      </span>
      Gurukul
    </Link>
  );
}
