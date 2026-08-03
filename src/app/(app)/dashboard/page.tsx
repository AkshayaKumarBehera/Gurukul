import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { CandidateDashboard } from "@/features/dashboard/candidate-dashboard";

export const metadata: Metadata = { title: "Home" };

export default function DashboardPage() {
  return (
    <>
      <AppTopbar title="Home" />
      <CandidateDashboard />
    </>
  );
}
