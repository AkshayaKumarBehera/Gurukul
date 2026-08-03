import type { Conversation } from "@/types";
import { institutions } from "./institutions";

export const conversations: Conversation[] = [
  {
    id: "conv-1",
    institution: institutions[0],
    applicationId: "app-1",
    lastMessagePreview: "Interview confirmed for Tuesday 3:00 PM IST.",
    lastMessageAt: "2026-07-25T09:10:00Z",
    unreadCount: 1,
    messages: [
      {
        id: "m1",
        sender: "them",
        body: "Thanks for applying to Assistant Professor, Mechanical Engineering. We'd like to schedule an interview.",
        sentAt: "2026-07-24T11:00:00Z",
      },
      {
        id: "m2",
        sender: "me",
        body: "That sounds great — I'm available Tuesday afternoon.",
        sentAt: "2026-07-24T13:20:00Z",
      },
      {
        id: "m3",
        sender: "them",
        body: "Interview confirmed for Tuesday 3:00 PM IST.",
        sentAt: "2026-07-25T09:10:00Z",
      },
    ],
  },
  {
    id: "conv-2",
    institution: institutions[1],
    applicationId: "app-3",
    lastMessagePreview: "We'll share the panel details shortly.",
    lastMessageAt: "2026-07-23T15:45:00Z",
    unreadCount: 0,
    messages: [
      {
        id: "m4",
        sender: "them",
        body: "Your application for IB Diploma Teacher — Physics has moved to the interview stage.",
        sentAt: "2026-07-23T15:40:00Z",
      },
      {
        id: "m5",
        sender: "them",
        body: "We'll share the panel details shortly.",
        sentAt: "2026-07-23T15:45:00Z",
      },
    ],
  },
];
