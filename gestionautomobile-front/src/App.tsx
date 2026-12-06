import { Navigate, Route, Routes } from "react-router-dom";
import LoginPage from "./pages/frontoffice/LoginPage";
import RegisterPage from "./pages/frontoffice/RegisterPage";
import HomePage from "./pages/frontoffice/HomePage";
import VoituresPage from "./pages/frontoffice/VoituresPage";
import VoitureDetailPage from "./pages/frontoffice/VoitureDetailPage";
import MessagePage from "./pages/frontoffice/MessagePage";
import ReservationPage from "./pages/frontoffice/ReservationPage";
import FaqPage from "./pages/frontoffice/FaqPage";
import CarImportPage from "./pages/backoffice/CarImportPage";
import DashboardPage from "./pages/backoffice/DashboardPage";
import AdminCarListPage from "./pages/backoffice/AdminCarListPage";
import VideoMediaPage from "./pages/backoffice/VideoMediaPage";
import AdminMessageListPage from "./pages/backoffice/AdminMessageListPage";
import AdminReservationListPage from "./pages/backoffice/AdminReservationListPage";
import AdminReservationSalePage from "./pages/backoffice/AdminReservationSalePage";
import AdminReservationPaymentPage from "./pages/backoffice/AdminReservationPaymentPage";
import ProtectedRoute from "./components/ProtectedRoute";
import AdminLayout from "./components/layout/AdminLayout";
import FrontLayout from "./components/layout/FrontLayout";

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/home" replace />} />
      <Route element={<FrontLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/home" element={<HomePage />} />
        <Route path="/voitures/:id" element={<VoitureDetailPage />} />
        <Route path="/voitures" element={<VoituresPage />} />
        <Route path="/messages" element={<ProtectedRoute role="CLIENT"><MessagePage /></ProtectedRoute>} />
        <Route path="/faq" element={<FaqPage />} />
        <Route path="/reservation" element={<ReservationPage />} />
      </Route>
      <Route path="/admin" element={<LoginPage adminLogin />} />
      <Route element={<ProtectedRoute role="ADMIN"><AdminLayout /></ProtectedRoute>}>
        <Route path="/admin/dashboard" element={<DashboardPage />} />
        <Route path="/admin/voitures" element={<AdminCarListPage />} />
        <Route path="/admin/import-voitures" element={<CarImportPage />} />
        <Route path="/admin/medias/videos" element={<VideoMediaPage />} />
        <Route path="/admin/messages" element={<AdminMessageListPage />} />
        <Route path="/admin/reservations/non-confirmees" element={<AdminReservationListPage />} />
        <Route path="/admin/ventes/nouvelle" element={<AdminReservationSalePage />} />
        <Route path="/admin/paiement" element={<AdminReservationPaymentPage />} />
      </Route>
    </Routes>
  );
}