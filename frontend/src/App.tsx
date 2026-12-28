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
const UnifiedFileCheckerPage = lazy(() =>
  import('@/pages/UnifiedFileCheckerPage').then((m) => ({ default: m.UnifiedFileCheckerPage }))
);
const UnifiedGroupHubPage = lazy(() =>
  import('@/pages/UnifiedGroupHubPage').then((m) => ({ default: m.UnifiedGroupHubPage }))
);
const MyTasksPage = lazy(() =>
  import('@/pages/MyTasksPage').then((m) => ({ default: m.MyTasksPage }))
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

      {/* 5 Clean Primary Destinations */}
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/check"
        element={
          <ProtectedRoute>
            <UnifiedFileCheckerPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/check/:id"
        element={
          <ProtectedRoute>
            <UnifiedFileCheckerPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/workspace"
        element={
          <ProtectedRoute>
            <UnifiedGroupHubPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/my-tasks"
        element={
          <ProtectedRoute>
            <MyTasksPage />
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

      {/* Deep-link & backward-compatible routes */}
      <Route path="/assignments" element={<Navigate to="/check" replace />} />
      <Route path="/assignments/new" element={<Navigate to="/check" replace />} />
      <Route
        path="/assignments/:id/upload"
        element={
          <ProtectedRoute>
            <UnifiedFileCheckerPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/requirements"
        element={
          <ProtectedRoute>
            <UnifiedFileCheckerPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assignments/:id/analysis"
        element={
          <ProtectedRoute>
            <UnifiedFileCheckerPage />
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
      <Route path="/groups" element={<Navigate to="/workspace?tab=team" replace />} />
      <Route path="/tasks" element={<Navigate to="/workspace?tab=tasks" replace />} />
      <Route path="/presentations" element={<Navigate to="/workspace?tab=presentation" replace />} />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
