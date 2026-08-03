"use client";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppSelector } from "@/store/hooks";
import {
  useInstitutionRequisitionsQuery,
  useInstitutionApplicantCountQuery,
} from "@/features/employer/api";

export function EmployerDashboard() {
  const user = useAppSelector((s) => s.auth.user);
  const institutionId = user?.institutionId ?? null;

  const { data: requisitions, isLoading } = useInstitutionRequisitionsQuery(institutionId);
  const requisitionIds = requisitions?.map((r) => r.id);
  const { data: totalApplicants, isLoading: applicantsLoading } =
    useInstitutionApplicantCountQuery(requisitionIds);

  const openRequisitions = requisitions?.filter((r) => r.status === "published").length ?? 0;

  const kpis = [
    { label: "Open Requisitions", value: isLoading ? "—" : openRequisitions },
    { label: "Total Applicants", value: applicantsLoading ? "—" : (totalApplicants ?? 0) },
    { label: "Time-to-Hire (avg)", value: "18d" },
    { label: "Pending Verification", value: 5 },
  ];

  return (
    <>
      <AppTopbar title="Dashboard" portal="employer" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
          {kpis.map((kpi) => (
            <Card key={kpi.label} className="gap-1 p-4">
              <span className="font-mono text-2xl font-bold tabular-nums">{kpi.value}</span>
              <span className="text-xs text-muted-foreground">{kpi.label}</span>
            </Card>
          ))}
        </div>

        <Card className="gap-0 overflow-hidden p-0">
          <div className="border-b border-border px-5 py-3">
            <h2 className="font-serif font-semibold">Requisitions</h2>
          </div>
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : requisitions && requisitions.length > 0 ? (
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-border bg-muted/50 text-left text-xs uppercase tracking-wide text-muted-foreground">
                  <th className="px-5 py-2 font-medium">Title</th>
                  <th className="px-5 py-2 font-medium">Engagement</th>
                  <th className="px-5 py-2 font-medium">Vacancies</th>
                  <th className="px-5 py-2 font-medium">Status</th>
                </tr>
              </thead>
              <tbody>
                {requisitions.map((job) => (
                  <tr key={job.id} className="border-b border-border last:border-none">
                    <td className="px-5 py-3 font-medium">{job.title}</td>
                    <td className="px-5 py-3 capitalize text-muted-foreground">{job.engagementType}</td>
                    <td className="px-5 py-3 font-mono tabular-nums">{job.vacancies}</td>
                    <td className="px-5 py-3">
                      <span className="inline-flex items-center rounded-full bg-success-soft px-2.5 py-0.5 text-xs font-semibold text-success">
                        {job.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">
              No requisitions yet — post your first opening to get started.
            </p>
          )}
        </Card>

        <p className="text-center text-xs text-muted-foreground">
          This is a preview of the Employer Portal — Requisitions/Candidates/Interviews/Verification/
          Reports/Billing are specified in Prompts 2 and 5 and not yet built as working pages.
        </p>
      </div>
    </>
  );
}
