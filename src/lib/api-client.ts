import { tokenStore } from "./token-store";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

/** Mirrors the backend's ApiResponse<T> envelope (common.dto.ApiResponse). */
interface ApiEnvelope<T> {
  success: boolean;
  data: T;
  message?: string;
  timestamp: string;
}

interface FieldError {
  field: string;
  message: string;
}

/** Mirrors the backend's ErrorResponse (common.exception.ErrorResponse). */
interface ErrorEnvelope {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  correlationId: string;
  fieldErrors?: FieldError[];
}

export class ApiError extends Error {
  status: number;
  fieldErrors?: FieldError[];

  constructor(envelope: ErrorEnvelope) {
    super(envelope.message);
    this.name = "ApiError";
    this.status = envelope.status;
    this.fieldErrors = envelope.fieldErrors;
  }
}

/** A single readable line for a toast — the first field error if present, else the top-level message. */
export function getErrorMessage(error: unknown, fallback = "Something went wrong. Please try again."): string {
  if (error instanceof ApiError) {
    return error.fieldErrors?.[0]?.message ?? error.message ?? fallback;
  }
  return fallback;
}

interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  /** Skip attaching the Authorization header — for /auth/login, /auth/signup, /auth/refresh. */
  skipAuth?: boolean;
  /** Skip the refresh-and-retry-once dance on a 401 — used by the refresh call itself. */
  skipRefreshRetry?: boolean;
}

/** Only one refresh call in flight at a time — concurrent 401s all await the same promise. */
let refreshInFlight: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = tokenStore.getRefreshToken();
  if (!refreshToken) return null;

  if (!refreshInFlight) {
    refreshInFlight = (async () => {
      try {
        const response = await rawFetch("/auth/refresh", {
          method: "POST",
          body: { refreshToken },
          skipAuth: true,
          skipRefreshRetry: true,
        });
        const { accessToken, refreshToken: newRefreshToken } = response as {
          accessToken: string;
          refreshToken: string;
        };
        tokenStore.setTokens(accessToken, newRefreshToken);
        return accessToken;
      } catch {
        tokenStore.clear();
        return null;
      } finally {
        refreshInFlight = null;
      }
    })();
  }
  return refreshInFlight;
}

async function rawFetch(path: string, options: RequestOptions = {}): Promise<unknown> {
  const { body, skipAuth, skipRefreshRetry, headers, ...rest } = options;

  const requestHeaders = new Headers(headers);
  requestHeaders.set("Content-Type", "application/json");
  requestHeaders.set("Accept", "application/json");

  if (!skipAuth) {
    const accessToken = tokenStore.getAccessToken();
    if (accessToken) requestHeaders.set("Authorization", `Bearer ${accessToken}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...rest,
    headers: requestHeaders,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  // 204 No Content (e.g. logout) has no body to parse.
  const text = await response.text();
  const json = text ? JSON.parse(text) : null;

  if (!response.ok) {
    if (response.status === 401 && !skipAuth && !skipRefreshRetry) {
      const newAccessToken = await refreshAccessToken();
      if (newAccessToken) {
        return rawFetch(path, { ...options, skipRefreshRetry: true });
      }
    }
    throw new ApiError(
      json ?? {
        timestamp: new Date().toISOString(),
        status: response.status,
        error: response.statusText,
        message: response.statusText,
        path,
        correlationId: "",
      }
    );
  }

  return (json as ApiEnvelope<unknown> | null)?.data;
}

export const apiClient = {
  get<T>(path: string, options?: RequestOptions): Promise<T> {
    return rawFetch(path, { ...options, method: "GET" }) as Promise<T>;
  },
  post<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return rawFetch(path, { ...options, method: "POST", body }) as Promise<T>;
  },
  put<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return rawFetch(path, { ...options, method: "PUT", body }) as Promise<T>;
  },
  patch<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return rawFetch(path, { ...options, method: "PATCH", body }) as Promise<T>;
  },
  delete<T>(path: string, options?: RequestOptions): Promise<T> {
    return rawFetch(path, { ...options, method: "DELETE" }) as Promise<T>;
  },
};
