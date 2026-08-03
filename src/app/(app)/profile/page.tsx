import type { Metadata } from "next";
import { AppTopbar } from "@/components/shared/app-topbar";
import { ProfileView } from "@/features/profile/profile-view";

export const metadata: Metadata = { title: "Profile" };

export default function ProfilePage() {
  return (
    <>
      <AppTopbar title="Profile" />
      <ProfileView />
    </>
  );
}
