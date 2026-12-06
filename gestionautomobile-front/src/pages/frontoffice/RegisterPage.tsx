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
      <p className="mt-8 text-sm text-muted">
        Déjà un compte ?{" "}
        <Link className="font-semibold text-brand underline underline-offset-4" to={`/login?redirect=${encodeURIComponent(destination)}`}>Se connecter</Link>
      </p>
    </AuthCard>
  );
}
