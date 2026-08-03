"use client";

import Link from "next/link";
import { Buildings, ShieldCheck, UsersThree } from "@phosphor-icons/react";
import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { useInstitutionsQuery, useUsersQuery, useVerificationRequestsQuery } from "@/features/admin/api";

/** Only totalElements from each list is needed here, so size=1 keeps these
 *  KPI fetches cheap — same trick employer-dashboard.tsx uses for its
 *  applicant count (no dedicated count/aggregate endpoint exists). */
const KPI_PAGE_SIZE = 1;

export default function AdminDashboardPage() {
  const { data: institutions, isLoading: institutionsLoading } = useInstitutionsQuery(0, KPI_PAGE_SIZE);
  const { data: users, isLoading: usersLoading } = useUsersQuery(0, KPI_PAGE_SIZE);
  const { data: pendingVerifications, isLoading: verificationsLoading } = useVerificationRequestsQuery(
    "PENDING",
    0,
    KPI_PAGE_SIZE
  );

  const kpis = [
    {
      label: "Institutions",
      value: institutionsLoading ? "—" : (institutions?.totalElements ?? 0),
      href: "/admin/institutions",
      icon: Buildings,
    },
    {
      label: "Users",
      value: usersLoading ? "—" : (users?.totalElements ?? 0),
      href: "/admin/users",
      icon: UsersThree,
    },
    {
      label: "Pending Verification",
      value: verificationsLoading ? "—" : (pendingVerifications?.totalElements ?? 0),
      href: "/admin/verification-queue",
      icon: ShieldCheck,
    },
  ];

  return (
    <>
      <AppTopbar title="Dashboard" portal="admin" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
          {kpis.map((kpi) => (
            <Link key={kpi.label} href={kpi.href}>
              <Card className="gap-1 p-4 transition-colors hover:bg-muted/50">
                <div className="flex items-center justify-between">
                  <span className="font-mono text-2xl font-bold tabular-nums">{kpi.value}</span>
                  <kpi.icon size={20} className="text-muted-foreground" />
                </div>
                <span className="text-xs text-muted-foreground">{kpi.label}</span>
              </Card>
            </Link>
          ))}
        </div>

        <Card className="gap-2 p-5">
          <h2 className="font-serif font-semibold">Platform Oversight</h2>
          <p className="text-sm text-muted-foreground">
            This is the PLATFORM_OPS landing page — a starting point for the platform-wide surfaces
            below, not where the day-to-day work happens.
          </p>
          <div className="mt-2 flex flex-col gap-2 text-sm">
            <Link href="/admin/institutions" className="font-medium text-primary hover:underline">
              Browse institutions →
            </Link>
            <Link href="/admin/users" className="font-medium text-primary hover:underline">
              Browse the platform-wide user directory →
            </Link>
            <Link href="/admin/verification-queue" className="font-medium text-primary hover:underline">
              Review pending document verifications →
            </Link>
          </div>
        </Card>

        <p className="text-center text-xs text-muted-foreground">
          Billing (institution-level billing is handled in the Employer portal, not here) and
          platform-wide Reports are out of scope for this pass.
        </p>
      </div>
    </>
  );
}
