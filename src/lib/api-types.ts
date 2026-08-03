/**
 * Backend response DTO shapes — mirrors the Spring Boot records exactly
 * (com.gurukul.api.{iam,hiring,talent}.dto.*), field-for-field, so mapping
 * into this app's own domain types (src/types) is a pure function, never a
 * guess about what the wire shape is.
 */

export interface ApiPage<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export interface ApiUser {
  id: string;
  fullName: string;
  email: string;
  roles: string[];
  status: string;
  institutionId: string | null;
}

export interface ApiAuthResponse {
  accessToken: string;
  refreshToken: string;
  user: ApiUser;
}

export interface ApiRequisition {
  id: string;
  institutionId: string;
  institutionName: string;
  institutionType: string;
  institutionVerificationStatus: string;
  campusCity: string | null;
  campusState: string | null;
  jobTitle: string;
  roleCategory: string;
  engagementType: string;
  subject: string;
  eligibilityBody: string | null;
  minQualification: string | null;
  description: string | null;
  vacanciesCount: number;
  status: string;
  requiresVerification: boolean;
  /** Recruiter portal ATS ownership — the RECRUITER who owns this requisition's pipeline, if any. */
  assignedRecruiterId: string | null;
  publishedAt: string | null;
  closedAt: string | null;
}

export interface ApiApplication {
  id: string;
  requisitionId: string;
  requisitionTitle: string;
  institutionName: string;
  candidateId: string;
  candidateName: string;
  status: string;
  matchScore: number | null;
  coverNote: string | null;
  appliedAt: string;
  updatedAt: string;
}

/**
 * Mirrors com.gurukul.hiring.dto.InterviewResponse exactly — the Recruiter
 * portal's interview-scheduling surface (POST/GET /applications/{id}/interviews,
 * PATCH /interviews/{id}, PATCH /interviews/{id}/status).
 */
export interface ApiInterview {
  id: string;
  requisitionId: string;
  applicationId: string;
  scheduledAt: string;
  durationMinutes: number;
  mode: string;
  location: string | null;
  meetingLink: string | null;
  status: string;
  feedback: string | null;
  interviewerUserIds: string[];
  scheduledBy: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApiEducationItem {
  id: string;
  degree: string;
  fieldOfStudy: string;
  institutionName: string;
  startYear: number | null;
  endYear: number | null;
  grade: string | null;
  isHighest: boolean;
}

export interface ApiCredentialItem {
  id: string;
  credentialType: string;
  issuingBody: string | null;
  issuedOn: string | null;
  expiresOn: string | null;
  verificationStatus: string;
}

/**
 * Mirrors com.gurukul.core.dto.InstitutionResponse exactly. Note there is no
 * city/state (or any campus-location) field on this DTO — that data lives on
 * ApiRequisition (campusCity/campusState) instead, denormalized per-posting,
 * not on the institution record itself.
 */
export interface ApiInstitution {
  id: string;
  legalName: string;
  displayName: string;
  institutionType: string;
  kycStatus: string;
  verificationStatus: string;
  websiteUrl: string | null;
}

/**
 * Mirrors com.gurukul.verification.dto.VerificationRequestResponse exactly.
 * Deliberately no candidate display name or institution name — only ids.
 * Resolving candidateProfileId to a human name would require a cross-service
 * call into talent-service that this pass doesn't build; the admin UI shows
 * the raw id instead of pretending a name is available.
 */
export interface ApiVerificationRequest {
  id: string;
  candidateProfileId: string;
  candidateUserId: string;
  documentId: string;
  documentType: string;
  subjectType: string;
  subjectId: string;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
  rejectionReason: string | null;
  createdAt: string;
  updatedAt: string;
}

/**
 * Mirrors com.gurukul.billing.dto.SubscriptionPlanResponse exactly. Money
 * fields are stored in MINOR UNITS (paise, per the backend's own
 * convention) — divide by 100 and format with `currency` before display,
 * never render the raw integer.
 */
export interface ApiSubscriptionPlan {
  id: string;
  name: string;
  tier: string;
  priceMonthlyMinorUnits: number;
  priceAnnualMinorUnits: number;
  currency: string;
  maxActiveRequisitions: number | null;
  maxRecruiterSeats: number | null;
  featureFlags: string | null;
  isActive: boolean;
}

/** Mirrors com.gurukul.billing.entity.SubscriptionStatus exactly. */
export type ApiSubscriptionStatus = "TRIALING" | "ACTIVE" | "PAST_DUE" | "CANCELLED";

/**
 * Mirrors com.gurukul.billing.dto.SubscriptionResponse exactly. `checkoutUrl`
 * is Razorpay's hosted-checkout short_url — only ever populated on the
 * subscribe() response, and even then only if a real `razorpayPlanId` +
 * live Razorpay keys are configured (SubscriptionService.subscribe's own
 * javadoc), which is not the case in this environment. Always null on
 * getForInstitution()/cancel() responses.
 */
export interface ApiSubscription {
  id: string;
  institutionId: string;
  planId: string;
  planName: string;
  status: ApiSubscriptionStatus;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  razorpaySubscriptionId: string | null;
  razorpayCustomerId: string | null;
  cancelledAt: string | null;
  cancelReason: string | null;
  checkoutUrl: string | null;
}

export interface ApiProfile {
  id: string;
  fullName: string;
  email: string;
  headline: string | null;
  summary: string | null;
  currentLocation: string | null;
  noticePeriodDays: number | null;
  expectedSalaryMin: number | null;
  expectedSalaryMax: number | null;
  profileVisibility: string;
  education: ApiEducationItem[];
  credentials: ApiCredentialItem[];
}
