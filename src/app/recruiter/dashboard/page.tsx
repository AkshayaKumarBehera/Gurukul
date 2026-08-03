import type { Metadata } from "next";
import { RecruiterDashboard } from "@/features/recruiter/recruiter-dashboard";

export const metadata: Metadata = { title: "Recruiter Dashboard" };

export default function RecruiterDashboardPage() {
  return <RecruiterDashboard />;
}
