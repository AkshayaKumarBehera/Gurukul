import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiClient } from "@/lib/api-client";
import type {
  ApiInstitution,
  ApiPage,
  ApiUser,
  ApiVerificationRequest,
} from "@/lib/api-types";

/** One of the verification-request lifecycle states the backend understands
 *  (com.gurukul.verification.entity.VerificationStatus). "ALL" is a
 *  frontend-only sentinel for "no status filter" — it's dropped before the
 *  request goes out, never sent to the backend. */
export type VerificationStatusFilter = "ALL" | "PENDING" | "IN_REVIEW" | "VERIFIED" | "REJECTED";

async function fetchInstitutions(page: number, size: number): Promise<ApiPage<ApiInstitution>> {
  return apiClient.get<ApiPage<ApiInstitution>>(`/institutions?page=${page}&size=${size}`);
}

export function useInstitutionsQuery(page: number, size: number) {
  return useQuery({
    queryKey: ["admin", "institutions", page, size],
    queryFn: () => fetchInstitutions(page, size),
  });
}

async function fetchUsers(page: number, size: number): Promise<ApiPage<ApiUser>> {
  return apiClient.get<ApiPage<ApiUser>>(`/users?page=${page}&size=${size}`);
}

export function useUsersQuery(page: number, size: number) {
  return useQuery({
    queryKey: ["admin", "users", page, size],
    queryFn: () => fetchUsers(page, size),
  });
}

async function fetchVerificationRequests(
  status: VerificationStatusFilter,
  page: number,
  size: number
): Promise<ApiPage<ApiVerificationRequest>> {
  const statusParam = status === "ALL" ? "" : `&status=${status}`;
  return apiClient.get<ApiPage<ApiVerificationRequest>>(
    `/verification-requests?page=${page}&size=${size}${statusParam}`
  );
}

/** Shared query key prefix so any mutation can invalidate every page/status
 *  variant of this list with a single partial-match invalidateQueries call. */
const VERIFICATION_REQUESTS_KEY = ["admin", "verification-requests"] as const;

export function useVerificationRequestsQuery(
  status: VerificationStatusFilter,
  page: number,
  size: number
) {
  return useQuery({
    queryKey: [...VERIFICATION_REQUESTS_KEY, status, page, size],
    queryFn: () => fetchVerificationRequests(status, page, size),
  });
}

async function approveVerificationRequest(id: string): Promise<ApiVerificationRequest> {
  return apiClient.post<ApiVerificationRequest>(`/verification-requests/${id}/approve`);
}

export function useApproveVerificationRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => approveVerificationRequest(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: VERIFICATION_REQUESTS_KEY });
    },
  });
}

async function rejectVerificationRequest(
  id: string,
  rejectionReason: string
): Promise<ApiVerificationRequest> {
  return apiClient.post<ApiVerificationRequest>(`/verification-requests/${id}/reject`, {
    rejectionReason,
  });
}

export function useRejectVerificationRequestMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, rejectionReason }: { id: string; rejectionReason: string }) =>
      rejectVerificationRequest(id, rejectionReason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: VERIFICATION_REQUESTS_KEY });
    },
  });
}
