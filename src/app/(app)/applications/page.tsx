import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { ApplicationsList } from "@/features/applications/applications-list";

export const metadata: Metadata = { title: "Applications" };

export default function ApplicationsPage() {
  return (
    <>
      <AppTopbar title="Applications" />
      <ApplicationsList />
    </>
  );
}
