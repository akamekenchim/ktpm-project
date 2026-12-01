import type { ReactNode } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { AppLayout } from "@/components/layout/AppLayout";
import { Toaster } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import { AuthProvider, useAuth } from "@/context/AuthContext";
import { ThemeProvider } from "@/context/ThemeContext";
import { AccountPage } from "@/pages/account/AccountPage";
import { ApartmentsPage } from "@/pages/admin/ApartmentsPage";
import { ChargesPage } from "@/pages/admin/ChargesPage";
import { DashboardPage } from "@/pages/admin/DashboardPage";
import { FeesPage } from "@/pages/admin/FeesPage";
import { HouseholdsPage } from "@/pages/admin/HouseholdsPage";
import { PaymentsPage } from "@/pages/admin/PaymentsPage";
import { ResidentsPage } from "@/pages/admin/ResidentsPage";
import { StatsPage } from "@/pages/admin/StatsPage";
import { UsersPage } from "@/pages/admin/UsersPage";
import { VehiclesPage } from "@/pages/admin/VehiclesPage";
import { LoginPage } from "@/pages/auth/LoginPage";
import { ResidentChargesPage } from "@/pages/resident/ResidentChargesPage";
import { ResidentHomePage } from "@/pages/resident/ResidentHomePage";
import { ResidentPaymentsPage } from "@/pages/resident/ResidentPaymentsPage";
import type { UserRole } from "@/types/api";

function ProtectedRoute({
  children,
  allowedRoles,
}: {
  children: ReactNode;
  allowedRoles?: UserRole[];
}) {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to={user.role === "ADMIN" ? "/dashboard" : "/my-household"} replace />;
  }
  return <AppLayout>{children}</AppLayout>;
}

function HomeRedirect() {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === "ADMIN" ? "/dashboard" : "/my-household"} replace />;
}

export function App() {
  return (
    <ThemeProvider>
      <TooltipProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/" element={<HomeRedirect />} />

              {/* ADMIN */}
              <Route
                path="/dashboard"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <DashboardPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/stats"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <StatsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/apartments"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <ApartmentsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/households"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <HouseholdsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/residents"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <ResidentsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/vehicles"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <VehiclesPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/fees"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <FeesPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/charges"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <ChargesPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/payments"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <PaymentsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/users"
                element={
                  <ProtectedRoute allowedRoles={["ADMIN"]}>
                    <UsersPage />
                  </ProtectedRoute>
                }
              />

              {/* RESIDENT */}
              <Route
                path="/my-household"
                element={
                  <ProtectedRoute allowedRoles={["RESIDENT"]}>
                    <ResidentHomePage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/my-charges"
                element={
                  <ProtectedRoute allowedRoles={["RESIDENT"]}>
                    <ResidentChargesPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/my-payments"
                element={
                  <ProtectedRoute allowedRoles={["RESIDENT"]}>
                    <ResidentPaymentsPage />
                  </ProtectedRoute>
                }
              />

              {/* SHARED */}
              <Route
                path="/account"
                element={
                  <ProtectedRoute>
                    <AccountPage />
                  </ProtectedRoute>
                }
              />

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </BrowserRouter>
          <Toaster richColors position="top-right" />
        </AuthProvider>
      </TooltipProvider>
    </ThemeProvider>
  );
}

export default App;
