/**
 * Shared response shapes mirroring the backend DTOs. Kept in one place so
 * RTK Query slices and components share a single source of truth and a
 * mismatch surfaces as a TypeScript error.
 */

export type Role = 'JOBSEEKER' | 'EMPLOYER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'SUSPENDED' | 'DELETED';
export type Availability = 'IMMEDIATE' | 'WITHIN_15_DAYS' | 'WITHIN_30_DAYS' | 'FLEXIBLE';
export type CompanySize = 'SOLO' | 'SMALL' | 'MEDIUM' | 'LARGE' | 'ENTERPRISE';

export type JobType =
  | 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP' | 'GIG' | 'FREELANCE';
export type WorkMode = 'ONSITE' | 'REMOTE' | 'HYBRID';
export type SalaryPeriod = 'HOURLY' | 'DAILY' | 'MONTHLY' | 'YEARLY';
export type JobStatus =
  | 'DRAFT' | 'PENDING_REVIEW' | 'ACTIVE' | 'PAUSED' | 'CLOSED' | 'REJECTED';

export type ApplicationStatus =
  | 'SUBMITTED' | 'VIEWED' | 'SHORTLISTED' | 'INTERVIEW_SCHEDULED'
  | 'REJECTED' | 'HIRED' | 'WITHDRAWN';

export type NotificationType =
  | 'APPLICATION_RECEIVED' | 'APPLICATION_STATUS_CHANGED'
  | 'JOB_MATCH' | 'JOB_APPROVED' | 'JOB_REJECTED'
  | 'ACCOUNT_VERIFIED' | 'SYSTEM';

export type NotificationChannel = 'IN_APP' | 'EMAIL' | 'SMS' | 'PUSH';

export type ReportTarget = 'JOB' | 'USER' | 'APPLICATION';
export type ReportReason = 'SPAM' | 'FRAUD' | 'INAPPROPRIATE' | 'MISLEADING' | 'OTHER';
export type ReportStatus = 'OPEN' | 'REVIEWING' | 'RESOLVED' | 'DISMISSED';

export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export interface UserResponse {
  id: string;
  phone?: string;
  email?: string;
  fullName?: string;
  role: Role;
  status: UserStatus;
  phoneVerified: boolean;
  emailVerified: boolean;
  profilePictureUrl?: string;
  locale?: string;
  createdAt?: string;
  lastLoginAt?: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
  user: UserResponse;
}

export interface JobseekerProfile {
  id: string;
  userId: string;
  headline?: string;
  bio?: string;
  skills: string[];
  experienceYears: number;
  currentLocation?: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
  preferredRadiusKm: number;
  preferredJobTypes: string[];
  expectedSalaryMin?: number;
  expectedSalaryMax?: number;
  resumeUrl?: string;
  availability: Availability;
  languages: string[];
}

export interface EmployerProfile {
  id: string;
  userId?: string;
  companyName: string;
  companyLogoUrl?: string;
  companySize?: CompanySize;
  industry?: string;
  website?: string;
  description?: string;
  gstNumber?: string;
  verified: boolean;
  primaryLocation?: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
}

export interface JobResponse {
  id: string;
  employerId?: string;
  companyName?: string;
  title: string;
  slug: string;
  description: string;
  responsibilities?: string;
  requirements?: string;
  skillsRequired: string[];
  jobType: JobType;
  workMode: WorkMode;
  experienceMin: number;
  experienceMax: number;
  salaryMin?: number;
  salaryMax?: number;
  salaryPeriod: SalaryPeriod;
  currency: string;
  location?: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
  vacancies: number;
  status: JobStatus;
  expiresAt?: string;
  viewCount: number;
  applicationCount: number;
  publishedAt?: string;
  createdAt?: string;
  distanceMeters?: number;
}

export interface JobSearchHit {
  id: string;
  slug: string;
  title: string;
  city?: string;
  jobType: string;
  workMode: string;
  salaryMin?: number;
  salaryMax?: number;
  currency: string;
  employerId?: string;
  companyName?: string;
  distanceMeters?: number;
  relevanceScore?: number;
  publishedAt?: string;
}

export interface ApplicationResponse {
  id: string;
  jobId?: string;
  jobTitle?: string;
  jobseekerId?: string;
  coverLetter?: string;
  resumeUrl?: string;
  expectedSalary?: number;
  status: ApplicationStatus;
  statusHistory: Array<Record<string, unknown>>;
  employerNotes?: string;
  appliedAt: string;
  updatedAt: string;
}

export interface SavedJobResponse {
  id: string;
  jobseekerId?: string;
  savedAt: string;
  job?: JobResponse;
}

export interface NotificationResponse {
  id: string;
  type: NotificationType;
  title: string;
  body?: string;
  payload: Record<string, unknown>;
  channel: NotificationChannel;
  delivered: boolean;
  readAt?: string;
  createdAt: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
  hasNext: boolean;
  hasPrev: boolean;
}

export interface ApiResponse<T> {
  success: boolean;
  data?: T;
  message?: string;
  timestamp?: string;
}

export interface ReportResponse {
  id: string;
  reporterId?: string;
  targetType: ReportTarget;
  targetId: string;
  reason: ReportReason;
  details?: string;
  status: ReportStatus;
  adminNotes?: string;
  resolvedById?: string;
  createdAt: string;
  resolvedAt?: string;
}

export interface AnalyticsSnapshot {
  users: Record<string, number>;
  usersByRole: Record<string, number>;
  jobs: Record<string, number>;
  applications: Record<string, number>;
  reports: Record<string, number>;
  activeJobs: number;
  verifiedEmployers: number;
  totalJobs: number;
  totalUsers: number;
  totalApplications: number;
  openReports: number;
}
