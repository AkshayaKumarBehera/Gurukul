import { cn } from "@/lib/utils";
import { ApplicationStatusPill } from "@/components/shared/status-pill";
import type { ApplicationStatus } from "@/types";

/**
 * Local badge components for the recruiter ATS surface. Kept inside this
 * feature directory (not added to the shared src/components/shared/status-
 * pill.tsx) to avoid concurrent-edit collisions with the other portals being
 * built in parallel this session — these statuses (raw uppercase backend
 * enum strings for requisitions/interviews) don't exist as shared pills yet.
 */

const REQUISITION_LABEL: Record<string, string> = {
  DRAFT: "Draft",
  PENDING_APPROVAL: "Pending Approval",
  PUBLISHED: "Published",
  ON_HOLD: "On Hold",
  CLOSED: "Closed",
  FILLED: "Filled",
};

const REQUISITION_TONE: Record<string, string> = {
  DRAFT: "bg-muted text-muted-foreground",
  PENDING_APPROVAL: "bg-warning-soft text-warning",
  PUBLISHED: "bg-success-soft text-success",
  ON_HOLD: "bg-warning-soft text-warning",
  CLOSED: "bg-critical-soft text-critical",
  FILLED: "bg-brand-soft text-brand",
};

export function RequisitionStatusBadge({ status }: { status: string }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        REQUISITION_TONE[status] ?? "bg-muted text-muted-foreground"
      )}
    >
      {REQUISITION_LABEL[status] ?? status}
    </span>
  );
}

/**
 * Application statuses use the same words as the candidate-facing
 * `ApplicationStatus` union, just SCREAMING_CASE — reuses the existing
 * shared `ApplicationStatusPill` (src/components/shared/status-pill.tsx) by
 * lower-casing rather than duplicating its tone table.
 */
export function ApplicationStatusBadge({ status }: { status: string }) {
  return <ApplicationStatusPill status={status.toLowerCase() as ApplicationStatus} />;
}

const INTERVIEW_LABEL: Record<string, string> = {
  SCHEDULED: "Scheduled",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
  RESCHEDULED: "Rescheduled",
};

const INTERVIEW_TONE: Record<string, string> = {
  SCHEDULED: "bg-brand-soft text-brand",
  COMPLETED: "bg-success-soft text-success",
  CANCELLED: "bg-critical-soft text-critical",
  RESCHEDULED: "bg-warning-soft text-warning",
};

export function InterviewStatusBadge({ status }: { status: string }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        INTERVIEW_TONE[status] ?? "bg-muted text-muted-foreground"
      )}
    >
      {INTERVIEW_LABEL[status] ?? status}
    </span>
  );
}
