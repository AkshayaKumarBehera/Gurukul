"use client";

import Link from "next/link";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { ApplicationStatusPill } from "@/components/shared/status-pill";
import { MatchScoreBadge } from "@/components/shared/match-score-badge";
import { useApplicationsQuery } from "./api";
import type { Application, ApplicationStatus } from "@/types";

const GROUPS: { value: string; label: string; statuses: ApplicationStatus[] }[] = [
  { value: "active", label: "Active", statuses: ["applied", "screened", "verification"] },
  { value: "interviewing", label: "Interviews", statuses: ["interviewing"] },
  { value: "offers", label: "Offers", statuses: ["offer", "hired"] },
  { value: "archived", label: "Archived", statuses: ["rejected", "withdrawn"] },
];

function ApplicationRow({ application }: { application: Application }) {
  return (
    <Card className="flex-row items-center justify-between gap-4 p-4">
      <div className="min-w-0 flex-1">
        <Link
          href={`/jobs/${application.job.id}`}
          className="truncate font-medium text-foreground hover:underline"
        >
          {application.job.title}
        </Link>
        <p className="truncate text-sm text-muted-foreground">{application.job.institution.displayName}</p>
      </div>
      {typeof application.matchScore === "number" && <MatchScoreBadge score={application.matchScore} />}
      <ApplicationStatusPill status={application.status} />
    </Card>
  );
}

export function ApplicationsList() {
  const { data, isLoading } = useApplicationsQuery();

  return (
    <div className="mx-auto max-w-3xl p-4 md:p-8">
      <Tabs defaultValue="active">
        <TabsList className="mb-4 w-full sm:w-auto">
          {GROUPS.map((g) => (
            <TabsTrigger key={g.value} value={g.value}>
              {g.label}
            </TabsTrigger>
          ))}
        </TabsList>
        {GROUPS.map((g) => (
          <TabsContent key={g.value} value={g.value} className="flex flex-col gap-3">
            {isLoading ? (
              Array.from({ length: 2 }).map((_, i) => <Skeleton key={i} className="h-16 rounded-md" />)
            ) : (
              <>
                {data
                  ?.filter((a) => g.statuses.includes(a.status))
                  .map((a) => (
                    <ApplicationRow key={a.id} application={a} />
                  ))}
                {data?.filter((a) => g.statuses.includes(a.status)).length === 0 && (
                  <p className="rounded-md border border-dashed border-border p-8 text-center text-sm text-muted-foreground">
                    Nothing here yet.
                  </p>
                )}
              </>
            )}
          </TabsContent>
        ))}
      </Tabs>
    </div>
  );
}
