import { BrowserRouter, Navigate, Route, Routes, useLocation } from "react-router-dom";
import type { ReactNode } from "react";
import { AuthProvider, homePath, useAuth } from "./auth/AuthContext";
import { ToastProvider } from "./components/Toast";
import { Layout } from "./components/Layout";
import type { Role } from "./types";
import { LoginPage } from "./pages/LoginPage";
import { DashboardPage } from "./pages/DashboardPage";
import { ToursPage } from "./pages/ToursPage";
import { TimelinePage } from "./pages/TimelinePage";
import { GroupProgramPage } from "./pages/GroupProgramPage";
import { JournalPage } from "./pages/JournalPage";
import { ReportsPage } from "./pages/ReportsPage";
import { GroupsPage } from "./pages/GroupsPage";
import { TouristsPage } from "./pages/TouristsPage";
import { EventsPage } from "./pages/EventsPage";
import { SupportPage } from "./pages/SupportPage";
import { ContractsPage } from "./pages/ContractsPage";
import { PublicLayout } from "./pages/public/PublicLayout";
import { CatalogPage } from "./pages/public/CatalogPage";
import { PublicTourPage } from "./pages/public/PublicTourPage";
import { BookingPage } from "./pages/public/BookingPage";
import { PaymentPage } from "./pages/public/PaymentPage";
import { SuccessPage } from "./pages/public/SuccessPage";

function Forbidden() {
  return (
    <div className="card" style={{ maxWidth: 520, margin: "40px auto", textAlign: "center" }}>
      <p className="section-title__kicker">403 · запрещено</p>
      <h2 style={{ margin: "8px 0 10px" }}>Экран недоступен для вашей роли</h2>
      <div className="actions-row" style={{ justifyContent: "center" }}>
        <a className="btn btn--primary btn--md" href="/">
          На главную
        </a>
      </div>
    </div>
  );
}

function Protected({ children, roles }: { children: ReactNode; roles?: Role[] }) {
  const { session, role } = useAuth();
  const location = useLocation();

  if (!session) {
    return <Navigate to="/catalog" replace state={{ from: location.pathname }} />;
  }
  if (roles && role && !roles.includes(role)) {
    return <Forbidden />;
  }
  return <>{children}</>;
}

function NotFound() {
  return (
    <div className="card" style={{ maxWidth: 480, margin: "40px auto", textAlign: "center" }}>
      <p className="section-title__kicker">404</p>
      <h2 style={{ margin: "8px 0 10px" }}>Маршрут не найден</h2>
    </div>
  );
}

function LoginRoute() {
  const { session, role } = useAuth();
  if (session) {
    return <Navigate to={homePath(role)} replace />;
  }
  return <LoginPage />;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
        <Routes>
          <Route path="/login" element={<LoginRoute />} />
          <Route element={<PublicLayout />}>
            <Route path="/catalog" element={<CatalogPage />} />
            <Route path="/catalog/:id" element={<PublicTourPage />} />
            <Route path="/booking/:tourId" element={<BookingPage />} />
            <Route path="/payment/:contractId" element={<PaymentPage />} />
            <Route path="/success/:contractId" element={<SuccessPage />} />
          </Route>
          <Route
            element={
              <Protected>
                <Layout />
              </Protected>
            }
          >
            <Route
              path="/"
              element={
                <Protected roles={["MANAGER"]}>
                  <DashboardPage />
                </Protected>
              }
            />
            <Route
              path="/tours"
              element={
                <Protected roles={["MANAGER"]}>
                  <ToursPage />
                </Protected>
              }
            />
            <Route
              path="/tours/:id"
              element={
                <Protected roles={["MANAGER"]}>
                  <TimelinePage />
                </Protected>
              }
            />
            <Route
              path="/groups/:groupId/program"
              element={
                <Protected roles={["MANAGER"]}>
                  <GroupProgramPage />
                </Protected>
              }
            />
            <Route
              path="/journal"
              element={
                <Protected roles={["MANAGER"]}>
                  <JournalPage />
                </Protected>
              }
            />
            <Route
              path="/reports"
              element={
                <Protected roles={["MANAGER"]}>
                  <ReportsPage />
                </Protected>
              }
            />
            <Route
              path="/groups"
              element={
                <Protected roles={["MANAGER"]}>
                  <GroupsPage />
                </Protected>
              }
            />
            <Route
              path="/tourists"
              element={
                <Protected roles={["MANAGER"]}>
                  <TouristsPage />
                </Protected>
              }
            />
            <Route
              path="/events"
              element={
                <Protected roles={["MANAGER"]}>
                  <EventsPage />
                </Protected>
              }
            />
            <Route
              path="/support"
              element={
                <Protected roles={["MANAGER"]}>
                  <SupportPage />
                </Protected>
              }
            />
            <Route
              path="/contracts"
              element={
                <Protected roles={["MANAGER"]}>
                  <ContractsPage />
                </Protected>
              }
            />
            <Route path="*" element={<NotFound />} />
          </Route>
        </Routes>
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
