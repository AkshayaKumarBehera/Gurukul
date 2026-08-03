/**
 * Shared domain types, mirroring the hiring/talent schemas from the
 * Database Design (Prompt 3). Kept intentionally close to the SQL column
 * names so mapping a real API response later is a rename, not a redesign.
 */

export type RoleCategory = "teaching" | "non_teaching";

export type EngagementType = "permanent" | "visiting" | "guest" | "contract";

export type RequisitionStatus =
  | "draft"
  | "pending_approval"
  | "published"
  | "on_hold"
  | "closed"
  | "filled";

export type ApplicationStatus =
  | "applied"
  | "screened"
  | "interviewing"
  | "verification"
  | "offer"
  | "hired"
  | "rejected"
  | "withdrawn";

export type VerificationStatus = "unverified" | "pending" | "verified" | "failed";

export interface Institution {
  id: string;
  displayName: string;
  institutionType: string;
  city: string;
  state: string;
  verified: boolean;
  logoInitial: string;
}

export interface Job {
  id: string;
  title: string;
  roleCategory: RoleCategory;
  engagementType: EngagementType;
  subject: string;
  minQualification: string;
  description: string;
  eligibilityBody?: string;
  institution: Institution;
  vacancies: number;
  status: RequisitionStatus;
  postedAt: string;
  matchScore?: number;
}

export interface Application {
  id: string;
  job: {
    id: string;
    title: string;
    institution: { displayName: string };
  };
  status: ApplicationStatus;
  matchScore: number | null;
  appliedAt: string;
  updatedAt: string;
}

export interface CandidateProfile {
  id: string;
  fullName: string;
  headline: string;
  location: string;
  email: string;
  noticePeriodDays: number;
  profileCompleteness: number;
  education: {
    degree: string;
    fieldOfStudy: string;
    institutionName: string;
    endYear: number;
  }[];
  credentials: {
    type: string;
    issuingBody: string;
    status: VerificationStatus;
  }[];
}

export interface Conversation {
  id: string;
  institution: Institution;
  applicationId: string;
  lastMessagePreview: string;
  lastMessageAt: string;
  unreadCount: number;
  messages: {
    id: string;
    sender: "me" | "them";
    body: string;
    sentAt: string;
  }[];
}

export type NotificationCategory =
  | "applications"
  | "interviews"
  | "verification"
  | "messages"
  | "system";

export interface AppNotification {
  id: string;
  category: NotificationCategory;
  title: string;
  body: string;
  createdAt: string;
  read: boolean;
}
