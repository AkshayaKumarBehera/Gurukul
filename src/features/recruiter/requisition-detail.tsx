"use client";

import { useState } from "react";
import Link from "next/link";
import { toast } from "sonner";
import { ArrowLeft } from "@phosphor-icons/react";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Skeleton } from "@/components/ui/skeleton";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { MatchScoreBadge } from "@/components/shared/match-score-badge";
import { getErrorMessage } from "@/lib/api-client";
import { RequisitionStatusBadge, ApplicationStatusBadge } from "./status-badges";
import { InterviewSheet } from "./interview-sheet";
import {
  APPLICATION_STATUS_TRANSITIONS,
  REQUISITION_STATUS_TRANSITIONS,
  useBulkUpdateApplicationStatusMutation,
  useRequisitionApplicationsQuery,
  useRequisitionQuery,
  useUpdateApplicationStatusMutation,
  useUpdateRequisitionStatusMutation,
} from "./api";

function titleCase(status: string): string {
  return status
    .split("_")
    .map((w) => w[0] + w.slice(1).toLowerCase())
    .join(" ");
}

/**
 * Bulk targets = the intersection of each selected application's legal next
 * statuses. Conservative on purpose: a bulk call can span applications at
 * different pipeline stages, and offering a status that's illegal for even
 * one of them would just produce a partial-failure response — the frontend
 * only offers what's guaranteed legal for the whole selection up front.
 */
function intersectBulkTargets(statuses: string[]): Set<string> {
  if (statuses.length === 0) return new Set();
  const sets = statuses.map((status) => new Set(APPLICATION_STATUS_TRANSITIONS[status] ?? []));
  return sets.reduce((acc, set) => new Set([...acc].filter((s) => set.has(s))));
}

export function RequisitionDetail({ requisitionId }: { requisitionId: string }) {
  const { data: requisition, isLoading: reqLoading } = useRequisitionQuery(requisitionId);
  const { data: applicationsPage, isLoading: appsLoading } = useRequisitionApplicationsQuery(
    requisitionId,
    0,
    50
  );
  const updateRequisitionStatus = useUpdateRequisitionStatusMutation();
  const updateApplicationStatus = useUpdateApplicationStatusMutation();
  const bulkUpdate = useBulkUpdateApplicationStatusMutation();

  const [selected, setSelected] = useState<Set<string>>(new Set());

  const applications = applicationsPage?.items ?? [];

  function toggleSelected(id: string) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function toggleSelectAll() {
    setSelected((prev) =>
      prev.size === applications.length ? new Set() : new Set(applications.map((a) => a.id))
    );
  }

  async function handleRequisitionStatusChange(status: string) {
    if (!requisition) return;
    try {
      await updateRequisitionStatus.mutateAsync({ id: requisition.id, status });
      toast.success(`Requisition moved to ${titleCase(status)}`);
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't update the requisition status."));
    }
  }

  async function handleApplicationStatusChange(applicationId: string, status: string) {
    try {
      await updateApplicationStatus.mutateAsync({ id: applicationId, status });
      toast.success(`Candidate moved to ${titleCase(status)}`);
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't update the candidate's status."));
    }
  }

  const selectedStatuses = applications.filter((a) => selected.has(a.id)).map((a) => a.status);
  const bulkTargets = intersectBulkTargets(selectedStatuses);

  async function handleBulkStatusChange(status: string) {
    try {
      const result = await bulkUpdate.mutateAsync({ applicationIds: [...selected], status });
      const failedCount = Object.keys(result.failed).length;
      if (failedCount > 0) {
        toast.error(`${result.succeeded.length} updated, ${failedCount} failed`);
      } else {
        toast.success(`${result.succeeded.length} candidate(s) moved to ${titleCase(status)}`);
      }
      setSelected(new Set());
    } catch (error) {
      toast.error(getErrorMessage(error, "Bulk update failed."));
    }
  }

  const requisitionTargets = requisition ? (REQUISITION_STATUS_TRANSITIONS[requisition.status] ?? []) : [];

  return (
    <>
      <AppTopbar title="Requisition" portal="recruiter" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <Link
          href="/recruiter/requisitions"
          className="flex w-fit items-center gap-1 text-sm text-muted-foreground hover:text-foreground"
        >
          <ArrowLeft size={14} /> Back to requisitions
        </Link>

        {reqLoading || !requisition ? (
          <Card className="p-5">
            <Skeleton className="h-20 rounded-md" />
          </Card>
        ) : (
          <Card className="gap-2 p-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="font-serif text-lg font-semibold">{requisition.jobTitle}</h2>
                <p className="text-sm text-muted-foreground">
                  {requisition.subject} ·{" "}
                  <span className="capitalize">{requisition.engagementType.toLowerCase()}</span> ·{" "}
                  {requisition.vacanciesCount} vacanc{requisition.vacanciesCount === 1 ? "y" : "ies"}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <RequisitionStatusBadge status={requisition.status} />
                {requisitionTargets.length > 0 && (
                  <DropdownMenu>
                    <DropdownMenuTrigger render={<Button variant="outline" size="sm" />}>
                      Change status
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end">
                      {requisitionTargets.map((status) => (
                        <DropdownMenuItem
                          key={status}
                          onClick={() => handleRequisitionStatusChange(status)}
                        >
                          Move to {titleCase(status)}
                        </DropdownMenuItem>
                      ))}
                    </DropdownMenuContent>
                  </DropdownMenu>
                )}
              </div>
            </div>
            {requisition.assignedRecruiterId && (
              <p className="text-xs text-muted-foreground">
                Assigned recruiter: {requisition.assignedRecruiterId}
              </p>
            )}
          </Card>
        )}

        <Card className="gap-0 overflow-hidden p-0">
          <div className="flex items-center justify-between border-b border-border px-5 py-3">
            <h2 className="font-serif font-semibold">Candidate Pipeline</h2>
            {selected.size > 0 && (
              <div className="flex items-center gap-2">
                <span className="text-xs text-muted-foreground">{selected.size} selected</span>
                <DropdownMenu>
                  <DropdownMenuTrigger
                    render={<Button size="sm" disabled={bulkTargets.size === 0} />}
                  >
                    Bulk move to…
                  </DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    {[...bulkTargets].map((status) => (
                      <DropdownMenuItem key={status} onClick={() => handleBulkStatusChange(status)}>
                        {titleCase(status)}
                      </DropdownMenuItem>
                    ))}
                  </DropdownMenuContent>
                </DropdownMenu>
              </div>
            )}
          </div>

          {appsLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : applications.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="w-10">
                    <Checkbox
                      checked={applications.length > 0 && selected.size === applications.length}
                      onCheckedChange={toggleSelectAll}
                      aria-label="Select all candidates"
                    />
                  </TableHead>
                  <TableHead>Candidate</TableHead>
                  <TableHead>Match</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Applied</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {applications.map((application) => {
                  const nextStatuses = APPLICATION_STATUS_TRANSITIONS[application.status] ?? [];
                  return (
                    <TableRow key={application.id}>
                      <TableCell>
                        <Checkbox
                          checked={selected.has(application.id)}
                          onCheckedChange={() => toggleSelected(application.id)}
                          aria-label={`Select ${application.candidateName}`}
                        />
                      </TableCell>
                      <TableCell className="font-medium">{application.candidateName}</TableCell>
                      <TableCell>
                        {application.matchScore != null ? (
                          <MatchScoreBadge score={Number(application.matchScore)} />
                        ) : (
                          <span className="text-xs text-muted-foreground">Not yet scored</span>
                        )}
                      </TableCell>
                      <TableCell>
                        <ApplicationStatusBadge status={application.status} />
                      </TableCell>
                      <TableCell className="text-muted-foreground">
                        {new Date(application.appliedAt).toLocaleDateString()}
                      </TableCell>
                      <TableCell>
                        <div className="flex justify-end gap-2">
                          <InterviewSheet
                            applicationId={application.id}
                            candidateName={application.candidateName}
                          />
                          {nextStatuses.length > 0 && (
                            <DropdownMenu>
                              <DropdownMenuTrigger render={<Button variant="outline" size="sm" />}>
                                Move
                              </DropdownMenuTrigger>
                              <DropdownMenuContent align="end">
                                {nextStatuses.map((status) => (
                                  <DropdownMenuItem
                                    key={status}
                                    onClick={() => handleApplicationStatusChange(application.id, status)}
                                  >
                                    {titleCase(status)}
                                  </DropdownMenuItem>
                                ))}
                              </DropdownMenuContent>
                            </DropdownMenu>
                          )}
                        </div>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">
              No applicants yet for this requisition.
            </p>
          )}
        </Card>
      </div>
    </>
  );
}
