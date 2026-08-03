import { NextResponse, type NextRequest } from "next/server";
import { ROLES_COOKIE_KEY } from "@/lib/token-store";

/**
 * UX-level route gating only — NOT a security boundary.
 *
 * This is Next.js's edge middleware, using the current `proxy.ts` file
 * convention (the `middleware.ts` name is deprecated as of Next 16, though
 * the mechanism — a function that runs at the edge before a matched request
 * reaches a route — is unchanged).
 *
 * Tokens live in localStorage (see `src/lib/token-store.ts`), which this
 * runs at the edge, before any client JS executes, and so cannot read. What
 * it *can* read is `gurukul.roles`, a small, non-httpOnly cookie that
 * mirrors the user's role strings (never a token) and is set/cleared
 * alongside the localStorage tokens on login/signup/bootstrap/logout.
 *
 * The backend independently enforces real authorization on every request
 * via `UserPrincipal.hasRole()`. This proxy only exists so a logged-out user
 * (or one with the wrong role) gets bounced to `/login` before a page
 * flashes on screen, instead of relying solely on client-side redirects —
 * a nicer experience, not a guarantee. Someone could clear/forge this cookie
 * client-side and the proxy would let the request through; the backend
 * would still reject the actual API calls.
 *
 * There is no bootstrapping race to worry about here: the client-side
 * `auth.bootstrapping` Redux flag governs client-rendered UI (e.g. showing
 * a spinner while `GET /auth/me` resolves) and is not readable at the edge
 * anyway. This proxy only ever sees the cookie, which is set the moment a
 * login/signup succeeds — a user with no cookie simply has no session to
 * gate, so this redirects to `/login` cleanly with no loop.
 */

type Role = "CANDIDATE" | "INSTITUTION_ADMIN" | "PLATFORM_OPS" | "RECRUITER";

interface RoleGatedRoute {
  prefix: string;
  role: Role;
}

/** Portals that require one specific role. */
const ROLE_GATED_ROUTES: RoleGatedRoute[] = [
  { prefix: "/admin", role: "PLATFORM_OPS" },
  { prefix: "/recruiter", role: "RECRUITER" },
  { prefix: "/employer", role: "INSTITUTION_ADMIN" },
];

/**
 * Candidate app routes (the `(app)` route group — that route group segment
 * doesn't appear in the URL, these resolve to bare top-level paths). These
 * only require *some* authenticated session rather than a specific role,
 * mirroring `resolvePortalHome`'s fallback semantics where `/dashboard` is
 * the default landing spot for any role that isn't otherwise matched.
 */
const CANDIDATE_ROUTE_PREFIXES = [
  "/dashboard",
  "/jobs",
  "/applications",
  "/messages",
  "/notifications",
  "/profile",
];

function matchesPrefix(pathname: string, prefix: string) {
  return pathname === prefix || pathname.startsWith(`${prefix}/`);
}

export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const rolesCookie = request.cookies.get(ROLES_COOKIE_KEY)?.value;
  const roles = rolesCookie ? rolesCookie.split(",").filter(Boolean) : [];

  const gatedRoute = ROLE_GATED_ROUTES.find((route) => matchesPrefix(pathname, route.prefix));
  if (gatedRoute) {
    if (!roles.includes(gatedRoute.role)) {
      return NextResponse.redirect(new URL("/login", request.url));
    }
    return NextResponse.next();
  }

  const isCandidateRoute = CANDIDATE_ROUTE_PREFIXES.some((prefix) => matchesPrefix(pathname, prefix));
  if (isCandidateRoute && roles.length === 0) {
    return NextResponse.redirect(new URL("/login", request.url));
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    "/admin/:path*",
    "/recruiter/:path*",
    "/employer/:path*",
    "/dashboard/:path*",
    "/jobs/:path*",
    "/applications/:path*",
    "/messages/:path*",
    "/notifications/:path*",
    "/profile/:path*",
  ],
};
