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
import AdminCarListPage from "./pages/backoffice/AdminCarListPage";
import AdminCarFormPage from "./pages/backoffice/AdminCarFormPage";
import VideoMediaPage from "./pages/backoffice/VideoMediaPage";
import AdminMessageListPage from "./pages/backoffice/AdminMessageListPage";
import AdminReservationListPage from "./pages/backoffice/AdminReservationListPage";
import AdminReservationDepositListPage from "./pages/backoffice/AdminReservationDepositListPage";
import AdminReservationFormPage from "./pages/backoffice/AdminReservationFormPage";
import AdminReservationSalePage from "./pages/backoffice/AdminReservationSalePage";
import AdminReservationPaymentPage from "./pages/backoffice/AdminReservationPaymentPage";
import AdminSalePaymentListPage from "./pages/backoffice/AdminSalePaymentListPage";
import AdminExpenseListPage from "./pages/backoffice/AdminExpenseListPage";
import AdminSellerProfilePage from "./pages/backoffice/AdminSellerProfilePage";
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
      <Route path="/admin" element={<LoginPage adminLogin />} />
      <Route path="/admin/dashboard" element={<ProtectedRoute role="ADMIN"><DashboardPage /></ProtectedRoute>} />
      <Route path="/admin/voitures" element={<ProtectedRoute role="ADMIN"><AdminCarListPage /></ProtectedRoute>} />
      <Route path="/admin/voitures/nouvelle" element={<ProtectedRoute role="ADMIN"><AdminCarFormPage /></ProtectedRoute>} />
      <Route path="/admin/import-voitures" element={<ProtectedRoute role="ADMIN"><CarImportPage /></ProtectedRoute>} />
      <Route path="/admin/medias/videos" element={<ProtectedRoute role="ADMIN"><VideoMediaPage /></ProtectedRoute>} />
      <Route path="/admin/messages" element={<ProtectedRoute role="ADMIN"><AdminMessageListPage /></ProtectedRoute>} />
      <Route path="/admin/depenses" element={<ProtectedRoute role="ADMIN"><AdminExpenseListPage /></ProtectedRoute>} />
      <Route path="/admin/reservations/non-confirmees" element={<ProtectedRoute role="ADMIN"><AdminReservationListPage /></ProtectedRoute>} />
      <Route path="/admin/reservations/avec-acompte" element={<ProtectedRoute role="ADMIN"><AdminReservationDepositListPage /></ProtectedRoute>} />
      <Route path="/admin/reservations/nouvelle" element={<ProtectedRoute role="ADMIN"><AdminReservationFormPage /></ProtectedRoute>} />
      <Route path="/admin/ventes/nouvelle" element={<ProtectedRoute role="ADMIN"><AdminReservationSalePage /></ProtectedRoute>} />
      <Route path="/admin/paiement" element={<ProtectedRoute role="ADMIN"><AdminReservationPaymentPage /></ProtectedRoute>} />
      <Route path="/admin/ventes-paiements" element={<ProtectedRoute role="ADMIN"><AdminSalePaymentListPage /></ProtectedRoute>} />
      <Route path="/admin/entreprise" element={<ProtectedRoute role="ADMIN"><AdminSellerProfilePage /></ProtectedRoute>} />
    </Routes>
  );
}