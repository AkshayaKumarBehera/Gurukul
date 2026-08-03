"use client";

import { useState } from "react";
import Link from "next/link";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from "@/components/ui/pagination";
import { useAppSelector } from "@/store/hooks";
import { RequisitionStatusBadge } from "./status-badges";
import { useInstitutionRequisitionsQuery } from "./api";

const PAGE_SIZE = 10;

export function RequisitionsList() {
  const user = useAppSelector((s) => s.auth.user);
  const institutionId = user?.institutionId ?? null;
  const [page, setPage] = useState(0);

  const { data, isLoading } = useInstitutionRequisitionsQuery(institutionId, page, PAGE_SIZE);
  const requisitions = data?.items ?? [];

  return (
    <>
      <AppTopbar title="Requisitions" portal="recruiter" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <Card className="gap-0 overflow-hidden p-0">
          <div className="border-b border-border px-5 py-3">
            <h2 className="font-serif font-semibold">All Requisitions</h2>
          </div>
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : requisitions.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Title</TableHead>
                  <TableHead>Subject</TableHead>
                  <TableHead>Engagement</TableHead>
                  <TableHead>Vacancies</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {requisitions.map((requisition) => (
                  <TableRow key={requisition.id}>
                    <TableCell className="font-medium">
                      <Link
                        href={`/recruiter/requisitions/${requisition.id}`}
                        className="hover:underline"
                      >
                        {requisition.jobTitle}
                      </Link>
                    </TableCell>
                    <TableCell className="text-muted-foreground">{requisition.subject}</TableCell>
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

        {data && data.totalPages > 1 && (
          <Pagination>
            <PaginationContent>
              <PaginationItem>
                <PaginationPrevious
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  aria-disabled={page === 0}
                  className={page === 0 ? "pointer-events-none opacity-50" : undefined}
                />
              </PaginationItem>
              <PaginationItem>
                <span className="px-2 text-sm text-muted-foreground">
                  Page {page + 1} of {data.totalPages}
                </span>
              </PaginationItem>
              <PaginationItem>
                <PaginationNext
                  onClick={() => setPage((p) => (data.hasNext ? p + 1 : p))}
                  aria-disabled={!data.hasNext}
                  className={!data.hasNext ? "pointer-events-none opacity-50" : undefined}
                />
              </PaginationItem>
            </PaginationContent>
          </Pagination>
        )}
      </div>
    </>
  );
}
