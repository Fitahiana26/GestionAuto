import { Link, useNavigate, useSearchParams } from "react-router-dom";
import RegisterForm from "../../components/RegisterForm";
import { useAuth } from "../../hooks/useAuth";
import AuthCard from "../../components/AuthCard";

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedDestination = searchParams.get("redirect");
  const destination = requestedDestination?.startsWith("/")
    && !requestedDestination.startsWith("//")
    ? requestedDestination
    : "/home";

  return (
    <AuthCard eyebrow="Ride Korea" title="Inscription">
      <RegisterForm onSubmit={async (data) => { await register(data); navigate(destination, { replace: true }); }} />
      <p className="mt-7 text-[15px] text-muted">
        Déjà un compte ?{" "}
        <Link className="fo-link" to={`/login?redirect=${encodeURIComponent(destination)}`}>Se connecter</Link>
      </p>
    </AuthCard>
  );
}
