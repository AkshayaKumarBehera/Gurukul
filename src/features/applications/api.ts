import { useQuery } from "@tanstack/react-query";
import { apiClient } from "@/lib/api-client";
import { mapApplicationResponse } from "@/lib/mappers";
import type { ApiApplication, ApiPage } from "@/lib/api-types";
import type { Application } from "@/types";

async function fetchApplications(): Promise<Application[]> {
  const page = await apiClient.get<ApiPage<ApiApplication>>("/applications?size=100");
  return page.items.map(mapApplicationResponse);
}

export function useApplicationsQuery() {
  return useQuery({
    queryKey: ["applications"],
    queryFn: fetchApplications,
  });
}
