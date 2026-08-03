import { cn } from "@/lib/utils";

/**
 * A generic status pill for the raw SCREAMING_CASE enum strings the admin
 * endpoints return (institution kycStatus/verificationStatus, verification
 * -request status). Deliberately separate from
 * src/components/shared/status-pill.tsx, which is keyed to this app's own
 * lowercase frontend enums (ApplicationStatus/VerificationStatus from
 * src/types) — the admin backend enums don't line up 1:1 with those (e.g.
 * institution verificationStatus is UNVERIFIED/VERIFIED/SUSPENDED, while
 * verification-request status is PENDING/IN_REVIEW/VERIFIED/REJECTED), so
 * reusing that component would mean forcing a false equivalence.
 */
const TONE_BY_STATUS: Record<string, string> = {
  VERIFIED: "bg-success-soft text-success",
  APPROVED: "bg-success-soft text-success",
  PENDING: "bg-warning-soft text-warning",
  IN_REVIEW: "bg-brand-soft text-brand",
  REJECTED: "bg-critical-soft text-critical",
  SUSPENDED: "bg-critical-soft text-critical",
  UNVERIFIED: "bg-muted text-muted-foreground",
};

function toTitleCase(status: string): string {
  return status
    .split("_")
    .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
    .join(" ");
}

export function AdminStatusBadge({ status }: { status: string }) {
  const tone = TONE_BY_STATUS[status] ?? "bg-muted text-muted-foreground";
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        tone
      )}
    >
      {toTitleCase(status)}
    </span>
  );
}
