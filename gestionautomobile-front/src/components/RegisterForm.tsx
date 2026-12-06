import { useState } from "react";
import { authErrorMessage } from "../utils/errors";
import type { RegisterData } from "../types/Auth";

interface Props {
  onSubmit: (data: RegisterData) => Promise<void>;
}

export default function RegisterForm({ onSubmit }: Props) {
  const [form, setForm] = useState<RegisterData>({
    name: "", firstName: "", email: "", password: "", contact: "", address: "",
  });
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const set = (k: keyof RegisterData) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [k]: e.target.value });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (form.password !== confirmPassword) {
      setError("Les deux mots de passe ne sont pas identiques.");
      return;
    }
    setLoading(true);
    try {
      await onSubmit(form);
    } catch (err) {
      setError(authErrorMessage(err, "register"));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} style={{ display: "grid", gap: 8 }}>
<<<<<<< HEAD
      <input placeholder="Nom" required value={form.name} onChange={set("name")} />
      <input placeholder="Prénom" value={form.firstName} onChange={set("firstName")} />
      <input type="email" placeholder="Email" required value={form.email} onChange={set("email")} />
      <input placeholder="Téléphone" value={form.contact} onChange={set("contact")} />
      <input placeholder="Adresse" value={form.address} onChange={set("address")} />
      <input type="password" placeholder="Mot de passe" required minLength={8}
        value={form.password} onChange={set("password")} />
=======
      <input placeholder="Nom" required maxLength={50} autoComplete="family-name" value={form.name} onChange={set("name")} />
      <input placeholder="Prénom" maxLength={50} autoComplete="given-name" value={form.firstName} onChange={set("firstName")} />
      <input type="email" placeholder="Email" required maxLength={50} autoComplete="email" value={form.email} onChange={set("email")} />
      <input type="tel" placeholder="Téléphone" maxLength={50} autoComplete="tel" value={form.contact} onChange={set("contact")} />
      <input placeholder="Adresse" maxLength={255} autoComplete="street-address" value={form.address} onChange={set("address")} />
      <input type="password" placeholder="Mot de passe (8 caractères minimum)" required minLength={8} maxLength={72}
        autoComplete="new-password" value={form.password} onChange={set("password")} />
      <input type="password" placeholder="Confirmer le mot de passe" required minLength={8} maxLength={72}
        autoComplete="new-password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
      {error && <p style={{ color: "red" }}>{error}</p>}
      <button type="submit" disabled={loading}>{loading ? "Inscription..." : "S'inscrire"}</button>
    </form>
  );
}