import type {
  AnalysisDetailDto,
  AnalysisSummaryDto,
  ApiErrorPayload,
  AssignmentDto,
  AuthResponse,
  DashboardSummaryDto,
  DocumentDetailDto,
  DocumentDto,
  DocumentRole,
  RequirementCategory,
  RequirementItemDto,
  UserDto,
} from '@/types/api';

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';
const TOKEN_KEY = 'submitcheck_token';

export class ApiError extends Error {
  status: number;
  code: string;
  fieldErrors?: Record<string, string>;

  constructor(payload: ApiErrorPayload) {
    super(payload.message || 'Request failed');
    this.status = payload.status;
    this.code = payload.code;
    this.fieldErrors = payload.fieldErrors;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(init.headers);
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    ...init,
    headers,
  });

  if (response.status === 204) {
    return undefined as T;
  }

  if (!response.ok) {
    let payload: ApiErrorPayload = {
      status: response.status,
      error: response.statusText,
      code: 'HTTP_ERROR',
      message: `Request failed with status ${response.status}`,
    };
    try {
      payload = await response.json();
    } catch {
      // keep default
    }
    throw new ApiError(payload);
  }

  return response.json() as Promise<T>;
}

export const api = {
  // Auth
  register(body: { fullName: string; email: string; password: string; institution?: string }) {
    return request<AuthResponse>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify(body),
    });
  },
  login(body: { email: string; password: string }) {
    return request<AuthResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify(body),
    });
  },
  getMe() {
    return request<UserDto>('/api/v1/users/me');
  },
  updateMe(body: {
    fullName?: string;
    institution?: string;
    aiConsentEnabled?: boolean;
    aiDetectionEnabled?: boolean;
  }) {
    return request<UserDto>('/api/v1/users/me', {
      method: 'PATCH',
      body: JSON.stringify(body),
    });
  },

  // Dashboard
  getDashboard() {
    return request<DashboardSummaryDto>('/api/v1/dashboard');
  },

  // Assignments
  listAssignments() {
    return request<AssignmentDto[]>('/api/v1/assignments');
  },
  createAssignment(body: {
    title: string;
    courseCode?: string;
    description?: string;
    dueDate?: string | null;
  }) {
    return request<AssignmentDto>('/api/v1/assignments', {
      method: 'POST',
      body: JSON.stringify(body),
    });
  },
  getAssignment(id: string) {
    return request<AssignmentDto>(`/api/v1/assignments/${id}`);
  },
  deleteAssignment(id: string) {
    return request<void>(`/api/v1/assignments/${id}`, { method: 'DELETE' });
  },

  // Documents
  listDocuments(assignmentId: string) {
    return request<DocumentDto[]>(`/api/v1/assignments/${assignmentId}/documents`);
  },
  uploadDocument(assignmentId: string, role: DocumentRole, file: File) {
    const form = new FormData();
    form.append('file', file);
    return request<DocumentDetailDto>(
      `/api/v1/assignments/${assignmentId}/documents?role=${encodeURIComponent(role)}`,
      {
        method: 'POST',
        body: form,
      }
    );
  },
  deleteDocument(assignmentId: string, documentId: string) {
    return request<void>(`/api/v1/assignments/${assignmentId}/documents/${documentId}`, {
      method: 'DELETE',
    });
  },

  // Requirements
  extractRequirements(assignmentId: string, documentId?: string) {
    const qs = documentId ? `?documentId=${encodeURIComponent(documentId)}` : '';
    return request<RequirementItemDto[]>(
      `/api/v1/assignments/${assignmentId}/requirements/extract${qs}`,
      { method: 'POST' }
    );
  },
  listRequirements(assignmentId: string) {
    return request<RequirementItemDto[]>(`/api/v1/assignments/${assignmentId}/requirements`);
  },
  createRequirement(
    assignmentId: string,
    body: {
      category: RequirementCategory;
      title: string;
      description: string;
      expectedValue?: string;
      mandatory?: boolean;
    }
  ) {
    return request<RequirementItemDto>(`/api/v1/assignments/${assignmentId}/requirements`, {
      method: 'POST',
      body: JSON.stringify(body),
    });
  },
  updateRequirement(
    assignmentId: string,
    requirementId: string,
    body: Partial<{
      category: RequirementCategory;
      title: string;
      description: string;
      expectedValue: string;
      mandatory: boolean;
      userVerified: boolean;
    }>
  ) {
    return request<RequirementItemDto>(
      `/api/v1/assignments/${assignmentId}/requirements/${requirementId}`,
      {
        method: 'PATCH',
        body: JSON.stringify(body),
      }
    );
  },
  deleteRequirement(assignmentId: string, requirementId: string) {
    return request<void>(`/api/v1/assignments/${assignmentId}/requirements/${requirementId}`, {
      method: 'DELETE',
    });
  },
  confirmRequirements(assignmentId: string) {
    return request<RequirementItemDto[]>(
      `/api/v1/assignments/${assignmentId}/requirements/confirm`,
      { method: 'POST' }
    );
  },

  // Analyses & Reports
  runAnalysis(assignmentId: string, submissionDocumentId?: string) {
    return request<AnalysisDetailDto>(`/api/v1/assignments/${assignmentId}/analyses`, {
      method: 'POST',
      body: JSON.stringify({ submissionDocumentId: submissionDocumentId ?? null }),
    });
  },
  listAssignmentAnalyses(assignmentId: string) {
    return request<AnalysisSummaryDto[]>(`/api/v1/assignments/${assignmentId}/analyses`);
  },
  getAnalysis(analysisId: string) {
    return request<AnalysisDetailDto>(`/api/v1/analyses/${analysisId}`);
  },
  listReports() {
    return request<AnalysisSummaryDto[]>('/api/v1/reports');
  },
  async downloadReport(analysisId: string, format: 'markdown' | 'json') {
    const token = getStoredToken();
    const res = await fetch(
      `${BASE_URL}/api/v1/analyses/${analysisId}/report?format=${format}`,
      {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      }
    );
    if (!res.ok) {
      throw new Error('Could not download analysis report.');
    }
    const blob = await res.blob();
    const ext = format === 'json' ? 'json' : 'md';
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `submitcheck-report-${analysisId.slice(0, 8)}.${ext}`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  },
};
