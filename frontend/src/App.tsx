import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { AppShell } from '@/components/layout/AppShell';
import { LandingPage } from '@/pages/LandingPage';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { NewAssignmentPage } from '@/pages/NewAssignmentPage';
import { DocumentUploadPage } from '@/pages/DocumentUploadPage';
import { RequirementReviewPage } from '@/pages/RequirementReviewPage';
import { AssignmentAnalysisPage } from '@/pages/AssignmentAnalysisPage';
import { DetailedResultsPage } from '@/pages/DetailedResultsPage';
import { ReportsPage } from '@/pages/ReportsPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { RoadmapPlaceholderPage } from '@/pages/RoadmapPlaceholderPage';

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center text-sm text-muted-foreground">
        Loading workspace...
      </div>
    );
  }
  if (!user) return <Navigate to="/login" replace />;
  return <AppShell>{children}</AppShell>;
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/new"
        element={
          <ProtectedRoute>
            <NewAssignmentPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/upload"
        element={
          <ProtectedRoute>
            <DocumentUploadPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/requirements"
        element={
          <ProtectedRoute>
            <RequirementReviewPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/analysis"
        element={
          <ProtectedRoute>
            <AssignmentAnalysisPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/results/:analysisId"
        element={
          <ProtectedRoute>
            <DetailedResultsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/reports"
        element={
          <ProtectedRoute>
            <ReportsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/settings"
        element={
          <ProtectedRoute>
            <SettingsPage />
          </ProtectedRoute>
        }
      />

      {/* Phase 2 planned collaboration routes */}
      <Route
        path="/groups"
        element={
          <ProtectedRoute>
            <RoadmapPlaceholderPage
              title="Group Workspace"
              phase="Phase 2"
              summary="Create collaborative project workspaces, invite classmates, assign roles, and share responsibility plans."
              plannedItems={[
                'Group creation, member invitations, and role-based permissions',
                'Requirement-driven fair task distribution proposals with member approval',
                'Exportable individual and group responsibility plans (Share Plan)',
              ]}
            />
          </ProtectedRoute>
        }
      />
      <Route
        path="/tasks"
        element={
          <ProtectedRoute>
            <RoadmapPlaceholderPage
              title="Task Board & My Tasks"
              phase="Phase 2"
              summary="Track group deliverables on a Kanban board and manage personal deadlines."
              plannedItems={[
                'Kanban columns: To Do, In Progress, Review, Done',
                'My Tasks view with personal responsibilities, due dates, and rehearsal timer',
                'Task comments, attachments, and activity history',
              ]}
            />
          </ProtectedRoute>
        }
      />
      <Route
        path="/presentations"
        element={
          <ProtectedRoute>
            <RoadmapPlaceholderPage
              title="Presentation Role Planner"
              phase="Phase 2"
              summary="Distribute presentation sections and speaking time grounded in your uploaded assignment."
              plannedItems={[
                'Auto-assign topics and balance speaking time across team members',
                'Document-grounded speaking notes and suggested speaker transitions',
                'Interactive rehearsal timer and exportable presentation plan',
              ]}
            />
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
