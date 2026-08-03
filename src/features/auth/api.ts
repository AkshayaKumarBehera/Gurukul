import { apiClient } from "@/lib/api-client";
import { tokenStore } from "@/lib/token-store";
import { mapApiUser, type AuthUser } from "@/lib/mappers";
import type { ApiAuthResponse, ApiUser } from "@/lib/api-types";

export interface SignupPayload {
  fullName: string;
  email: string;
  password: string;
  role: "CANDIDATE" | "INSTITUTION_ADMIN";
  institutionName?: string;
  institutionType?: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

async function persistAuthResponse(response: ApiAuthResponse): Promise<AuthUser> {
  tokenStore.setTokens(response.accessToken, response.refreshToken);
  const user = mapApiUser(response.user);
  tokenStore.setRoles(user.roles);
  return user;
}

export async function signup(payload: SignupPayload): Promise<AuthUser> {
  const response = await apiClient.post<ApiAuthResponse>("/auth/signup", payload, { skipAuth: true });
  return persistAuthResponse(response);
}

export async function login(payload: LoginPayload): Promise<AuthUser> {
  const response = await apiClient.post<ApiAuthResponse>("/auth/login", payload, { skipAuth: true });
  return persistAuthResponse(response);
}

export async function fetchCurrentUser(): Promise<AuthUser> {
  const user = await apiClient.get<ApiUser>("/auth/me");
  return mapApiUser(user);
}

export async function logout(): Promise<void> {
  const refreshToken = tokenStore.getRefreshToken();
  tokenStore.clear();
  if (!refreshToken) return;
  try {
    await apiClient.post("/auth/logout", { refreshToken }, { skipAuth: true });
  } catch {
    // Token's already cleared client-side; a failed server-side revoke isn't worth surfacing.
  }
}
