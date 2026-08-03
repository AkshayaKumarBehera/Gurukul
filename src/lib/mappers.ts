import type {
  ApiApplication,
  ApiCredentialItem,
  ApiEducationItem,
  ApiProfile,
  ApiRequisition,
  ApiUser,
} from "./api-types";
import type {
  Application,
  ApplicationStatus,
  CandidateProfile,
  EngagementType,
  Job,
  RequisitionStatus,
  RoleCategory,
  VerificationStatus,
} from "@/types";

/** Backend enum names are the same words as the frontend's, just SCREAMING_CASE. */
function lower<T extends string>(value: string): T {
  return value.toLowerCase() as T;
}

export function mapRequisitionToJob(r: ApiRequisition): Job {
  return {
    id: r.id,
    title: r.jobTitle,
    roleCategory: lower<RoleCategory>(r.roleCategory),
    engagementType: lower<EngagementType>(r.engagementType),
    subject: r.subject,
    minQualification: r.minQualification ?? "",
    eligibilityBody: r.eligibilityBody ?? undefined,
    description: r.description ?? "",
    institution: {
      id: r.institutionId,
      displayName: r.institutionName,
      institutionType: r.institutionType,
      city: r.campusCity ?? "",
      state: r.campusState ?? "",
      verified: r.institutionVerificationStatus === "VERIFIED",
      logoInitial: r.institutionName.charAt(0).toUpperCase(),
    },
    vacancies: r.vacanciesCount,
    status: lower<RequisitionStatus>(r.status),
    postedAt: r.publishedAt ?? new Date().toISOString(),
  };
}

export function mapApplicationResponse(a: ApiApplication): Application {
  return {
    id: a.id,
    job: {
      id: a.requisitionId,
      title: a.requisitionTitle,
      institution: { displayName: a.institutionName },
    },
    status: lower<ApplicationStatus>(a.status),
    matchScore: a.matchScore,
    appliedAt: a.appliedAt,
    updatedAt: a.updatedAt,
  };
}

function mapEducation(e: ApiEducationItem): CandidateProfile["education"][number] {
  return {
    degree: e.degree,
    fieldOfStudy: e.fieldOfStudy,
    institutionName: e.institutionName,
    endYear: e.endYear ?? 0,
  };
}

function mapCredential(c: ApiCredentialItem): CandidateProfile["credentials"][number] {
  return {
    type: c.credentialType,
    issuingBody: c.issuingBody ?? "",
    status: lower<VerificationStatus>(c.verificationStatus),
  };
}

/**
 * The backend doesn't compute a completeness score — it's a UI affordance
 * only, so we derive it here from whichever fields the candidate has
 * actually filled in. Weights mirror how much each section matters for a
 * recruiter's first look: headline and at least one education/credential
 * entry carry the most weight.
 */
function computeProfileCompleteness(p: ApiProfile): number {
  let score = 0;
  if (p.headline) score += 25;
  if (p.currentLocation) score += 15;
  if (p.noticePeriodDays != null) score += 10;
  if (p.education.length > 0) score += 25;
  if (p.credentials.length > 0) score += 25;
  return Math.min(score, 100);
}

export function mapProfileResponse(p: ApiProfile): CandidateProfile {
  return {
    id: p.id,
    fullName: p.fullName,
    headline: p.headline ?? "",
    location: p.currentLocation ?? "",
    email: p.email,
    noticePeriodDays: p.noticePeriodDays ?? 0,
    profileCompleteness: computeProfileCompleteness(p),
    education: p.education.map(mapEducation),
    credentials: p.credentials.map(mapCredential),
  };
}

export interface AuthUser {
  id: string;
  fullName: string;
  email: string;
  roles: string[];
  institutionId: string | null;
}

export function mapApiUser(u: ApiUser): AuthUser {
  return {
    id: u.id,
    fullName: u.fullName,
    email: u.email,
    roles: u.roles,
    institutionId: u.institutionId,
  };
}
