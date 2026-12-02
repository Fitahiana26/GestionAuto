import { Link, useNavigate, useSearchParams } from "react-router-dom";
import LoginForm from "../../components/LoginForm";
import { useAuth } from "../../hooks/useAuth";

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedDestination = searchParams.get("redirect");
  const destination = requestedDestination?.startsWith("/")
    && !requestedDestination.startsWith("//")
    ? requestedDestination
    : "/home";

  return (
    <div style={{ maxWidth: 400, margin: "0 auto" }}>
      <h2>Connexion</h2>
      <LoginForm onSubmit={async (data) => { await login(data); navigate(destination, { replace: true }); }} />
      <p>Pas de compte ? <Link to={`/register?redirect=${encodeURIComponent(destination)}`}>S'inscrire</Link></p>
    </div>
  );
}