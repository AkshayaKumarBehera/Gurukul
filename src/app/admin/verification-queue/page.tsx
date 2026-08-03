"use client";

import { useState } from "react";
import { toast } from "sonner";
import { AppTopbar } from "@/components/shared/app-topbar";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { getErrorMessage } from "@/lib/api-client";
import {
  useApproveVerificationRequestMutation,
  useRejectVerificationRequestMutation,
  useVerificationRequestsQuery,
  type VerificationStatusFilter,
} from "@/features/admin/api";
import { AdminStatusBadge } from "@/features/admin/status-badge";

const PAGE_SIZE = 20;

const FILTERS: { value: VerificationStatusFilter; label: string }[] = [
  { value: "PENDING", label: "Pending" },
  { value: "IN_REVIEW", label: "In Review" },
  { value: "VERIFIED", label: "Verified" },
  { value: "REJECTED", label: "Rejected" },
  { value: "ALL", label: "All" },
];

/** Approve/Reject are only valid while a request is still open — the
 *  backend rejects the action with a 4xx once it's already VERIFIED/REJECTED. */
function isActionable(status: string): boolean {
  return status === "PENDING" || status === "IN_REVIEW";
}

export default function AdminVerificationQueuePage() {
  const [status, setStatus] = useState<VerificationStatusFilter>("PENDING");
  const [page, setPage] = useState(0);
  const [rejectingId, setRejectingId] = useState<string | null>(null);
  const [rejectionReason, setRejectionReason] = useState("");

  const { data, isLoading } = useVerificationRequestsQuery(status, page, PAGE_SIZE);
  const requests = data?.items ?? [];

  const approveMutation = useApproveVerificationRequestMutation();
  const rejectMutation = useRejectVerificationRequestMutation();

  function handleStatusChange(next: VerificationStatusFilter) {
    setStatus(next);
    setPage(0);
  }

  function handleApprove(id: string) {
    approveMutation.mutate(id, {
      onSuccess: () => toast.success("Verification request approved"),
      onError: (error) =>
        toast.error(getErrorMessage(error, "Couldn't approve this request. Please try again.")),
    });
  }

  function openRejectDialog(id: string) {
    setRejectingId(id);
    setRejectionReason("");
  }

  function handleRejectSubmit() {
    if (!rejectingId) return;
    const reason = rejectionReason.trim();
    if (!reason) return; // backend requires @NotBlank — caught client-side first
    rejectMutation.mutate(
      { id: rejectingId, rejectionReason: reason },
      {
        onSuccess: () => {
          toast.success("Verification request rejected");
          setRejectingId(null);
          setRejectionReason("");
        },
        onError: (error) =>
          toast.error(getErrorMessage(error, "Couldn't reject this request. Please try again.")),
      }
    );
  }

  return (
    <>
      <AppTopbar title="Verification Queue" portal="admin" />
      <div className="mx-auto flex max-w-5xl flex-col gap-4 p-4 md:p-8">
        <p className="text-sm text-muted-foreground">
          Candidate-uploaded documents (degree certificates, ID proofs) awaiting manual review
          before they&apos;re trusted platform-wide. This queue is not institution-scoped — a
          candidate&apos;s credentials aren&apos;t tied to any one institution they&apos;ve applied to.
          Known limitation: there&apos;s no cross-service lookup yet to resolve a candidate profile ID
          into a display name, so rows show raw ids.
        </p>

        <Tabs
          value={status}
          onValueChange={(value) => handleStatusChange(value as VerificationStatusFilter)}
        >
          <TabsList>
            {FILTERS.map((f) => (
              <TabsTrigger key={f.value} value={f.value}>
                {f.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>

        <Card className="gap-0 overflow-hidden p-0">
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : requests.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Candidate Profile ID</TableHead>
                  <TableHead>Document Type</TableHead>
                  <TableHead>Subject Type</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Submitted</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {requests.map((request) => (
                  <TableRow key={request.id}>
                    <TableCell className="font-mono text-xs text-muted-foreground">
                      {request.candidateProfileId}
                    </TableCell>
                    <TableCell>{request.documentType.replaceAll("_", " ").toLowerCase()}</TableCell>
                    <TableCell className="text-muted-foreground">
                      {request.subjectType.replaceAll("_", " ").toLowerCase()}
                    </TableCell>
                    <TableCell>
                      <AdminStatusBadge status={request.status} />
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {new Date(request.createdAt).toLocaleDateString()}
                    </TableCell>
                    <TableCell>
                      {isActionable(request.status) ? (
                        <div className="flex gap-2">
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => handleApprove(request.id)}
                            disabled={approveMutation.isPending}
                          >
                            Approve
                          </Button>
                          <Button
                            size="sm"
                            variant="destructive"
                            onClick={() => openRejectDialog(request.id)}
                            disabled={rejectMutation.isPending}
                          >
                            Reject
                          </Button>
                        </div>
                      ) : (
                        <span className="text-xs text-muted-foreground">
                          {request.reviewedAt
                            ? `Reviewed ${new Date(request.reviewedAt).toLocaleDateString()}`
                            : "—"}
                        </span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">
              No {status === "ALL" ? "" : status.replaceAll("_", " ").toLowerCase()} verification
              requests.
            </p>
          )}
        </Card>

        {data && data.totalPages > 1 && (
          <Pagination>
            <PaginationContent>
              <PaginationItem>
                <PaginationPrevious
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  disabled={page === 0}
                />
              </PaginationItem>
              <PaginationItem>
                <span className="px-3 text-sm text-muted-foreground">
                  Page {page + 1} of {data.totalPages}
                </span>
              </PaginationItem>
              <PaginationItem>
                <PaginationNext onClick={() => setPage((p) => p + 1)} disabled={!data.hasNext} />
              </PaginationItem>
            </PaginationContent>
          </Pagination>
        )}
      </div>

      <Dialog
        open={rejectingId !== null}
        onOpenChange={(open) => {
          if (!open) setRejectingId(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Reject verification request</DialogTitle>
            <DialogDescription>
              Provide a reason the candidate will see. This field is required.
            </DialogDescription>
          </DialogHeader>
          <Textarea
            value={rejectionReason}
            onChange={(e) => setRejectionReason(e.target.value)}
            placeholder="e.g. Document image is illegible — please re-upload a clearer scan."
            autoFocus
          />
          <DialogFooter>
            <Button variant="outline" onClick={() => setRejectingId(null)}>
              Cancel
            </Button>
            <Button
              variant="destructive"
              onClick={handleRejectSubmit}
              disabled={!rejectionReason.trim() || rejectMutation.isPending}
            >
              Reject request
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
