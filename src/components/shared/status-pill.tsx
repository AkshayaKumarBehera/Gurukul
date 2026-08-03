import type { ApplicationStatus, VerificationStatus } from "@/types";
import { cn } from "@/lib/utils";

const APPLICATION_LABEL: Record<ApplicationStatus, string> = {
  applied: "Applied",
  screened: "Screened",
  interviewing: "Interviewing",
  verification: "Verification",
  offer: "Offer",
  hired: "Hired",
  rejected: "Rejected",
  withdrawn: "Withdrawn",
};

const APPLICATION_TONE: Record<ApplicationStatus, string> = {
  applied: "bg-accent text-accent-foreground",
  screened: "bg-accent text-accent-foreground",
  interviewing: "bg-brand-soft text-brand",
  verification: "bg-warning-soft text-warning",
  offer: "bg-success-soft text-success",
  hired: "bg-success-soft text-success",
  rejected: "bg-critical-soft text-critical",
  withdrawn: "bg-muted text-muted-foreground",
};

export function ApplicationStatusPill({ status }: { status: ApplicationStatus }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        APPLICATION_TONE[status]
      )}
    >
      {APPLICATION_LABEL[status]}
    </span>
  );
}

const VERIFICATION_LABEL: Record<VerificationStatus, string> = {
  unverified: "Unverified",
  pending: "Pending",
  verified: "Verified",
  failed: "Failed",
};

const VERIFICATION_TONE: Record<VerificationStatus, string> = {
  unverified: "bg-muted text-muted-foreground",
  pending: "bg-warning-soft text-warning",
  verified: "bg-success-soft text-success",
  failed: "bg-critical-soft text-critical",
};

export function VerificationStatusPill({ status }: { status: VerificationStatus }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        VERIFICATION_TONE[status]
      )}
    >
      {VERIFICATION_LABEL[status]}
    </span>
  );
}
