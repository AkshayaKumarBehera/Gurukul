import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiClient } from "@/lib/api-client";
import { mapProfileResponse } from "@/lib/mappers";
import type { ApiProfile } from "@/lib/api-types";

async function fetchMyProfile() {
  const profile = await apiClient.get<ApiProfile>("/profile/me");
  return mapProfileResponse(profile);
}

export function useProfileQuery() {
  return useQuery({
    queryKey: ["profile", "me"],
    queryFn: fetchMyProfile,
  });
}

interface UpdateHeadlinePayload {
  headline: string;
}

export function useUpdateHeadlineMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ headline }: UpdateHeadlinePayload) => {
      const profile = await apiClient.put<ApiProfile>("/profile/me", { headline });
      return mapProfileResponse(profile);
    },
    onSuccess: (profile) => {
      queryClient.setQueryData(["profile", "me"], profile);
    },
  });
}
