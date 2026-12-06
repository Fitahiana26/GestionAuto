
import { useState } from "react";
import { sendMessage } from "../../services/messageService";
import { getApiErrorMessage } from "../../utils/errors";

const MAX_MESSAGE_LENGTH = 2000;

export default function MessageForm() {
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!message.trim()) {
      setError("Veuillez saisir un message.");
      return;
    }
    if (message.trim().length > MAX_MESSAGE_LENGTH) {
      setError(`Le message ne peut pas dépasser ${MAX_MESSAGE_LENGTH} caractères.`);
      return;
    }

    try {
      setLoading(true);
      setError("");
      setSuccess("");

      await sendMessage(message.trim());

      setMessage("");
      setSuccess("Votre message a été envoyé avec succès !");
    } catch (err) {
      // Pas de console.error(err) : l'erreur Axios embarque la configuration de la requête.
      setError(getApiErrorMessage(err, "Impossible d'envoyer votre message. Veuillez réessayer."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="grid gap-4">
      <label htmlFor="message" className="text-[12px] font-semibold uppercase tracking-[0.2em] text-muted">Votre message</label>

      <textarea
        id="message"
        className="w-full resize-y border border-line bg-white p-4 text-base outline-none transition-colors focus:border-navy"
        value={message}
        onChange={(e) => setMessage(e.target.value)}
        placeholder="Écrivez votre message ici..."
        rows={5}
        maxLength={MAX_MESSAGE_LENGTH}
        disabled={loading}
      />

      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      {success && <p role="status" className="text-sm text-green-700">{success}</p>}

      <button type="submit" disabled={loading}
        className="justify-self-start bg-navy px-10 py-4 text-[12px] font-semibold uppercase tracking-[0.18em] text-white transition-colors hover:bg-brand disabled:cursor-wait disabled:opacity-60">
        {loading ? "Envoi en cours..." : "Envoyer"}
      </button>
    </form>
  );
}
