import Link from "next/link";
import { MapPin, Briefcase, GraduationCap, BookmarkSimple } from "@phosphor-icons/react/dist/ssr";
import type { Job } from "@/types";
import { Card } from "@/components/ui/card";
import { formatLocation } from "@/lib/utils";
import { MatchScoreBadge } from "./match-score-badge";

const ENGAGEMENT_LABEL: Record<Job["engagementType"], string> = {
  permanent: "Permanent",
  visiting: "Visiting Faculty",
  guest: "Guest Faculty",
  contract: "Contract",
};

export function JobCard({ job }: { job: Job }) {
  return (
    <Card className="group relative gap-3 rounded-md border-border p-5 transition-all hover:-translate-y-0.5 hover:shadow-md">
      <button
        type="button"
        aria-label={`Save ${job.title}`}
        className="absolute right-4 top-4 rounded-md p-1.5 text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
      >
        <BookmarkSimple size={18} />
      </button>

      <div className="pr-8">
        <Link
          href={`/jobs/${job.id}`}
          className="font-serif text-lg font-semibold leading-snug text-foreground hover:underline"
        >
          {job.title}
        </Link>
        <p className="mt-1 text-sm text-muted-foreground">
          {job.institution.displayName}
          {job.institution.city && ` · ${formatLocation(job.institution.city, job.institution.state)}`}
        </p>
      </div>

      <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
        {job.institution.city && (
          <span className="inline-flex items-center gap-1 rounded-full bg-accent px-2.5 py-0.5 text-accent-foreground">
            <MapPin size={14} aria-hidden />
            {job.institution.city}
          </span>
        )}
        <span className="inline-flex items-center gap-1 rounded-full bg-accent px-2.5 py-0.5 text-accent-foreground">
          <Briefcase size={14} aria-hidden />
          {ENGAGEMENT_LABEL[job.engagementType]}
        </span>
        <span className="inline-flex items-center gap-1 rounded-full bg-accent px-2.5 py-0.5 text-accent-foreground">
          <GraduationCap size={14} aria-hidden />
          {job.subject}
        </span>
      </div>

      {typeof job.matchScore === "number" && (
        <div>
          <MatchScoreBadge score={job.matchScore} />
        </div>
      )}
    </Card>
  );
}
