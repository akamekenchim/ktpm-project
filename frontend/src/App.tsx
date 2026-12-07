import { BrowserRouter, Navigate, Outlet, Route, Routes } from "react-router-dom";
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

function ProtectedRoute({ allowedRoles }: { allowedRoles?: UserRole[] }) {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to={user.role === "ADMIN" ? "/dashboard" : "/my-household"} replace />;
  }
  return (
    <AppLayout>
      <Outlet />
    </AppLayout>
  );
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

              <Route element={<ProtectedRoute allowedRoles={["ADMIN"]} />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/stats" element={<StatsPage />} />
                <Route path="/apartments" element={<ApartmentsPage />} />
                <Route path="/households" element={<HouseholdsPage />} />
                <Route path="/residents" element={<ResidentsPage />} />
                <Route path="/vehicles" element={<VehiclesPage />} />
                <Route path="/fees" element={<FeesPage />} />
                <Route path="/charges" element={<ChargesPage />} />
                <Route path="/payments" element={<PaymentsPage />} />
                <Route path="/users" element={<UsersPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={["RESIDENT"]} />}>
                <Route path="/my-household" element={<ResidentHomePage />} />
                <Route path="/my-charges" element={<ResidentChargesPage />} />
                <Route path="/my-payments" element={<ResidentPaymentsPage />} />
              </Route>

              <Route element={<ProtectedRoute />}>
                <Route path="/account" element={<AccountPage />} />
              </Route>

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
