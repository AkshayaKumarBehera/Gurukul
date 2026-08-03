import type { Metadata } from "next";
import { EmployerDashboard } from "@/features/employer/employer-dashboard";

export const metadata: Metadata = { title: "Employer Dashboard" };

export default function EmployerDashboardPage() {
  return <EmployerDashboard />;
}
