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

export type GroupRole = 'OWNER' | 'MEMBER' | 'REVIEWER';

export interface GroupMemberDto {
  id: string;
  groupId: string;
  userId?: string | null;
  memberName: string;
  memberEmail: string;
  role: GroupRole;
  preferredFocus?: string | null;
  availabilityHours: number;
  joinedAt: string;
}

export interface ProjectGroupDto {
  id: string;
  name: string;
  courseCode?: string | null;
  description?: string | null;
  assignmentId?: string | null;
  dueDate?: string | null;
  createdBy: string;
  members: GroupMemberDto[];
  createdAt: string;
  updatedAt: string;
}

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'REVIEW' | 'DONE';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH';

export interface TaskDto {
  id: string;
  groupId: string;
  groupName: string;
  title: string;
  description?: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  estimatedHours: number;
  assigneeMemberId?: string | null;
  assigneeName?: string | null;
  dueDate?: string | null;
  sourceRequirementId?: string | null;
  approved: boolean;
  displayOrder: number;
  createdAt: string;
  updatedAt: string;
}

export interface TaskCommentDto {
  id: string;
  taskId: string;
  authorId: string;
  authorName: string;
  body: string;
  createdAt: string;
}

export interface ActivityLogDto {
  id: string;
  groupId: string;
  taskId?: string | null;
  actorName: string;
  actionSummary: string;
  createdAt: string;
}

export interface PresentationSegmentDto {
  id: string;
  segmentOrder: number;
  memberId?: string | null;
  speakerName: string;
  sectionTitle: string;
  topics: string[];
  speakingNotes: string;
  transitionCue?: string | null;
  allocatedSeconds: number;
  sourceSectionHeading?: string | null;
  sourcePage?: number | null;
}

export interface PresentationPlanDto {
  id: string;
  groupId: string;
  assignmentId?: string | null;
  sourceDocumentId?: string | null;
  sourceDocumentFilename?: string | null;
  title: string;
  totalDurationMinutes: number;
  practiceChecklist: string[];
  segments: PresentationSegmentDto[];
  createdAt: string;
  updatedAt: string;
}

export interface DashboardSummaryDto {
  totalAssignments: number;
  analyzedAssignments: number;
  totalReports: number;
  activeGroupCount: number;
  openMyTasksCount: number;
  recentAssignments: AssignmentDto[];
  upcomingDeadlines: AssignmentDto[];
  recentReports: AnalysisSummaryDto[];
  activeGroups: ProjectGroupDto[];
  myTasks: TaskDto[];
}

export type CitationStyle = 'APA_7' | 'MLA_9' | 'IEEE' | 'HARVARD';

export interface CitationIssueDto {
  type: string;
  severity: string;
  excerpt: string;
  message: string;
  suggestedFix: string;
}

export interface CitationCheckDto {
  id: string;
  assignmentId: string;
  documentId: string;
  documentFilename: string;
  targetStyle: CitationStyle;
  harvardVariant?: string | null;
  inTextCount: number;
  referenceCount: number;
  issueCount: number;
  issues: CitationIssueDto[];
  disclaimerText: string;
  createdAt: string;
}

export interface CorpusDocumentDto {
  id: string;
  title: string;
  sourceLabel: string;
  wordCount: number;
  createdAt: string;
}

export interface SimilarityMatchDto {
  matchType: 'EXACT' | 'NEAR_DUPLICATE';
  matchedSourceTitle: string;
  matchedSourceLabel: string;
  passageSimilarityPercent: number;
  submissionExcerpt: string;
  sourceExcerpt: string;
}

export interface SimilarityCheckDto {
  id: string;
  assignmentId: string;
  sourceDocumentId: string;
  sourceFilename: string;
  comparedDocumentCount: number;
  overallSimilarityPercent: number;
  exactMatchCount: number;
  nearDuplicateCount: number;
  matches: SimilarityMatchDto[];
  scopeDescription: string;
  disclaimerText: string;
  createdAt: string;
}

export interface RevisionNoteDto {
  id: string;
  documentId: string;
  authorName: string;
  noteText: string;
  createdAt: string;
}

export interface RevisionVersionDto {
  documentId: string;
  versionNumber: number;
  originalFilename: string;
  fileFormat: FileFormat;
  wordCount: number;
  pageCount: number;
  wordCountDeltaFromPrevious?: number | null;
  changeSummary: string;
  uploadedAt: string;
  notes: RevisionNoteDto[];
}

export interface RevisionTimelineDto {
  assignmentId: string;
  versions: RevisionVersionDto[];
  authorshipDisclaimer: string;
}

export interface VersionDiffDto {
  fromDocumentId: string;
  fromVersion: number;
  fromFilename: string;
  toDocumentId: string;
  toVersion: number;
  toFilename: string;
  wordDelta: number;
  pageDelta: number;
  addedHeadings: string[];
  removedHeadings: string[];
  addedSampleLines: string[];
  removedSampleLines: string[];
  summary: string;
}

export interface AiSignalsResponse {
  status: 'DISABLED' | 'UNAVAILABLE';
  experimental: boolean;
  optedIn: boolean;
  modelConfigured: boolean;
  message: string;
  importantLimitations: string[];
}

export interface ApiErrorPayload {
  status: number;
  error: string;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
