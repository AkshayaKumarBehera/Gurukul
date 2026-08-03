import type { AppNotification } from "@/types";

export const notifications: AppNotification[] = [
  {
    id: "n1",
    category: "applications",
    title: "Application viewed",
    body: "Konkan Institute of Engineering viewed your application for Assistant Professor, Mechanical Engineering.",
    createdAt: "2026-07-25T09:00:00Z",
    read: false,
  },
  {
    id: "n2",
    category: "interviews",
    title: "Interview scheduled",
    body: "Your interview for Assistant Professor, Mechanical Engineering is confirmed for Tue 12 Aug, 3:00 PM IST.",
    createdAt: "2026-07-25T09:10:00Z",
    read: false,
  },
  {
    id: "n3",
    category: "verification",
    title: "Credential verified",
    body: "Your UGC-NET credential has been verified.",
    createdAt: "2026-07-22T08:00:00Z",
    read: true,
  },
  {
    id: "n4",
    category: "messages",
    title: "New message",
    body: "St. Xavier's International School sent you a message.",
    createdAt: "2026-07-23T15:45:00Z",
    read: true,
  },
  {
    id: "n5",
    category: "system",
    title: "Profile completeness",
    body: "Add your work experience to reach 100% profile completeness.",
    createdAt: "2026-07-20T08:00:00Z",
    read: true,
  },
];
