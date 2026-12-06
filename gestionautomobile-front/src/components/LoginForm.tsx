import { useState } from "react";
import { authErrorMessage } from "../utils/errors";
import type { LoginData } from "../types/Auth";
import { fieldClass, primaryButtonClass } from "./AuthCard";

interface Props {
  onSubmit: (data: LoginData) => Promise<void>;
}

export default function LoginForm({ onSubmit }: Props) {
  const [form, setForm] = useState<LoginData>({ email: "", password: "" });
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await onSubmit(form);
    } catch (err) {
      setError(authErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="grid gap-3">
      <input className={fieldClass} type="email" placeholder="Email" required maxLength={50} autoComplete="username" value={form.email}
        onChange={(e) => setForm({ ...form, email: e.target.value.trim() })} />
      <input className={fieldClass} type="password" placeholder="Mot de passe" required maxLength={72} autoComplete="current-password" value={form.password}
        onChange={(e) => setForm({ ...form, password: e.target.value })} />
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      <button type="submit" className={primaryButtonClass} disabled={loading}>{loading ? "Connexion..." : "Se connecter"}</button>
    </form>
  );
}