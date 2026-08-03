"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { Bell, ChatCircle, SignOut, Gear } from "@phosphor-icons/react";
import { Button } from "@/components/ui/button";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { ThemeToggle } from "./theme-toggle";
import { useAppDispatch, useAppSelector } from "@/store/hooks";
import { signOut } from "@/store/slices/auth-slice";
import { logout } from "@/features/auth/api";
import { notifications } from "@/data/notifications";
import type { Portal } from "./app-nav-items";

interface PortalLinks {
  messages: string | null;
  notifications: string | null;
  profile: string | null;
}

/**
 * Only the candidate portal has built messages/notifications/profile pages
 * today. Employer/Recruiter/Admin reuse this same topbar shell (per the
 * desktop-first design decision) but don't have those pages yet — their
 * links render disabled rather than pointing at candidate-only routes (that
 * mismatch is how this component behaved before this pass: employer already
 * reused it as-is, hardcoded to candidate routes).
 */
const PORTAL_LINKS: Record<Portal, PortalLinks> = {
  candidate: { messages: "/messages", notifications: "/notifications", profile: "/profile" },
  employer: { messages: null, notifications: null, profile: null },
  recruiter: { messages: null, notifications: null, profile: null },
  admin: { messages: null, notifications: null, profile: null },
};

export function AppTopbar({ title, portal = "candidate" }: { title: string; portal?: Portal }) {
  const dispatch = useAppDispatch();
  const router = useRouter();
  const unreadMessages = useAppSelector((s) => s.ui.unreadMessageCount);
  const unreadNotifications = notifications.filter((n) => !n.read).length;
  const user = useAppSelector((s) => s.auth.user);
  const links = PORTAL_LINKS[portal];

  async function handleSignOut() {
    await logout();
    dispatch(signOut());
    router.push("/login");
  }

  const initials = (user?.fullName ?? "Arjun Mehta")
    .split(" ")
    .map((p) => p[0])
    .slice(0, 2)
    .join("");

  return (
    <header className="flex h-16 shrink-0 items-center justify-between border-b border-border bg-background px-4 md:px-6">
      <h1 className="font-serif text-xl font-semibold">{title}</h1>
      <div className="flex items-center gap-1">
        <ThemeToggle />

        {links.messages ? (
          <Button
            variant="ghost"
            size="icon"
            className="relative"
            aria-label="Messages"
            nativeButton={false}
            render={
              <Link href={links.messages}>
                <ChatCircle size={20} />
                {unreadMessages > 0 && (
                  <span className="absolute right-1.5 top-1.5 h-2 w-2 rounded-full bg-primary" />
                )}
              </Link>
            }
          />
        ) : (
          <Button
            variant="ghost"
            size="icon"
            aria-label="Messages"
            disabled
            title="Not built for this portal yet"
          >
            <ChatCircle size={20} />
          </Button>
        )}

        {links.notifications ? (
          <Button
            variant="ghost"
            size="icon"
            className="relative"
            aria-label="Notifications"
            nativeButton={false}
            render={
              <Link href={links.notifications}>
                <Bell size={20} />
                {unreadNotifications > 0 && (
                  <span className="absolute right-1.5 top-1.5 h-2 w-2 rounded-full bg-primary" />
                )}
              </Link>
            }
          />
        ) : (
          <Button
            variant="ghost"
            size="icon"
            aria-label="Notifications"
            disabled
            title="Not built for this portal yet"
          >
            <Bell size={20} />
          </Button>
        )}

        <DropdownMenu>
          <DropdownMenuTrigger
            render={
              <button
                aria-label="Account menu"
                className="ml-1 rounded-full focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
              >
                <Avatar className="size-8">
                  <AvatarFallback className="bg-brand-soft text-brand text-xs font-semibold">
                    {initials}
                  </AvatarFallback>
                </Avatar>
              </button>
            }
          />
          <DropdownMenuContent align="end">
            {links.profile ? (
              <>
                <DropdownMenuItem render={<Link href={links.profile}>Profile</Link>} />
                <DropdownMenuItem
                  render={
                    <Link href={links.profile}>
                      <Gear size={16} className="mr-2" /> Settings
                    </Link>
                  }
                />
              </>
            ) : (
              <>
                <DropdownMenuItem disabled>Profile</DropdownMenuItem>
                <DropdownMenuItem disabled>
                  <Gear size={16} className="mr-2" /> Settings
                </DropdownMenuItem>
              </>
            )}
            <DropdownMenuSeparator />
            <DropdownMenuItem variant="destructive" onClick={handleSignOut}>
              <SignOut size={16} className="mr-2" /> Log out
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </header>
  );
}
