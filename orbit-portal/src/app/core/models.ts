/** API types (see orbit-api). */

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  /** 0-based. */
  page: number;
  size: number;
}

export type Role = 'ADMIN' | 'DEVELOPER';
export type Channel = 'EMAIL' | 'SMS' | 'PUSH' | 'WHATSAPP';

export interface User {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  contactNumber: string;
  role: Role;
  profilePicture: string | null;
  companyId: number | null;
  companyName: string | null;
  active: boolean;
  createdAt: string;
}

export interface LoginResponse {
  token: string;
  expiresIn: number;
  user: User;
}

export interface Company {
  id: number;
  name: string;
  registration: string | null;
  logo: string | null;
}

export interface MiniApp {
  id: number;
  name: string;
  description: string | null;
  logo: string | null;
  contactNumber: string | null;
  companyId: number | null;
  companyName: string | null;
  repositoryUrl: string | null;
  branch: string | null;
  installCommand: string | null;
  buildCommand: string | null;
  outputDir: string | null;
  hasAccessToken: boolean;
  apiKey: string;
  latestVersion: number | null;
  createdAt: string;
}

export type VersionStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type VersionMode = 'DEVELOPMENT' | 'PRODUCTION';

export interface Version {
  id: number;
  miniAppId: number;
  miniAppName: string;
  versionNumber: number;
  displayTitle: string;
  releaseNotes: string | null;
  mode: VersionMode;
  appPush: boolean;
  whatsapp: boolean;
  sms: boolean;
  email: boolean;
  status: VersionStatus;
  packageName: string | null;
  packageSize: number | null;
  downloadUrl: string | null;
  publishedAt: string | null;
  createdAt: string;
}

export type BuildStatus = 'QUEUED' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED';

export interface Build {
  id: number;
  versionId: number;
  versionNumber: number;
  miniAppName: string;
  status: BuildStatus;
  log: string | null;
  startedAt: string | null;
  finishedAt: string | null;
  createdAt: string;
}

export interface Dashboard {
  miniApps: number;
  publishedVersions: number;
  companies: number;
  users: number;
  downloads: number;
  opens: number;
  openEnquiries: number;
  latestVersions: Version[];
}

export interface UsageReport {
  year: number;
  month: number;
  downloads: number;
  opens: number;
  uniqueInstalls: number;
  days: {date: string; downloads: number; opens: number}[];
  apps: {miniAppId: number; miniApp: string; downloads: number; opens: number; uniqueInstalls: number}[];
}

export interface AnalyticsEvent {
  id: number;
  name: string;
  installId: string;
  sessionId: string | null;
  screen: string | null;
  properties: string | null;
  occurredAt: string;
}

export interface FunnelStep {
  name: string;
  installs: number;
  conversion: number;
}

export interface Cohort {
  weekStart: string;
  installs: number;
  retained: number[];
}

/** GET /public/catalogue: published mini apps and the latest release (website, no sign-in). */
export interface PublicCatalogue {
  miniApps: {id: number; name: string; logo: string | null}[];
  latestRelease: {miniApp: string; versionNumber: number; title: string; publishedAt: string} | null;
}

/** Error body of every failed API call. */
export interface ApiError {
  status: number;
  message: string;
  fields?: Record<string, string> | null;
}
