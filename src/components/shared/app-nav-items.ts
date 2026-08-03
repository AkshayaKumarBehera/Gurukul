import type { Icon } from "@phosphor-icons/react";
import {
  House,
  MagnifyingGlass,
  Briefcase,
  ChatCircle,
  UserCircle,
  Kanban,
  UsersThree,
  CalendarCheck,
  ShieldCheck,
  FileText,
  CreditCard,
  Buildings,
} from "@phosphor-icons/react/dist/ssr";

export type Portal = "candidate" | "employer" | "recruiter" | "admin";

export interface NavItem {
  href: string;
  label: string;
  icon: Icon;
  disabled?: boolean;
}

/** Candidate portal — matches the 5-tab bottom nav from the iOS/Android specs. */
export const candidateNavItems: NavItem[] = [
  { href: "/dashboard", label: "Home", icon: House },
  { href: "/jobs", label: "Jobs", icon: MagnifyingGlass },
  { href: "/applications", label: "Applications", icon: Briefcase },
  { href: "/messages", label: "Messages", icon: ChatCircle },
  { href: "/profile", label: "Profile", icon: UserCircle },
];

/**
 * Employer portal — matches the Employer Dashboard IA from Prompt 2/5.
 * Only "Dashboard" is a built route in this pass; the rest render as
 * disabled preview items (see AppSidebar) rather than fake working links.
 */
export const employerNavItems: NavItem[] = [
  { href: "/employer/dashboard", label: "Dashboard", icon: House },
  { href: "/employer/dashboard", label: "Requisitions", icon: Kanban, disabled: true },
  { href: "/employer/dashboard", label: "Candidates", icon: UsersThree, disabled: true },
  { href: "/employer/dashboard", label: "Interviews", icon: CalendarCheck, disabled: true },
  { href: "/employer/dashboard", label: "Verification", icon: ShieldCheck, disabled: true },
  { href: "/employer/dashboard", label: "Reports", icon: FileText, disabled: true },
  { href: "/employer/billing", label: "Billing", icon: CreditCard },
];

/**
 * Recruiter portal (RECRUITER role) — day-to-day ATS/pipeline work. Only
 * "Dashboard" is a built route in this pass; the rest render as disabled
 * preview items (see AppSidebar), matching the employer pattern above.
 */
export const recruiterNavItems: NavItem[] = [
  { href: "/recruiter/dashboard", label: "Dashboard", icon: House },
  { href: "/recruiter/requisitions", label: "Requisitions", icon: Kanban },
  // Candidate pipeline + interview scheduling live inside each requisition's
  // detail page (/recruiter/requisitions/[id]) — no cross-requisition
  // aggregate endpoint exists yet, so these stay disabled rather than
  // pointing three nav items at the same list.
  { href: "/recruiter/requisitions", label: "Candidates", icon: UsersThree, disabled: true },
  { href: "/recruiter/requisitions", label: "Interviews", icon: CalendarCheck, disabled: true },
];

/**
 * Admin portal (PLATFORM_OPS role) — platform oversight. Only "Dashboard" is
 * a built route in this pass; the rest render as disabled preview items
 * (see AppSidebar), matching the employer pattern above.
 */
export const adminNavItems: NavItem[] = [
  { href: "/admin/dashboard", label: "Dashboard", icon: House },
  { href: "/admin/institutions", label: "Institutions", icon: Buildings },
  { href: "/admin/users", label: "Users", icon: UsersThree },
  { href: "/admin/verification-queue", label: "Verification Queue", icon: ShieldCheck },
  { href: "/admin/dashboard", label: "Billing", icon: CreditCard, disabled: true },
  { href: "/admin/dashboard", label: "Reports", icon: FileText, disabled: true },
];
