import { cn } from "@/lib/utils";

/**
 * Per the UI/UX spec (Prompt 5): success-green only reinforces a genuinely
 * strong match (>=80%); below that it stays neutral so color isn't wasted
 * decorating every card equally.
 */
export function MatchScoreBadge({ score }: { score: number }) {
  const strong = score >= 80;
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-mono text-xs font-semibold tabular-nums",
        strong ? "bg-success-soft text-success" : "bg-muted text-muted-foreground"
      )}
      aria-label={`${score.toFixed(1)} percent match`}
    >
      {score.toFixed(1)}% match
    </span>
  );
}
