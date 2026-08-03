/**
 * Access/refresh tokens live in localStorage, not cookies — this is a
 * bearer-token API (Authorization header), not a cookie-session one. Every
 * read is SSR-safe (falls back to null when `window` isn't there) since
 * Next.js renders these components on the server first.
 *
 * There is one exception: `ROLES_COOKIE_KEY` below. `src/proxy.ts` (Next.js's
 * edge middleware convention) runs at the edge and cannot read localStorage,
 * so we mirror just the role strings (never a token) into a small,
 * non-httpOnly cookie purely so it can make UX-level redirect decisions. See
 * `src/proxy.ts` for the read side and why this is not a security boundary.
 */
const ACCESS_TOKEN_KEY = "gurukul.accessToken";
const REFRESH_TOKEN_KEY = "gurukul.refreshToken";
export const ROLES_COOKIE_KEY = "gurukul.roles";
const ROLES_COOKIE_MAX_AGE_DAYS = 30;

function isBrowser() {
  return typeof window !== "undefined";
}

function setCookie(name: string, value: string, maxAgeDays: number) {
  if (!isBrowser()) return;
  const maxAgeSeconds = maxAgeDays * 24 * 60 * 60;
  document.cookie = `${name}=${encodeURIComponent(value)}; path=/; max-age=${maxAgeSeconds}; SameSite=Lax`;
}

function removeCookie(name: string) {
  if (!isBrowser()) return;
  document.cookie = `${name}=; path=/; max-age=0; SameSite=Lax`;
}

export const tokenStore = {
  getAccessToken(): string | null {
    return isBrowser() ? window.localStorage.getItem(ACCESS_TOKEN_KEY) : null;
  },
  getRefreshToken(): string | null {
    return isBrowser() ? window.localStorage.getItem(REFRESH_TOKEN_KEY) : null;
  },
  setTokens(accessToken: string, refreshToken: string) {
    if (!isBrowser()) return;
    window.localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
    window.localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  },
  setAccessToken(accessToken: string) {
    if (!isBrowser()) return;
    window.localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
  },
  /**
   * Mirrors the user's roles into `gurukul.roles` for `middleware.ts` to
   * read. Call this whenever the roles a page can act on are (re)confirmed:
   * after login/signup, and after `GET /auth/me` rehydrates the session on
   * reload. Never put a token value in this cookie.
   */
  setRoles(roles: string[]) {
    setCookie(ROLES_COOKIE_KEY, roles.join(","), ROLES_COOKIE_MAX_AGE_DAYS);
  },
  clear() {
    if (!isBrowser()) return;
    window.localStorage.removeItem(ACCESS_TOKEN_KEY);
    window.localStorage.removeItem(REFRESH_TOKEN_KEY);
    removeCookie(ROLES_COOKIE_KEY);
  },
};
