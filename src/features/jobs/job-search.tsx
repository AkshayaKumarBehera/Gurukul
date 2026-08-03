"use client";

import { useMemo, useState } from "react";
import { MagnifyingGlass } from "@phosphor-icons/react";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { Button } from "@/components/ui/button";
import { JobCard } from "@/components/shared/job-card";
import { useJobsQuery } from "./api";
import type { EngagementType } from "@/types";

const ENGAGEMENT_FILTERS: { value: EngagementType | "all"; label: string }[] = [
  { value: "all", label: "All types" },
  { value: "permanent", label: "Permanent" },
  { value: "visiting", label: "Visiting" },
  { value: "guest", label: "Guest" },
  { value: "contract", label: "Contract" },
];

export function JobSearch() {
  const [search, setSearch] = useState("");
  const [engagement, setEngagement] = useState<EngagementType | "all">("all");
  const { data: jobs, isLoading, isFetching } = useJobsQuery(search);

  const filtered = useMemo(() => {
    if (!jobs) return [];
    if (engagement === "all") return jobs;
    return jobs.filter((job) => job.engagementType === engagement);
  }, [jobs, engagement]);

  return (
    <div className="mx-auto flex max-w-6xl gap-6 p-4 md:p-8">
      <aside className="hidden w-56 shrink-0 flex-col gap-1 lg:flex">
        <h2 className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          Engagement type
        </h2>
        {ENGAGEMENT_FILTERS.map((filter) => (
          <Button
            key={filter.value}
            variant={engagement === filter.value ? "secondary" : "ghost"}
            className="justify-start"
            onClick={() => setEngagement(filter.value)}
            aria-pressed={engagement === filter.value}
          >
            {filter.label}
          </Button>
        ))}
      </aside>

      <div className="flex-1">
        <div className="relative mb-4">
          <MagnifyingGlass
            size={18}
            className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground"
          />
          <label htmlFor="job-search-input" className="sr-only">
            Search jobs by subject, title, or institution
          </label>
          <Input
            id="job-search-input"
            placeholder="Search subjects, titles, institutions…"
            className="pl-9"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        <p className="mb-3 text-sm text-muted-foreground" aria-live="polite">
          {isLoading ? "Searching…" : `${filtered.length} result${filtered.length === 1 ? "" : "s"}`}
        </p>

        <div className="flex flex-col gap-3">
          {isLoading || isFetching
            ? Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-32 rounded-md" />)
            : filtered.map((job) => <JobCard key={job.id} job={job} />)}
          {!isLoading && !isFetching && filtered.length === 0 && (
            <p className="rounded-md border border-dashed border-border p-8 text-center text-sm text-muted-foreground">
              No roles match your filters yet. Try a different subject or clear your search.
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
