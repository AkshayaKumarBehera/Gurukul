import type { Metadata } from "next";
import { RequisitionsList } from "@/features/recruiter/requisitions-list";

export const metadata: Metadata = { title: "Requisitions" };

export default function RecruiterRequisitionsPage() {
  return <RequisitionsList />;
}
