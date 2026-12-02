import { Link, useNavigate, useSearchParams } from "react-router-dom";
import RegisterForm from "../../components/RegisterForm";
import { useAuth } from "../../hooks/useAuth";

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
    <div style={{ maxWidth: 400, margin: "0 auto" }}>
      <h2>Inscription</h2>
      <RegisterForm onSubmit={async (data) => { await register(data); navigate(destination, { replace: true }); }} />
      <p>Déjà un compte ? <Link to={`/login?redirect=${encodeURIComponent(destination)}`}>Se connecter</Link></p>
    </div>
  );
}