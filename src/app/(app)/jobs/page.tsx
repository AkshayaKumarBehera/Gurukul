import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { JobSearch } from "@/features/jobs/job-search";

export const metadata: Metadata = { title: "Jobs" };

export default function JobsPage() {
  return (
    <>
      <AppTopbar title="Jobs" />
      <JobSearch />
    </>
  );
}
