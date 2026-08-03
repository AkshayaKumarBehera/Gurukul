"use client";

import Link from "next/link";
import { Progress } from "@/components/ui/progress";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { Button } from "@/components/ui/button";
import { JobCard } from "@/components/shared/job-card";
import { useAppSelector } from "@/store/hooks";
import { useJobsQuery } from "@/features/jobs/api";
import { useApplicationsQuery } from "@/features/applications/api";
import { useProfileQuery } from "@/features/profile/api";

export function CandidateDashboard() {
  const user = useAppSelector((s) => s.auth.user);
  const { data: jobs, isLoading: jobsLoading } = useJobsQuery();
  const { data: apps } = useApplicationsQuery();
  const { data: profile } = useProfileQuery();

  const firstName = (user?.fullName ?? "there").split(" ")[0];
  const active = apps?.filter((a) => !["rejected", "withdrawn", "hired"].includes(a.status)).length ?? 0;
  const interviewing = apps?.filter((a) => a.status === "interviewing").length ?? 0;
  const offers = apps?.filter((a) => a.status === "offer").length ?? 0;
  const profileCompleteness = profile?.profileCompleteness ?? 0;

  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-6 p-4 md:p-8">
      <Card className="gap-3 p-6">
        <h2 className="font-serif text-xl font-semibold">Good to see you, {firstName}</h2>
        <div className="flex items-center gap-3">
          <Progress value={profileCompleteness} className="h-2" />
          <span className="whitespace-nowrap font-mono text-sm text-muted-foreground">
            {profileCompleteness}% complete
          </span>
        </div>
        <Button
          variant="link"
          className="h-auto self-start p-0"
          nativeButton={false}
          render={<Link href="/profile">Finish your profile →</Link>}
        />
      </Card>

      <div className="grid grid-cols-3 gap-3">
        <Card className="items-center gap-1 p-4 text-center">
          <span className="font-mono text-2xl font-bold tabular-nums">{active}</span>
          <span className="text-xs text-muted-foreground">Active</span>
        </Card>
        <Card className="items-center gap-1 p-4 text-center">
          <span className="font-mono text-2xl font-bold tabular-nums">{interviewing}</span>
          <span className="text-xs text-muted-foreground">Interviewing</span>
        </Card>
        <Card className="items-center gap-1 p-4 text-center">
          <span className="font-mono text-2xl font-bold tabular-nums">{offers}</span>
          <span className="text-xs text-muted-foreground">Offers</span>
        </Card>
      </div>

      <section>
        <div className="mb-3 flex items-center justify-between">
          <h2 className="font-serif text-lg font-semibold">Recommended for you</h2>
          <Button
            variant="link"
            className="h-auto p-0"
            nativeButton={false}
            render={<Link href="/jobs">See all →</Link>}
          />
        </div>
        <div className="flex flex-col gap-3">
          {jobsLoading
            ? Array.from({ length: 3 }).map((_, i) => <Skeleton key={i} className="h-32 rounded-md" />)
            : jobs?.slice(0, 3).map((job) => <JobCard key={job.id} job={job} />)}
        </div>
      </section>
    </div>
  );
}
