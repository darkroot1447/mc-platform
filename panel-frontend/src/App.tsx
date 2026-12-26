import { Navigate, Route, Routes } from "react-router-dom";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import DashboardPage from "./pages/DashboardPage";
import CreateServerPage from "./pages/CreateServerPage";
import ConsolePage from "./pages/ConsolePage";
import FileManagerPage from "./pages/FileManagerPage";
import { useAuth } from "./context/AuthContext";
import { ReactNode } from "react";

function RequireAuth({ children }: { children: ReactNode }) {
  const { token } = useAuth();
  if (!token) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route
        path="/"
        element={
          <RequireAuth>
            <DashboardPage />
          </RequireAuth>
        }
      />
      <Route
        path="/servers/new"
        element={
          <RequireAuth>
            <CreateServerPage />
          </RequireAuth>
        }
      />
      <Route
        path="/servers/:id/console"
        element={
          <RequireAuth>
            <ConsolePage />
          </RequireAuth>
        }
      />
      <Route
        path="/servers/:id/files"
        element={
          <RequireAuth>
            <FileManagerPage />
          </RequireAuth>
        }
      />
    </Routes>
  );
}
