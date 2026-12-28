export type UserRole = 'STUDENT' | 'LECTURER' | 'ADMIN';

export interface UserDto {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  institution?: string | null;
  aiConsentEnabled: boolean;
  aiDetectionEnabled: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserDto;
}

export type AssignmentStatus =
  | 'DRAFT'
  | 'REQUIREMENTS_REVIEW'
  | 'READY_FOR_ANALYSIS'
  | 'ANALYZED'
  | 'SUBMITTED';

export interface AssignmentDto {
  id: string;
  title: string;
  courseCode?: string | null;
  description?: string | null;
  dueDate?: string | null;
  status: AssignmentStatus;
  requirementsConfirmed: boolean;
  createdAt: string;
  updatedAt: string;
}

export type DocumentRole = 'REQUIREMENT' | 'SUBMISSION';
export type FileFormat = 'PDF' | 'DOCX' | 'PPTX' | 'TXT' | 'MP4';
export type ParseStatus = 'PENDING' | 'PARSED' | 'FAILED';

export interface DocumentDto {
  id: string;
  assignmentId: string;
  documentRole: DocumentRole;
  originalFilename: string;
  contentType: string;
  fileFormat: FileFormat;
  fileSizeBytes: number;
  versionNumber: number;
  parseStatus: ParseStatus;
  parseError?: string | null;
  wordCount?: number | null;
  pageCount?: number | null;
  figureCount?: number | null;
  tableCount?: number | null;
  referenceCount?: number | null;
  detectedCitationStyle?: string | null;
  metadataJson?: string | null;
  createdAt: string;
}

export interface DocumentSectionDto {
  id: string;
  sectionOrder: number;
  heading: string;
  headingLevel: number;
  pageNumber?: number | null;
  paragraphStart: number;
  paragraphEnd: number;
  wordCount: number;
  contentText: string;
}

export interface DocumentDetailDto {
  document: DocumentDto;
  sections: DocumentSectionDto[];
}

export type RequirementCategory =
  | 'REQUIRED_SECTION'
  | 'WORD_COUNT'
  | 'CITATION_STYLE'
  | 'MIN_REFERENCES'
  | 'FORMATTING'
  | 'DIAGRAM_OR_TABLE'
  | 'RUBRIC_CRITERION'
  | 'LEARNING_OBJECTIVE'
  | 'SUBMISSION_INSTRUCTION'
  | 'PRESENTATION'
  | 'DEADLINE'
  | 'OTHER';

export interface RequirementItemDto {
  id: string;
  assignmentId: string;
  sourceDocumentId?: string | null;
  category: RequirementCategory;
  title: string;
  description: string;
  sourceQuote?: string | null;
  sourcePage?: number | null;
  expectedValue?: string | null;
  mandatory: boolean;
  extractionSource: 'RULE_ENGINE' | 'AI_ASSISTED' | 'USER_MANUAL';
  userVerified: boolean;
  displayOrder: number;
  createdAt: string;
}

export type FindingStatus =
  | 'MET'
  | 'PARTIALLY_MET'
  | 'NOT_MET'
  | 'NEEDS_MANUAL_REVIEW'
  | 'UNABLE_TO_DETERMINE';

export interface FindingDto {
  id: string;
  requirementItemId?: string | null;
  requirementTitle: string;
  requirementCategory: RequirementCategory;
  status: FindingStatus;
  checkMethod: string;
  explanation: string;
  evidenceExcerpt?: string | null;
  evidencePage?: number | null;
  evidenceHeading?: string | null;
  evidenceParagraphIndex?: number | null;
  recommendation?: string | null;
  aiAssisted: boolean;
}

export interface AnalysisSummaryDto {
  id: string;
  assignmentId: string;
  assignmentTitle: string;
  submissionDocumentId: string;
  submissionFilename: string;
  status: 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED';
  engineVersion: string;
  metCount: number;
  partiallyMetCount: number;
  notMetCount: number;
  manualReviewCount: number;
  unableToDetermineCount: number;
  summaryText?: string | null;
  disclaimerText: string;
  startedAt: string;
  completedAt?: string | null;
}

export interface AnalysisDetailDto {
  run: AnalysisSummaryDto;
  submissionDocument: DocumentDto;
  submissionSections: DocumentSectionDto[];
  findings: FindingDto[];
}

export interface DashboardSummaryDto {
  totalAssignments: number;
  analyzedAssignments: number;
  totalReports: number;
  recentAssignments: AssignmentDto[];
  upcomingDeadlines: AssignmentDto[];
  recentReports: AnalysisSummaryDto[];
}

export interface ApiErrorPayload {
  status: number;
  error: string;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
