import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/lib/api-client";
import { mapRequisitionToJob } from "@/lib/mappers";
import type {
  ApiApplication,
  ApiPage,
  ApiRequisition,
  ApiSubscription,
  ApiSubscriptionPlan,
} from "@/lib/api-types";
import type { Job } from "@/types";

async function fetchInstitutionRequisitions(institutionId: string): Promise<Job[]> {
  const page = await apiClient.get<ApiPage<ApiRequisition>>(
    `/institutions/${institutionId}/requisitions?size=100`
  );
  return page.items.map(mapRequisitionToJob);
}

export function useInstitutionRequisitionsQuery(institutionId: string | null | undefined) {
  return useQuery({
    queryKey: ["employer", "requisitions", institutionId],
    queryFn: () => fetchInstitutionRequisitions(institutionId as string),
    enabled: !!institutionId,
  });
}

/** No aggregate "applicants for this institution" endpoint exists yet — only
 *  per-requisition listing — so the dashboard's total is the sum across every
 *  requisition. Fine at demo scale; would need a real aggregate endpoint
 *  once an institution has more than a handful of open requisitions. */
async function fetchApplicantCounts(requisitionIds: string[]): Promise<number> {
  const counts = await Promise.all(
    requisitionIds.map(async (id) => {
      const page = await apiClient.get<ApiPage<ApiApplication>>(
        `/requisitions/${id}/applications?size=1`
      );
      return page.totalElements;
    })
  );
  return counts.reduce((sum, count) => sum + count, 0);
}

export function useInstitutionApplicantCountQuery(requisitionIds: string[] | undefined) {
  return useQuery({
    queryKey: ["employer", "applicant-count", requisitionIds],
    queryFn: () => fetchApplicantCounts(requisitionIds as string[]),
    enabled: !!requisitionIds && requisitionIds.length > 0,
  });
}

/** Any authenticated user may browse plans — no institution scoping, no role restriction. */
async function fetchSubscriptionPlans(): Promise<ApiSubscriptionPlan[]> {
  return apiClient.get<ApiSubscriptionPlan[]>("/subscription-plans");
}

export function useSubscriptionPlansQuery() {
  return useQuery({
    queryKey: ["employer", "subscription-plans"],
    queryFn: fetchSubscriptionPlans,
  });
}

/** "No subscription yet" is a legitimate, common state — not an error to
 *  surface in a toast. SubscriptionService.getForInstitution throws
 *  ResourceNotFoundException (=> a 404 ApiError) when the institution has
 *  never subscribed to a plan, so that one status is swallowed to `null`
 *  here; anything else (403 wrong institution, 500, network) still throws
 *  for the caller to handle. */
async function fetchInstitutionSubscription(institutionId: string): Promise<ApiSubscription | null> {
  try {
    return await apiClient.get<ApiSubscription>(`/institutions/${institutionId}/billing/subscription`);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null;
    throw error;
  }
}

export function useInstitutionSubscriptionQuery(institutionId: string | null | undefined) {
  return useQuery({
    queryKey: ["employer", "subscription", institutionId],
    queryFn: () => fetchInstitutionSubscription(institutionId as string),
    enabled: !!institutionId,
  });
}

/** Returns the real SubscriptionResponse (status starts TRIALING) — see
 *  billing-view.tsx's copy for why there's no Razorpay checkout redirect
 *  here (no live Razorpay keys configured in this environment). */
export function useSubscribeMutation(institutionId: string | null | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (planId: string) =>
      apiClient.post<ApiSubscription>(`/institutions/${institutionId}/billing/subscribe`, { planId }),
    onSuccess: (subscription) => {
      queryClient.setQueryData(["employer", "subscription", institutionId], subscription);
    },
  });
}

export function useCancelSubscriptionMutation(institutionId: string | null | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (reason: string) =>
      apiClient.post<ApiSubscription>(`/institutions/${institutionId}/billing/cancel`, { reason }),
    onSuccess: (subscription) => {
      queryClient.setQueryData(["employer", "subscription", institutionId], subscription);
    },
  });
}
