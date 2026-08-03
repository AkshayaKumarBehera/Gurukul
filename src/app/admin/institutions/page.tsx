"use client";

import { useState } from "react";
import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from "@/components/ui/pagination";
import { useInstitutionsQuery } from "@/features/admin/api";
import { AdminStatusBadge } from "@/features/admin/status-badge";

const PAGE_SIZE = 20;

export default function AdminInstitutionsPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading } = useInstitutionsQuery(page, PAGE_SIZE);
  const institutions = data?.items ?? [];

  return (
    <>
      <AppTopbar title="Institutions" portal="admin" />
      <div className="mx-auto flex max-w-5xl flex-col gap-4 p-4 md:p-8">
        <p className="text-sm text-muted-foreground">
          Every institution onboarded to the platform. Read-only for this pass — onboarding a new
          institution (POST /institutions) is a PLATFORM_OPS-only action that already exists on the
          backend but doesn&apos;t have a create-form UI here yet.
        </p>

        <Card className="gap-0 overflow-hidden p-0">
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : institutions.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>KYC Status</TableHead>
                  <TableHead>Verification Status</TableHead>
                  <TableHead>Website</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {institutions.map((institution) => (
                  <TableRow key={institution.id}>
                    <TableCell className="font-medium">
                      {institution.displayName}
                      {institution.displayName !== institution.legalName && (
                        <span className="block text-xs font-normal text-muted-foreground">
                          {institution.legalName}
                        </span>
                      )}
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {institution.institutionType.replaceAll("_", " ").toLowerCase()}
                    </TableCell>
                    <TableCell>
                      <AdminStatusBadge status={institution.kycStatus} />
                    </TableCell>
                    <TableCell>
                      <AdminStatusBadge status={institution.verificationStatus} />
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {institution.websiteUrl ? (
                        <a
                          href={institution.websiteUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="text-primary hover:underline"
                        >
                          {institution.websiteUrl}
                        </a>
                      ) : (
                        "—"
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">No institutions found.</p>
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
                <PaginationNext
                  onClick={() => setPage((p) => p + 1)}
                  disabled={!data.hasNext}
                />
              </PaginationItem>
            </PaginationContent>
          </Pagination>
        )}
      </div>
    </>
  );
}
