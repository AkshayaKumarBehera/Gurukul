/**
 * Where to land a user right after login/signup, based on their role(s).
 * Backend roles today: CANDIDATE, INSTITUTION_ADMIN, PLATFORM_OPS, and
 * RECRUITER (landing from a parallel track — this checks for the string
 * unconditionally, no need to wait on that work).
 *
 * Precedence matters if a user somehow ends up with multiple roles
 * (shouldn't happen given current signup flows, but be defensive): platform
 * oversight outranks day-to-day recruiting outranks institution admin
 * outranks the candidate default.
 */
export function resolvePortalHome(roles: string[]): string {
  if (roles.includes("PLATFORM_OPS")) return "/admin/dashboard";
  if (roles.includes("RECRUITER")) return "/recruiter/dashboard";
  if (roles.includes("INSTITUTION_ADMIN")) return "/employer/dashboard";
  return "/dashboard";
}
