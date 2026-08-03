import type { Metadata } from "next";
import { BillingView } from "@/features/employer/billing-view";

export const metadata: Metadata = { title: "Billing" };

export default function EmployerBillingPage() {
  return <BillingView />;
}
