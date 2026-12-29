import { Link, useNavigate, useSearchParams } from "react-router-dom";
import LoginForm from "../../components/LoginForm";
import { useAuth } from "../../hooks/useAuth";
import AuthCard from "../../components/AuthCard";
import { landingPath } from "../../utils/permissions";

export default function LoginPage({ adminLogin = false }: { adminLogin?: boolean }) {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedDestination = searchParams.get("redirect");
  const destination = adminLogin
    ? "/admin/dashboard"
    : requestedDestination?.startsWith("/")
      && !requestedDestination.startsWith("//")
      ? requestedDestination
      : "/home";

  return (
    <AuthCard
      standalone={adminLogin}
      eyebrow={adminLogin ? "Administration" : "Ride Korea"}
      title={adminLogin ? "Connexion administrateur" : "Connexion"}
    >
      <LoginForm onSubmit={async (data) => { const user = await login(data); navigate(adminLogin ? landingPath(user) : destination, { replace: true }); }} />
      {!adminLogin && (
        <p className="mt-7 text-[15px] text-muted">
          Pas de compte ?{" "}
          <Link className="fo-link" to={`/register?redirect=${encodeURIComponent(destination)}`}>S'inscrire</Link>
        </p>
      )}
    </AuthCard>
  );
}
