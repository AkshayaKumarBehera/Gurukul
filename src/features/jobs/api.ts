import { useQuery } from "@tanstack/react-query";
import { apiClient } from "@/lib/api-client";
import { mapRequisitionToJob } from "@/lib/mappers";
import type { ApiPage, ApiRequisition } from "@/lib/api-types";
import type { Job } from "@/types";

/** No dedicated full-text search param on GET /jobs (that lives behind
 *  Elasticsearch at /search/jobs with a reduced response shape) — this
 *  fetches the published page and filters client-side, same as the mock
 *  data layer did, since a demo-sized job list makes that instant either way. */
async function fetchJobs(query?: string): Promise<Job[]> {
  const page = await apiClient.get<ApiPage<ApiRequisition>>("/jobs?size=100", { skipAuth: true });
  const jobs = page.items.map(mapRequisitionToJob);
  if (!query) return jobs;
  const q = query.toLowerCase();
  return jobs.filter(
    (job) =>
      job.title.toLowerCase().includes(q) ||
      job.subject.toLowerCase().includes(q) ||
      job.institution.displayName.toLowerCase().includes(q)
  );
}

async function fetchJobById(id: string): Promise<Job | undefined> {
  try {
    const requisition = await apiClient.get<ApiRequisition>(`/jobs/${id}`, { skipAuth: true });
    return mapRequisitionToJob(requisition);
  } catch {
    return undefined;
  }
}

export function useJobsQuery(query?: string) {
  return useQuery({
    queryKey: ["jobs", query ?? ""],
    queryFn: () => fetchJobs(query),
  });
}

export function useJobQuery(id: string) {
  return useQuery({
    queryKey: ["jobs", id],
    queryFn: () => fetchJobById(id),
  });
}
