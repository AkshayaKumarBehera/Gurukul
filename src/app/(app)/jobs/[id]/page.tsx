import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { MapPin, Briefcase, ShieldCheck } from "@phosphor-icons/react/dist/ssr";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { apiClient } from "@/lib/api-client";
import { mapRequisitionToJob } from "@/lib/mappers";
import { formatLocation } from "@/lib/utils";
import type { ApiPage, ApiRequisition } from "@/lib/api-types";
import type { Job } from "@/types";
import { ApplySheet } from "@/features/jobs/apply-sheet";

interface PageProps {
  params: Promise<{ id: string }>;
}

async function fetchJob(id: string): Promise<Job | undefined> {
  try {
    const requisition = await apiClient.get<ApiRequisition>(`/jobs/${id}`, { skipAuth: true });
    return mapRequisitionToJob(requisition);
  } catch {
    return undefined;
  }
}

async function fetchSimilarJobs(excludingId: string): Promise<Job[]> {
  const page = await apiClient.get<ApiPage<ApiRequisition>>("/jobs?size=4", { skipAuth: true });
  return page.items.filter((r) => r.id !== excludingId).map(mapRequisitionToJob).slice(0, 3);
}

export async function generateMetadata({ params }: PageProps): Promise<Metadata> {
  const { id } = await params;
  const job = await fetchJob(id);
  return { title: job ? job.title : "Job not found" };
}

export default async function JobDetailsPage({ params }: PageProps) {
  const { id } = await params;
  const job = await fetchJob(id);
  if (!job) notFound();

  const similar = await fetchSimilarJobs(job.id);

  return (
    <>
      <AppTopbar title="Job Details" />
      <div className="mx-auto max-w-5xl p-4 pb-24 md:p-8 md:pb-8">
        <nav aria-label="Breadcrumb" className="mb-4 text-sm text-muted-foreground">
          <Link href="/jobs" className="hover:text-foreground">
            Jobs
          </Link>
          <span className="mx-2">/</span>
          <span className="text-foreground">{job.title}</span>
        </nav>

        <div className="grid gap-6 md:grid-cols-3">
          <div className="md:col-span-2">
            <h2 className="font-serif text-2xl font-bold">{job.title}</h2>
            <p className="mt-1 text-muted-foreground">
              {job.institution.displayName}
              {job.institution.city && ` · ${formatLocation(job.institution.city, job.institution.state)}`}
            </p>
            <div className="mt-3 flex flex-wrap gap-2 text-xs">
              <span className="inline-flex items-center gap-1 rounded-full bg-accent px-2.5 py-1 text-accent-foreground">
                <Briefcase size={14} /> {job.engagementType}
              </span>
              {job.institution.verified && (
                <span className="inline-flex items-center gap-1 rounded-full bg-success-soft px-2.5 py-1 text-success">
                  <ShieldCheck size={14} weight="fill" /> Verified institution
                </span>
              )}
              {job.eligibilityBody && (
                <span className="inline-flex items-center gap-1 rounded-full bg-accent px-2.5 py-1 text-accent-foreground">
                  {job.eligibilityBody} eligible
                </span>
              )}
            </div>

            <Tabs defaultValue="description" className="mt-6">
              <TabsList>
                <TabsTrigger value="description">Description</TabsTrigger>
                <TabsTrigger value="requirements">Requirements</TabsTrigger>
                <TabsTrigger value="institution">About Institution</TabsTrigger>
              </TabsList>
              <TabsContent value="description" className="prose-sm mt-4 text-sm leading-relaxed text-foreground">
                {job.description}
              </TabsContent>
              <TabsContent value="requirements" className="mt-4 text-sm leading-relaxed text-foreground">
                <ul className="list-disc space-y-1 pl-5">
                  <li>{job.minQualification}</li>
                  <li>Subject specialization in {job.subject}</li>
                  <li>{job.vacancies} vacanc{job.vacancies === 1 ? "y" : "ies"} available</li>
                </ul>
              </TabsContent>
              <TabsContent value="institution" className="mt-4 text-sm leading-relaxed text-foreground">
                {job.institution.displayName} is a {job.institution.institutionType.toLowerCase()}
                {job.institution.city && ` located in ${formatLocation(job.institution.city, job.institution.state)}`}
                {job.institution.verified ? " with a verified Gurukul institution profile." : "."}
              </TabsContent>
            </Tabs>
          </div>

          <div className="flex flex-col gap-4">
            <div className="hidden md:block">
              <ApplySheet job={job} />
            </div>
            <Card className="gap-2 p-5">
              <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Institution
              </p>
              <p className="font-serif font-semibold">{job.institution.displayName}</p>
              {job.institution.city && (
                <p className="flex items-center gap-1 text-sm text-muted-foreground">
                  <MapPin size={14} /> {formatLocation(job.institution.city, job.institution.state)}
                </p>
              )}
            </Card>
            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Similar roles
              </p>
              <div className="flex flex-col gap-2">
                {similar.map((s) => (
                  <Link
                    key={s.id}
                    href={`/jobs/${s.id}`}
                    className="rounded-md border border-border p-3 text-sm hover:border-brand"
                  >
                    <p className="font-medium">{s.title}</p>
                    <p className="text-xs text-muted-foreground">{s.institution.displayName}</p>
                  </Link>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Sticky mobile Apply bar — the tab bar hides behind it, matching the iOS/Android spec's push-detail convention. */}
      <div className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-background p-3 md:hidden">
        <ApplySheet job={job} />
      </div>
    </>
  );
}
