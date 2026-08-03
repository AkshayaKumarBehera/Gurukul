"use client";

import Link from "next/link";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { useAppSelector } from "@/store/hooks";
import { RequisitionStatusBadge } from "./status-badges";
import { useInstitutionApplicantCountQuery, useInstitutionRequisitionsQuery } from "./api";

const DASHBOARD_PREVIEW_SIZE = 100;
const DASHBOARD_ROW_LIMIT = 5;

export function RecruiterDashboard() {
  const user = useAppSelector((s) => s.auth.user);
  const institutionId = user?.institutionId ?? null;

  const { data, isLoading } = useInstitutionRequisitionsQuery(institutionId, 0, DASHBOARD_PREVIEW_SIZE);
  const requisitions = data?.items ?? [];
  const requisitionIds = requisitions.map((r) => r.id);
  const { data: totalApplicants, isLoading: applicantsLoading } =
    useInstitutionApplicantCountQuery(requisitionIds);

  const openRequisitions = requisitions.filter((r) => r.status === "PUBLISHED").length;
  const needsAttention = requisitions.filter((r) =>
    ["DRAFT", "PENDING_APPROVAL", "ON_HOLD"].includes(r.status)
  ).length;

  const kpis = [
    { label: "Open Requisitions", value: isLoading ? "—" : openRequisitions },
    { label: "Total Applicants", value: applicantsLoading ? "—" : (totalApplicants ?? 0) },
    { label: "Needs Attention", value: isLoading ? "—" : needsAttention },
  ];

  return (
    <>
      <AppTopbar title="Dashboard" portal="recruiter" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <div className="grid grid-cols-3 gap-3">
          {kpis.map((kpi) => (
            <Card key={kpi.label} className="gap-1 p-4">
              <span className="font-mono text-2xl font-bold tabular-nums">{kpi.value}</span>
              <span className="text-xs text-muted-foreground">{kpi.label}</span>
            </Card>
          ))}
        </div>

        <Card className="gap-0 overflow-hidden p-0">
          <div className="flex items-center justify-between border-b border-border px-5 py-3">
            <h2 className="font-serif font-semibold">Your Requisitions</h2>
            <Link
              href="/recruiter/requisitions"
              className="text-xs font-medium text-primary hover:underline"
            >
              View all
            </Link>
          </div>
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : requisitions.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Title</TableHead>
                  <TableHead>Engagement</TableHead>
                  <TableHead>Vacancies</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {requisitions.slice(0, DASHBOARD_ROW_LIMIT).map((requisition) => (
                  <TableRow key={requisition.id}>
                    <TableCell className="font-medium">
                      <Link
                        href={`/recruiter/requisitions/${requisition.id}`}
                        className="hover:underline"
                      >
                        {requisition.jobTitle}
                      </Link>
                    </TableCell>
                    <TableCell className="capitalize text-muted-foreground">
                      {requisition.engagementType.toLowerCase()}
                    </TableCell>
                    <TableCell className="font-mono tabular-nums">{requisition.vacanciesCount}</TableCell>
                    <TableCell>
                      <RequisitionStatusBadge status={requisition.status} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">
              No requisitions yet for your institution.
            </p>
          )}
        </Card>
      </div>
    </>
  );
}
