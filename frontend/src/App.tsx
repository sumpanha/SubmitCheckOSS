import React, { Suspense, lazy } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { AppShell } from '@/components/layout/AppShell';
import { LandingPage } from '@/pages/LandingPage';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';

const DashboardPage = lazy(() =>
  import('@/pages/DashboardPage').then((m) => ({ default: m.DashboardPage }))
);
const AssignmentsPage = lazy(() =>
  import('@/pages/AssignmentsPage').then((m) => ({ default: m.AssignmentsPage }))
);
const NewAssignmentPage = lazy(() =>
  import('@/pages/NewAssignmentPage').then((m) => ({ default: m.NewAssignmentPage }))
);
const DocumentUploadPage = lazy(() =>
  import('@/pages/DocumentUploadPage').then((m) => ({ default: m.DocumentUploadPage }))
);
const RequirementReviewPage = lazy(() =>
  import('@/pages/RequirementReviewPage').then((m) => ({ default: m.RequirementReviewPage }))
);
const AssignmentAnalysisPage = lazy(() =>
  import('@/pages/AssignmentAnalysisPage').then((m) => ({ default: m.AssignmentAnalysisPage }))
);
const DetailedResultsPage = lazy(() =>
  import('@/pages/DetailedResultsPage').then((m) => ({ default: m.DetailedResultsPage }))
);
const AcademicQualityPage = lazy(() =>
  import('@/pages/AcademicQualityPage').then((m) => ({ default: m.AcademicQualityPage }))
);
const ReportsPage = lazy(() =>
  import('@/pages/ReportsPage').then((m) => ({ default: m.ReportsPage }))
);
const SettingsPage = lazy(() =>
  import('@/pages/SettingsPage').then((m) => ({ default: m.SettingsPage }))
);
const GroupWorkspacePage = lazy(() =>
  import('@/pages/GroupWorkspacePage').then((m) => ({ default: m.GroupWorkspacePage }))
);
const TaskBoardPage = lazy(() =>
  import('@/pages/TaskBoardPage').then((m) => ({ default: m.TaskBoardPage }))
);
const PresentationPlannerPage = lazy(() =>
  import('@/pages/PresentationPlannerPage').then((m) => ({ default: m.PresentationPlannerPage }))
);

function RouteFallback() {
  return (
    <div className="py-12 text-center text-sm text-muted-foreground" role="status">
      Loading view...
    </div>
  );
}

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
  return (
    <AppShell>
      <Suspense fallback={<RouteFallback />}>{children}</Suspense>
    </AppShell>
  );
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
        path="/assignments"
        element={
          <ProtectedRoute>
            <AssignmentsPage />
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
        path="/assignments/:id/quality"
        element={
          <ProtectedRoute>
            <AcademicQualityPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/history"
        element={
          <ProtectedRoute>
            <AcademicQualityPage defaultTab="history" />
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
      <Route
        path="/groups"
        element={
          <ProtectedRoute>
            <GroupWorkspacePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/tasks"
        element={
          <ProtectedRoute>
            <TaskBoardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/presentations"
        element={
          <ProtectedRoute>
            <PresentationPlannerPage />
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
