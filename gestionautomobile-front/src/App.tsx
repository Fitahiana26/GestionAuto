import type { ReactNode } from "react";

import { Navigate, Route, Routes } from "react-router-dom";
import LoginPage from "./pages/frontoffice/LoginPage";
import RegisterPage from "./pages/frontoffice/RegisterPage";
import HomePage from "./pages/frontoffice/HomePage";
import VoituresPage from "./pages/frontoffice/VoituresPage";
import VoitureDetailPage from "./pages/frontoffice/VoitureDetailPage";
import MessagePage from "./pages/frontoffice/MessagePage";
import ReservationPage from "./pages/frontoffice/ReservationPage";
import FaqPage from "./pages/frontoffice/FaqPage";
import VideosPage from "./pages/frontoffice/VideosPage";
import CarImportPage from "./pages/backoffice/CarImportPage";
import DashboardPage from "./pages/backoffice/DashboardPage";
import AdminCarListPage from "./pages/backoffice/AdminCarListPage";
import AdminCarFormPage from "./pages/backoffice/AdminCarFormPage";
import AdminVideoListPage from "./pages/backoffice/AdminVideoListPage";
import VideoMediaPage from "./pages/backoffice/VideoMediaPage";
import AdminFaqPage from "./pages/backoffice/AdminFaqPage";
import AdminStockMovementPage from "./pages/backoffice/AdminStockMovementPage";
import AdminMessageListPage from "./pages/backoffice/AdminMessageListPage";
import AdminReservationListPage from "./pages/backoffice/AdminReservationListPage";
import AdminReservationDepositListPage from "./pages/backoffice/AdminReservationDepositListPage";
import AdminRenunciationPage from "./pages/backoffice/AdminRenunciationPage";
import AdminReservationFormPage from "./pages/backoffice/AdminReservationFormPage";
import AdminReservationSalePage from "./pages/backoffice/AdminReservationSalePage";
import AdminReservationPaymentPage from "./pages/backoffice/AdminReservationPaymentPage";
import AdminSalePaymentListPage from "./pages/backoffice/AdminSalePaymentListPage";
import AdminExpenseListPage from "./pages/backoffice/AdminExpenseListPage";
import AdminSellerProfilePage from "./pages/backoffice/AdminSellerProfilePage";
import ProtectedRoute from "./components/ProtectedRoute";
import AdminLayout from "./components/layout/AdminLayout";
import FrontLayout from "./components/layout/FrontLayout";
import AdminCarDetailPage from "./pages/backoffice/AdminCarDetailPage";
import SettingsPage from "./pages/backoffice/SettingsPage";
import AdminUserListPage from "./pages/backoffice/AdminUserListPage";
import AdminUserFormPage from "./pages/backoffice/AdminUserFormPage";
import AdminActivityPage from "./pages/backoffice/AdminActivityPage";
import { useAuth } from "./hooks/useAuth";
import type { Permission } from "./types/Permission";
import { landingPath } from "./utils/permissions";

/** Page du back-office visible seulement avec toutes ces permissions. */
function page(element: ReactNode, ...permissions: Permission[]) {
  return <ProtectedRoute access="STAFF" permissions={permissions}>{element}</ProtectedRoute>;
}

function superAdminPage(element: ReactNode) {
  return <ProtectedRoute access="SUPER_ADMIN">{element}</ProtectedRoute>;
}

/** Accueil du back-office : sans accès au tableau de bord, on ouvre la première page autorisée. */
function DashboardRoute() {
  const { user, can } = useAuth();
  if (can("TABLEAU_DE_BORD_CONSULTER") || can("STATISTIQUES_CONSULTER")) return <DashboardPage />;
  const landing = landingPath(user);
  return landing === "/admin/dashboard"
    ? page(null, "TABLEAU_DE_BORD_CONSULTER")
    : <Navigate to={landing} replace />;
}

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
        <Route path="/videos" element={<VideosPage />} />
        <Route path="/messages" element={<ProtectedRoute access="CLIENT"><MessagePage /></ProtectedRoute>} />
        <Route path="/faq" element={<FaqPage />} />
        <Route path="/reservation" element={<ReservationPage />} />
      </Route>

      <Route path="/admin" element={<LoginPage adminLogin />} />

      <Route element={<ProtectedRoute access="STAFF"><AdminLayout /></ProtectedRoute>}>
        <Route path="/admin/dashboard" element={<DashboardRoute />} />
        <Route path="/admin/voitures" element={page(<AdminCarListPage />, "VEHICULES_CONSULTER")} />
        <Route path="/admin/voitures/nouvelle" element={page(<AdminCarFormPage />, "VEHICULES_CREER")} />
        <Route path="/admin/import-voitures" element={page(<CarImportPage />, "VEHICULES_CREER")} />
        <Route path="/admin/medias/videos" element={page(<AdminVideoListPage />, "CONTENU_SITE_CONSULTER")} />
        <Route path="/admin/medias/videos/nouvelle" element={page(<VideoMediaPage />, "CONTENU_SITE_CREER")} />
        <Route path="/admin/faq" element={page(<AdminFaqPage />, "CONTENU_SITE_CONSULTER")} />
        <Route path="/admin/stock" element={page(<AdminStockMovementPage />, "VEHICULES_CONSULTER")} />
        <Route path="/admin/messages" element={page(<AdminMessageListPage />, "MESSAGES_CONSULTER")} />
        <Route path="/admin/depenses" element={page(<AdminExpenseListPage />, "DEPENSES_CONSULTER")} />
        <Route path="/admin/reservations/non-confirmees" element={page(<AdminReservationListPage />, "RESERVATIONS_CONSULTER")} />
        <Route path="/admin/reservations/avec-acompte" element={page(<AdminReservationDepositListPage />, "RESERVATIONS_CONSULTER")} />
        <Route path="/admin/reservations/renonciations" element={page(<AdminRenunciationPage />, "VENTES_CONSULTER")} />
        <Route path="/admin/reservations/nouvelle" element={page(<AdminReservationFormPage />, "RESERVATIONS_CREER")} />
        <Route path="/admin/ventes/nouvelle" element={page(<AdminReservationSalePage />, "RESERVATIONS_CONSULTER", "VENTES_CREER", "PAIEMENTS_CREER")} />
        <Route path="/admin/paiement" element={page(<AdminReservationPaymentPage />, "PAIEMENTS_CREER")} />
        <Route path="/admin/ventes-paiements" element={page(<AdminSalePaymentListPage />, "VENTES_CONSULTER")} />
        <Route path="/admin/entreprise" element={page(<AdminSellerProfilePage />, "PARAMETRES_CONSULTER")} />
        <Route path="/admin/voitures/:id" element={page(<AdminCarDetailPage />, "VEHICULES_CONSULTER")} />
        <Route path="/admin/parametres" element={page(<SettingsPage />, "PARAMETRES_CONSULTER")} />
        <Route path="/admin/utilisateurs" element={superAdminPage(<AdminUserListPage />)} />
        <Route path="/admin/utilisateurs/nouveau" element={superAdminPage(<AdminUserFormPage key="nouveau" />)} />
        <Route path="/admin/utilisateurs/:id" element={superAdminPage(<AdminUserFormPage />)} />
        <Route path="/admin/activites" element={superAdminPage(<AdminActivityPage />)} />
      </Route>
    </Routes>
  );
}
