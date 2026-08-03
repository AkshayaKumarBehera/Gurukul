import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { NotificationsView } from "@/features/notifications/notifications-view";

export const metadata: Metadata = { title: "Notifications" };

export default function NotificationsPage() {
  return (
    <>
      <AppTopbar title="Notifications" />
      <NotificationsView />
    </>
  );
}
