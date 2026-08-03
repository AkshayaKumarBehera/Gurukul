"use client";

import { useState } from "react";
import { AppTopbar } from "@/components/shared/app-topbar";
import { Badge } from "@/components/ui/badge";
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
import { useUsersQuery } from "@/features/admin/api";
import { AdminStatusBadge } from "@/features/admin/status-badge";

const PAGE_SIZE = 20;

export default function AdminUsersPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading } = useUsersQuery(page, PAGE_SIZE);
  const users = data?.items ?? [];

  return (
    <>
      <AppTopbar title="Users" portal="admin" />
      <div className="mx-auto flex max-w-5xl flex-col gap-4 p-4 md:p-8">
        <p className="text-sm text-muted-foreground">
          Every user account on the platform, across every role and institution. Read-only for this
          pass — no edit/suspend UI yet.
        </p>

        <Card className="gap-0 overflow-hidden p-0">
          {isLoading ? (
            <div className="flex flex-col gap-2 p-5">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10 rounded-md" />
              ))}
            </div>
          ) : users.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Email</TableHead>
                  <TableHead>Roles</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Institution ID</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {users.map((user) => (
                  <TableRow key={user.id}>
                    <TableCell className="font-medium">{user.fullName}</TableCell>
                    <TableCell className="text-muted-foreground">{user.email}</TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1">
                        {user.roles.map((role) => (
                          <Badge key={role} variant="outline">
                            {role.replaceAll("_", " ")}
                          </Badge>
                        ))}
                      </div>
                    </TableCell>
                    <TableCell>
                      <AdminStatusBadge status={user.status} />
                    </TableCell>
                    <TableCell className="font-mono text-xs text-muted-foreground">
                      {user.institutionId ?? "—"}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <p className="p-8 text-center text-sm text-muted-foreground">No users found.</p>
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
    </>
  );
}
