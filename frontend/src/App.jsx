import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { AdminSettingsPage } from './pages/AdminSettingsPage';
import { AttendancePage } from './pages/AttendancePage';
import { DashboardPage } from './pages/DashboardPage';
import { DepartmentsDesignationsPage } from './pages/DepartmentsDesignationsPage';
import { EmployeesPage } from './pages/EmployeesPage';
import { LeavesPage } from './pages/LeavesPage';
import { LoginPage } from './pages/LoginPage';
import { MyProfilePage } from './pages/MyProfilePage';
import { NotificationsPage } from './pages/NotificationsPage';
import { OnboardingPage } from './pages/OnboardingPage';
import { PayrollPage } from './pages/PayrollPage';
import { PerformancePage } from './pages/PerformancePage';
import { RecruitmentPage } from './pages/RecruitmentPage';
import { ReportsPage } from './pages/ReportsPage';

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />

            <Route element={<ProtectedRoute />}>
              <Route element={<Layout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/my-profile" element={<MyProfilePage />} />
                <Route path="/onboarding" element={<OnboardingPage />} />
                <Route path="/notifications" element={<NotificationsPage />} />
                <Route path="/attendance" element={<AttendancePage />} />
                <Route path="/leaves" element={<LeavesPage />} />
                <Route path="/payroll" element={<PayrollPage />} />
                <Route path="/performance" element={<PerformancePage />} />

                <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER']} />}>
                  <Route path="/employees" element={<EmployeesPage />} />
                  <Route path="/organization" element={<DepartmentsDesignationsPage />} />
                  <Route path="/recruitment" element={<RecruitmentPage />} />
                  <Route path="/reports" element={<ReportsPage />} />
                </Route>

                <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN']} />}>
                  <Route path="/admin" element={<AdminSettingsPage />} />
                </Route>
              </Route>
            </Route>

            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
