import { Navigate, Route, Routes } from "react-router-dom";
import LoginPage from "./pages/frontoffice/LoginPage";
import RegisterPage from "./pages/frontoffice/RegisterPage";
import SiteVoituresPage from "./pages/frontoffice/SiteVoituresPage";
import VoituresPage from "./pages/frontoffice/VoituresPage";
import VoitureDetailPage from "./pages/frontoffice/VoitureDetailPage";
import MessagePage from "./pages/frontoffice/MessagePage";
import ReservationPage from "./pages/frontoffice/ReservationPage";
import FaqPage from "./pages/frontoffice/FaqPage";
import CarImportPage from "./pages/backoffice/CarImportPage";
import DashboardPage from "./pages/backoffice/DashboardPage";
import ProtectedRoute from "./components/ProtectedRoute";

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/home" replace />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/home" element={<SiteVoituresPage />} />
      <Route path="/voitures/:id" element={<VoitureDetailPage />} />
      <Route path="/voitures" element={<VoituresPage />} />
      <Route path="/catalogue-html" element={<SiteVoituresPage />} />
      <Route path="/messages" element={<ProtectedRoute role="CLIENT"><MessagePage /></ProtectedRoute>} />
      <Route path="/faq" element={<FaqPage />} />
      <Route path="/reservation" element={<ReservationPage />} />
      <Route path="/admin" element={<Navigate to="/admin/dashboard" replace />} />
      <Route path="/admin/dashboard" element={<ProtectedRoute role="ADMIN"><DashboardPage /></ProtectedRoute>} />
      <Route path="/admin/import-voitures" element={<ProtectedRoute role="ADMIN"><CarImportPage /></ProtectedRoute>} />
    </Routes>
  );
}