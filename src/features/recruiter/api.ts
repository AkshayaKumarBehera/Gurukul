import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiClient } from "@/lib/api-client";
import type { ApiApplication, ApiInterview, ApiPage, ApiRequisition } from "@/lib/api-types";

/**
 * Recruiter portal ATS surface. Deliberately fetches the raw Api* DTOs
 * (uppercase backend enum strings, every field) rather than mapping through
 * `mapRequisitionToJob`/`mapApplicationResponse` (src/lib/mappers.ts) the way
 * features/employer/api.ts and features/jobs/api.ts do — those mappers lower-
 * case status into the candidate-facing `Job`/`Application` domain types and
 * drop admin-only fields (assignedRecruiterId, closedAt). The recruiter
 * pipeline needs the exact backend status strings to drive the transition
 * lookup tables below, and needs those admin-only fields, so it stays in
 * Api*-shape end to end instead of round-tripping through the candidate types.
 */

const RECRUITER_KEY = "recruiter" as const;

// ---------------------------------------------------------------------------
// Legal-transition lookup tables — mirror the backend state machines exactly
// (backend/hiring-service/.../service/{Requisition,Application}StateMachine.java)
// so the UI never even offers an illegal move. The 400 from the backend is
// still handled (see mutations below) as defense-in-depth against races.
// ---------------------------------------------------------------------------

/**
 * Same transitions as RequisitionStateMachine, minus every "-> PUBLISHED"
 * edge: PATCH /requisitions/{id}/status explicitly rejects that target and
 * requires the dedicated /requisitions/{id}/publish endpoint instead (an
 * existing employer-portal flow, not built here). So DRAFT can only offer
 * PENDING_APPROVAL, PENDING_APPROVAL can only offer DRAFT, and ON_HOLD can
 * only offer CLOSED via this UI — re-publishing from ON_HOLD is out of scope.
 */
export const REQUISITION_STATUS_TRANSITIONS: Record<string, string[]> = {
  DRAFT: ["PENDING_APPROVAL"],
  PENDING_APPROVAL: ["DRAFT"],
  PUBLISHED: ["ON_HOLD", "CLOSED", "FILLED"],
  ON_HOLD: ["CLOSED"],
  CLOSED: [],
  FILLED: [],
};

/** Mirrors ApplicationStateMachine exactly — no carve-outs needed here. */
export const APPLICATION_STATUS_TRANSITIONS: Record<string, string[]> = {
  APPLIED: ["SCREENED", "REJECTED", "WITHDRAWN"],
  SCREENED: ["INTERVIEWING", "REJECTED", "WITHDRAWN"],
  INTERVIEWING: ["VERIFICATION", "OFFER", "REJECTED", "WITHDRAWN"],
  VERIFICATION: ["OFFER", "REJECTED", "WITHDRAWN"],
  OFFER: ["HIRED", "REJECTED", "WITHDRAWN"],
  HIRED: [],
  REJECTED: [],
  WITHDRAWN: [],
};

/**
 * Mirrors InterviewService's ALLOWED_TRANSITIONS, minus "-> RESCHEDULED":
 * rescheduling goes through the dedicated PATCH /interviews/{id} form (full
 * scheduledAt/duration/mode payload), not the bare status endpoint, so the
 * "mark as..." action list here only ever offers the two terminal states.
 */
export const INTERVIEW_STATUS_TRANSITIONS: Record<string, string[]> = {
  SCHEDULED: ["COMPLETED", "CANCELLED"],
  RESCHEDULED: ["COMPLETED", "CANCELLED"],
  COMPLETED: [],
  CANCELLED: [],
};

// ---------------------------------------------------------------------------
// Requisitions
// ---------------------------------------------------------------------------

export function useInstitutionRequisitionsQuery(
  institutionId: string | null | undefined,
  page = 0,
  size = 20
) {
  return useQuery({
    queryKey: [RECRUITER_KEY, "requisitions", institutionId, page, size],
    queryFn: () =>
      apiClient.get<ApiPage<ApiRequisition>>(
        `/institutions/${institutionId}/requisitions?page=${page}&size=${size}`
      ),
    enabled: !!institutionId,
  });
}

export function useRequisitionQuery(id: string | null | undefined) {
  return useQuery({
    queryKey: [RECRUITER_KEY, "requisition", id],
    queryFn: () => apiClient.get<ApiRequisition>(`/requisitions/${id}`),
    enabled: !!id,
  });
}

export function useUpdateRequisitionStatusMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status }: { id: string; status: string }) =>
      apiClient.patch<ApiRequisition>(`/requisitions/${id}/status`, { status }),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: [RECRUITER_KEY, "requisitions"] });
      queryClient.invalidateQueries({ queryKey: [RECRUITER_KEY, "requisition", variables.id] });
    },
  });
}

// ---------------------------------------------------------------------------
// Applications (the ATS pipeline for one requisition)
// ---------------------------------------------------------------------------

export function useRequisitionApplicationsQuery(
  requisitionId: string | null | undefined,
  page = 0,
  size = 20
) {
  return useQuery({
    queryKey: [RECRUITER_KEY, "applications", requisitionId, page, size],
    queryFn: () =>
      apiClient.get<ApiPage<ApiApplication>>(
        `/requisitions/${requisitionId}/applications?page=${page}&size=${size}`
      ),
    enabled: !!requisitionId,
  });
}

/** No aggregate "applicants across every requisition" endpoint exists — same
 *  constraint noted in features/employer/api.ts. Reused here for the
 *  dashboard's "Total Applicants" KPI at demo scale (page 0/size 1 per
 *  requisition just to read `totalElements`). */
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
    queryKey: [RECRUITER_KEY, "applicant-count", requisitionIds],
    queryFn: () => fetchApplicantCounts(requisitionIds as string[]),
    enabled: !!requisitionIds && requisitionIds.length > 0,
  });
}

export function useUpdateApplicationStatusMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status, note }: { id: string; status: string; note?: string }) =>
      apiClient.patch<ApiApplication>(`/applications/${id}/status`, { status, note }),
    onSuccess: (data) => {
      queryClient.invalidateQueries({
        queryKey: [RECRUITER_KEY, "applications", data.requisitionId],
      });
    },
  });
}

export function useBulkUpdateApplicationStatusMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      applicationIds,
      status,
      note,
    }: {
      applicationIds: string[];
      status: string;
      note?: string;
    }) =>
      apiClient.patch<{ succeeded: string[]; failed: Record<string, string> }>(
        "/applications/bulk-status",
        { applicationIds, status, note }
      ),
    onSuccess: () => {
      // Bulk actions span an arbitrary set of applications, possibly across
      // requisitions in principle — invalidate every applications query
      // rather than trying to track which requisitionId(s) were touched.
      queryClient.invalidateQueries({ queryKey: [RECRUITER_KEY, "applications"] });
    },
  });
}

// ---------------------------------------------------------------------------
// Interviews
// ---------------------------------------------------------------------------

export function useApplicationInterviewsQuery(applicationId: string | null | undefined) {
  return useQuery({
    queryKey: [RECRUITER_KEY, "interviews", applicationId],
    queryFn: () => apiClient.get<ApiInterview[]>(`/applications/${applicationId}/interviews`),
    enabled: !!applicationId,
  });
}

export interface InterviewFormPayload {
  scheduledAt: string;
  durationMinutes: number;
  mode: string;
  location: string | null;
  meetingLink: string | null;
  interviewerUserIds: string[];
}

export function useScheduleInterviewMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      applicationId,
      ...body
    }: InterviewFormPayload & { applicationId: string }) =>
      apiClient.post<ApiInterview>(`/applications/${applicationId}/interviews`, body),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({
        queryKey: [RECRUITER_KEY, "interviews", variables.applicationId],
      });
    },
  });
}

export function useRescheduleInterviewMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      ...body
    }: InterviewFormPayload & { id: string; applicationId: string }) =>
      apiClient.patch<ApiInterview>(`/interviews/${id}`, body),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({
        queryKey: [RECRUITER_KEY, "interviews", variables.applicationId],
      });
    },
  });
}

export function useUpdateInterviewStatusMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      status,
      feedback,
      note,
    }: {
      id: string;
      applicationId: string;
      status: string;
      feedback?: string;
      note?: string;
    }) => apiClient.patch<ApiInterview>(`/interviews/${id}/status`, { status, feedback, note }),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({
        queryKey: [RECRUITER_KEY, "interviews", variables.applicationId],
      });
    },
  });
}
