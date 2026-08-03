"use client";

import { useState } from "react";
import {
  Briefcase,
  CalendarCheck,
  ShieldCheck,
  ChatCircle,
  Gear,
} from "@phosphor-icons/react";
import { Button } from "@/components/ui/button";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { cn } from "@/lib/utils";
import { notifications as initial } from "@/data/notifications";
import type { AppNotification, NotificationCategory } from "@/types";

const CATEGORY_ICON: Record<NotificationCategory, typeof Briefcase> = {
  applications: Briefcase,
  interviews: CalendarCheck,
  verification: ShieldCheck,
  messages: ChatCircle,
  system: Gear,
};

const FILTERS: { value: NotificationCategory | "all"; label: string }[] = [
  { value: "all", label: "All" },
  { value: "applications", label: "Applications" },
  { value: "interviews", label: "Interviews" },
  { value: "verification", label: "Verification" },
  { value: "messages", label: "Messages" },
];

function timeAgo(iso: string) {
  const hours = Math.round((Date.now() - new Date(iso).getTime()) / 3_600_000);
  if (hours < 1) return "just now";
  if (hours < 24) return `${hours}h ago`;
  return `${Math.round(hours / 24)}d ago`;
}

function Row({ notification }: { notification: AppNotification }) {
  const Icon = CATEGORY_ICON[notification.category];
  return (
    <div
      className={cn(
        "flex items-start gap-3 border-b border-border px-4 py-3",
        !notification.read && "bg-accent/60"
      )}
    >
      <Icon size={18} className="mt-0.5 shrink-0 text-brand" />
      <div className="min-w-0 flex-1">
        <p className="text-sm">
          <span className="font-semibold">{notification.title}</span> — {notification.body}
        </p>
        <p className="mt-0.5 text-xs text-muted-foreground">{timeAgo(notification.createdAt)}</p>
      </div>
      {!notification.read && <span className="mt-1.5 size-2 shrink-0 rounded-full bg-primary" />}
    </div>
  );
}

export function NotificationsView() {
  const [items, setItems] = useState<AppNotification[]>(initial);

  return (
    <div className="mx-auto max-w-2xl p-4 md:p-8">
      <div className="mb-4 flex items-center justify-between">
        <h2 className="font-serif text-lg font-semibold">Notifications</h2>
        <Button
          variant="ghost"
          size="sm"
          onClick={() => setItems((prev) => prev.map((n) => ({ ...n, read: true })))}
        >
          Mark all read
        </Button>
      </div>
      <Tabs defaultValue="all">
        <TabsList className="mb-4 flex-wrap">
          {FILTERS.map((f) => (
            <TabsTrigger key={f.value} value={f.value}>
              {f.label}
            </TabsTrigger>
          ))}
        </TabsList>
        {FILTERS.map((f) => (
          <TabsContent key={f.value} value={f.value} className="rounded-md border border-border">
            {items
              .filter((n) => f.value === "all" || n.category === f.value)
              .map((n) => (
                <Row key={n.id} notification={n} />
              ))}
          </TabsContent>
        ))}
      </Tabs>
    </div>
  );
}
