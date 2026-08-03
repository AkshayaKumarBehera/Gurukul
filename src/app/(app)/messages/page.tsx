import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { MessagesView } from "@/features/messages/messages-view";

export const metadata: Metadata = { title: "Messages" };

export default function MessagesPage() {
  return (
    <>
      <AppTopbar title="Messages" />
      <MessagesView />
    </>
  );
}
