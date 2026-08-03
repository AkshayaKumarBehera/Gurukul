import type { Metadata } from "next";
import { RequisitionDetail } from "@/features/recruiter/requisition-detail";

export const metadata: Metadata = { title: "Requisition Details" };

interface PageProps {
  params: Promise<{ id: string }>;
}

export default async function RecruiterRequisitionDetailPage({ params }: PageProps) {
  const { id } = await params;
  return <RequisitionDetail requisitionId={id} />;
}
